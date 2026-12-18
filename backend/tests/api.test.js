const test = require('node:test');
const assert = require('node:assert/strict');
const crypto = require('node:crypto');
const bcrypt = require('bcryptjs');

process.env.NODE_ENV = 'test';
const { createApp } = require('../server');

function newHexId() {
  return crypto.randomBytes(12).toString('hex');
}

function createInMemoryModels() {
  const users = [];
  const tasks = [];

  class MemUser {
    constructor(doc) {
      this._id = doc._id || newHexId();
      this.fullName = doc.fullName;
      this.email = doc.email;
      this.password = doc.password;
      this.phone = doc.phone || '';
      this.bio = doc.bio || '';
      this.createdAt = doc.createdAt || new Date();
      this.updatedAt = doc.updatedAt || new Date();
      this._passwordPlain = doc._passwordPlain || false;
    }

    async comparePassword(candidate) {
      return bcrypt.compare(candidate, this.password);
    }

    async save() {
      if (this._passwordPlain) {
        const salt = await bcrypt.genSalt(10);
        this.password = await bcrypt.hash(this.password, salt);
        this._passwordPlain = false;
      }
      this.updatedAt = new Date();
      const idx = users.findIndex((u) => u._id === this._id);
      if (idx >= 0) users[idx] = this;
      return this;
    }

    toPublicJSON() {
      return {
        id: this._id,
        fullName: this.fullName,
        email: this.email,
        phone: this.phone,
        bio: this.bio,
        createdAt: this.createdAt,
        updatedAt: this.updatedAt,
      };
    }
  }

  // Intercept password assignment for changePassword tests
  const wrapUser = (u) =>
    new Proxy(u, {
      set(target, prop, value) {
        if (prop === 'password') {
          target._passwordPlain = true;
        }
        target[prop] = value;
        return true;
      },
    });

  const UserModel = {
    async create(data) {
      const salt = await bcrypt.genSalt(10);
      const hashedPassword = await bcrypt.hash(data.password, salt);
      const user = wrapUser(
        new MemUser({
          ...data,
          password: hashedPassword,
        })
      );
      users.push(user);
      return user;
    },
    findOne(query) {
      const match = users.find((u) => (!query.email || u.email === query.email));
      const chain = Promise.resolve(match || null);
      chain.select = () => Promise.resolve(match || null);
      return chain;
    },
    findById(id) {
      const match = users.find((u) => u._id === String(id)) || null;
      const chain = Promise.resolve(match);
      chain.select = () => Promise.resolve(match);
      return chain;
    },
  };

  class MemTask {
    constructor(doc) {
      this._id = doc._id || newHexId();
      this.userId = String(doc.userId);
      this.title = doc.title;
      this.description = doc.description || '';
      this.priority = doc.priority;
      this.dueDate = doc.dueDate;
      this.dueTime = doc.dueTime;
      this.status = doc.status || 'Pending';
      this.createdAt = doc.createdAt || new Date();
      this.updatedAt = doc.updatedAt || new Date();
    }

    async save() {
      this.updatedAt = new Date();
      const idx = tasks.findIndex((t) => t._id === this._id);
      if (idx >= 0) tasks[idx] = this;
      return this;
    }

    toClientJSON() {
      return {
        id: this._id,
        userId: this.userId,
        title: this.title,
        description: this.description,
        priority: this.priority,
        dueDate: this.dueDate,
        dueTime: this.dueTime,
        status: this.status,
        createdAt: this.createdAt,
        updatedAt: this.updatedAt,
      };
    }
  }

  function matchesQuery(task, query) {
    if (query._id && task._id !== String(query._id)) return false;
    if (query.userId && task.userId !== String(query.userId)) return false;
    if (query.status && task.status !== query.status) return false;
    if (query.priority && task.priority !== query.priority) return false;
    if (query.dueDate && task.dueDate !== query.dueDate) return false;
    if (query.$or) {
      const ok = query.$or.some((clause) => {
        if (clause.title instanceof RegExp) return clause.title.test(task.title);
        if (clause.description instanceof RegExp) return clause.description.test(task.description);
        return false;
      });
      if (!ok) return false;
    }
    return true;
  }

  const TaskModel = {
    async create(data) {
      const task = new MemTask(data);
      tasks.push(task);
      return task;
    },
    async find(query) {
      return tasks.filter((t) => matchesQuery(t, query));
    },
    async findOne(query) {
      return tasks.find((t) => matchesQuery(t, query)) || null;
    },
    async exists(query) {
      const found = tasks.find((t) => matchesQuery(t, query));
      return found ? { _id: found._id } : null;
    },
    async deleteOne(query) {
      const idx = tasks.findIndex((t) => matchesQuery(t, query));
      if (idx >= 0) {
        tasks.splice(idx, 1);
        return { deletedCount: 1 };
      }
      return { deletedCount: 0 };
    },
  };

  return { UserModel, TaskModel };
}

async function request(baseUrl, path, { method = 'GET', token, body } = {}) {
  const headers = { 'Content-Type': 'application/json' };
  if (token) {
    headers.Authorization = `Bearer ${token}`;
  }
  const res = await fetch(`${baseUrl}${path}`, {
    method,
    headers,
    body: body !== undefined ? JSON.stringify(body) : undefined,
  });
  const json = await res.json();
  return { status: res.status, json };
}

test('Complete Auth, CRUD, Search/Filter/Sort, Profile, and Multi-User Privacy Suite', async (t) => {
  const { UserModel, TaskModel } = createInMemoryModels();
  const app = createApp({
    UserModel,
    TaskModel,
    isValidObjectId: (id) => /^[a-f0-9]{24}$/i.test(String(id)),
  });

  const server = await new Promise((resolve) => {
    const s = app.listen(0, '127.0.0.1', () => resolve(s));
  });
  t.after(() => server.close());

  const { port } = server.address();
  const baseUrl = `http://127.0.0.1:${port}`;

  let tokenA = '';
  let userAId = '';
  let tokenB = '';
  let userBId = '';
  let userATaskId = '';
  let userBTaskId = '';

  await t.test('Health check responds 200', async () => {
    const { status, json } = await request(baseUrl, '/api/health');
    assert.equal(status, 200);
    assert.equal(json.success, true);
  });

  await t.test('Protected routes reject unauthenticated requests with 401', async () => {
    const meRes = await request(baseUrl, '/api/auth/me');
    assert.equal(meRes.status, 401);

    const tasksRes = await request(baseUrl, '/api/tasks');
    assert.equal(tasksRes.status, 401);

    const badTokenRes = await request(baseUrl, '/api/tasks', { token: 'invalid.jwt.token' });
    assert.equal(badTokenRes.status, 401);
  });

  await t.test('User A registration, duplicate check, and login', async () => {
    const weakRes = await request(baseUrl, '/api/auth/register', {
      method: 'POST',
      body: {
        fullName: 'Alice Sharma',
        email: 'alice@getfly.dev',
        password: 'short',
        confirmPassword: 'short',
      },
    });
    assert.equal(weakRes.status, 400);

    const regRes = await request(baseUrl, '/api/auth/register', {
      method: 'POST',
      body: {
        fullName: 'Alice Sharma',
        email: 'alice@getfly.dev',
        password: 'Password123',
        confirmPassword: 'Password123',
      },
    });
    assert.equal(regRes.status, 201);
    assert.ok(regRes.json.data.token);
    assert.equal(regRes.json.data.user.password, undefined);
    tokenA = regRes.json.data.token;
    userAId = regRes.json.data.user.id;

    const dupRes = await request(baseUrl, '/api/auth/register', {
      method: 'POST',
      body: {
        fullName: 'Alice Duplicate',
        email: 'ALICE@getfly.dev',
        password: 'Password123',
        confirmPassword: 'Password123',
      },
    });
    assert.equal(dupRes.status, 409);

    const badLogin = await request(baseUrl, '/api/auth/login', {
      method: 'POST',
      body: { email: 'alice@getfly.dev', password: 'WrongPassword1' },
    });
    assert.equal(badLogin.status, 401);

    const goodLogin = await request(baseUrl, '/api/auth/login', {
      method: 'POST',
      body: { email: 'alice@getfly.dev', password: 'Password123' },
    });
    assert.equal(goodLogin.status, 200);
    assert.ok(goodLogin.json.data.token);
  });

  await t.test('User B registration', async () => {
    const regRes = await request(baseUrl, '/api/auth/register', {
      method: 'POST',
      body: {
        fullName: 'Bob Patel',
        email: 'bob@getfly.dev',
        password: 'BobPassword1',
        confirmPassword: 'BobPassword1',
      },
    });
    assert.equal(regRes.status, 201);
    tokenB = regRes.json.data.token;
    userBId = regRes.json.data.user.id;
    assert.notEqual(userAId, userBId);
  });

  await t.test('Task creation ignores spoofed userId and binds to JWT owner', async () => {
    const createA1 = await request(baseUrl, '/api/tasks', {
      method: 'POST',
      token: tokenA,
      body: {
        userId: userBId, // Attempted spoofing — must be ignored!
        title: 'Submit Getfly API Architecture',
        description: 'Finalize Mongoose schemas and JWT guards',
        priority: 'High',
        dueDate: '2099-12-31',
        dueTime: '17:00',
      },
    });
    assert.equal(createA1.status, 201);
    assert.equal(createA1.json.data.task.userId, userAId);
    userATaskId = createA1.json.data.task.id;

    // Overdue task for User A
    const createA2 = await request(baseUrl, '/api/tasks', {
      method: 'POST',
      token: tokenA,
      body: {
        title: 'Past Sprint Review',
        description: 'Prepare sprint notes',
        priority: 'Low',
        dueDate: '2020-01-10',
        dueTime: '09:00',
      },
    });
    assert.equal(createA2.status, 201);

    // Task for User B
    const createB1 = await request(baseUrl, '/api/tasks', {
      method: 'POST',
      token: tokenB,
      body: {
        title: 'Bob Private Budget Review',
        description: 'Confidential personal expenses',
        priority: 'Medium',
        dueDate: '2099-06-15',
        dueTime: '11:30',
      },
    });
    assert.equal(createB1.status, 201);
    assert.equal(createB1.json.data.task.userId, userBId);
    userBTaskId = createB1.json.data.task.id;
  });

  await t.test('PRIVACY: User A and User B cannot view, edit, complete, or delete each other tasks', async () => {
    const listA = await request(baseUrl, '/api/tasks', { token: tokenA });
    assert.equal(listA.status, 200);
    assert.equal(listA.json.data.tasks.length, 2);
    assert.ok(listA.json.data.tasks.every((task) => task.userId === userAId));

    const listB = await request(baseUrl, '/api/tasks', { token: tokenB });
    assert.equal(listB.status, 200);
    assert.equal(listB.json.data.tasks.length, 1);
    assert.equal(listB.json.data.tasks[0].title, 'Bob Private Budget Review');

    // Cross-user access attempts must fail with 403
    const aGetB = await request(baseUrl, `/api/tasks/${userBTaskId}`, { token: tokenA });
    assert.equal(aGetB.status, 403);

    const aEditB = await request(baseUrl, `/api/tasks/${userBTaskId}`, {
      method: 'PUT',
      token: tokenA,
      body: { title: 'Hacked Title' },
    });
    assert.equal(aEditB.status, 403);

    const aStatusB = await request(baseUrl, `/api/tasks/${userBTaskId}/status`, {
      method: 'PATCH',
      token: tokenA,
      body: { status: 'Completed' },
    });
    assert.equal(aStatusB.status, 403);

    const aDeleteB = await request(baseUrl, `/api/tasks/${userBTaskId}`, {
      method: 'DELETE',
      token: tokenA,
    });
    assert.equal(aDeleteB.status, 403);

    const bGetA = await request(baseUrl, `/api/tasks/${userATaskId}`, { token: tokenB });
    assert.equal(bGetA.status, 403);

    // Non-existent task returns 404
    const missingRes = await request(baseUrl, `/api/tasks/${newHexId()}`, { token: tokenA });
    assert.equal(missingRes.status, 404);
  });

  await t.test('Search, Filter, Sort, Dashboard Stats, Complete/Reopen, Edit, Delete', async () => {
    // Stats check for User A: 2 total, 2 pending, 0 completed, 1 overdue, 1 upcoming
    const statsRes = await request(baseUrl, '/api/tasks/stats', { token: tokenA });
    assert.equal(statsRes.status, 200);
    assert.deepEqual(statsRes.json.data.stats, {
      total: 2,
      pending: 2,
      completed: 0,
      overdue: 1,
      upcoming: 1,
    });

    // Search by description
    const searchRes = await request(baseUrl, '/api/tasks?search=Mongoose', { token: tokenA });
    assert.equal(searchRes.status, 200);
    assert.equal(searchRes.json.data.tasks.length, 1);
    assert.equal(searchRes.json.data.tasks[0].id, userATaskId);

    // Category filter: overdue
    const overdueRes = await request(baseUrl, '/api/tasks?category=overdue', { token: tokenA });
    assert.equal(overdueRes.json.data.tasks.length, 1);
    assert.equal(overdueRes.json.data.tasks[0].title, 'Past Sprint Review');

    // Sort by priority (High before Low)
    const sortPriority = await request(baseUrl, '/api/tasks?sortBy=priority', { token: tokenA });
    assert.equal(sortPriority.json.data.tasks[0].priority, 'High');
    assert.equal(sortPriority.json.data.tasks[1].priority, 'Low');

    // Toggle status Completed -> Pending
    const completeRes = await request(baseUrl, `/api/tasks/${userATaskId}/status`, {
      method: 'PATCH',
      token: tokenA,
      body: { status: 'Completed' },
    });
    assert.equal(completeRes.status, 200);
    assert.equal(completeRes.json.data.task.status, 'Completed');

    const reopenRes = await request(baseUrl, `/api/tasks/${userATaskId}/status`, {
      method: 'PATCH',
      token: tokenA,
      body: { status: 'Pending' },
    });
    assert.equal(reopenRes.status, 200);
    assert.equal(reopenRes.json.data.task.status, 'Pending');

    // Edit task
    const editRes = await request(baseUrl, `/api/tasks/${userATaskId}`, {
      method: 'PUT',
      token: tokenA,
      body: { title: 'Submit Updated Architecture', priority: 'Medium' },
    });
    assert.equal(editRes.status, 200);
    assert.equal(editRes.json.data.task.title, 'Submit Updated Architecture');
    assert.equal(editRes.json.data.task.priority, 'Medium');

    // Delete task
    const delRes = await request(baseUrl, `/api/tasks/${userATaskId}`, {
      method: 'DELETE',
      token: tokenA,
    });
    assert.equal(delRes.status, 200);

    const afterDel = await request(baseUrl, '/api/tasks', { token: tokenA });
    assert.equal(afterDel.json.data.tasks.length, 1);
  });

  await t.test('Profile update and Change Password flow', async () => {
    const profileRes = await request(baseUrl, '/api/users/profile', {
      method: 'PUT',
      token: tokenA,
      body: { fullName: 'Alice S. Updated', phone: '+91 9876543210', bio: 'Flutter & Backend Intern' },
    });
    assert.equal(profileRes.status, 200);
    assert.equal(profileRes.json.data.user.fullName, 'Alice S. Updated');

    const badPw = await request(baseUrl, '/api/users/change-password', {
      method: 'PUT',
      token: tokenA,
      body: {
        currentPassword: 'WrongCurrent1',
        newPassword: 'NewPassword2',
        confirmPassword: 'NewPassword2',
      },
    });
    assert.equal(badPw.status, 401);

    const goodPw = await request(baseUrl, '/api/users/change-password', {
      method: 'PUT',
      token: tokenA,
      body: {
        currentPassword: 'Password123',
        newPassword: 'NewPassword2',
        confirmPassword: 'NewPassword2',
      },
    });
    assert.equal(goodPw.status, 200);

    const oldLogin = await request(baseUrl, '/api/auth/login', {
      method: 'POST',
      body: { email: 'alice@getfly.dev', password: 'Password123' },
    });
    assert.equal(oldLogin.status, 401);

    const newLogin = await request(baseUrl, '/api/auth/login', {
      method: 'POST',
      body: { email: 'alice@getfly.dev', password: 'NewPassword2' },
    });
    assert.equal(newLogin.status, 200);
  });
});
