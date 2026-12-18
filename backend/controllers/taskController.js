const mongoose = require('mongoose');
const DefaultTask = require('../models/Task');
const {
  isPlainString,
  escapeRegex,
  isValidCalendarDate,
  validateTaskInput,
} = require('../utils/validators');
const {
  isOverdue,
  isUpcoming,
  computeTaskStats,
  sortTasks,
} = require('../utils/dateHelper');

function createTaskController({
  TaskModel = DefaultTask,
  isValidObjectId = (id) => mongoose.Types.ObjectId.isValid(id),
} = {}) {
  async function findOwnedTaskOrRespond(taskId, authUserId, res) {
    if (!isValidObjectId(taskId)) {
      res.status(400).json({
        success: false,
        message: 'Invalid task ID format',
      });
      return null;
    }

    // Strict ownership query using both task ID and authenticated userId from verified JWT
    const ownedTask = await TaskModel.findOne({ _id: taskId, userId: authUserId });
    if (ownedTask) {
      return ownedTask;
    }

    // Distinguish between non-existent task (404) and another user's task (403) without leaking data
    const existsForAnotherUser = await TaskModel.exists({ _id: taskId });
    if (existsForAnotherUser) {
      res.status(403).json({
        success: false,
        message: 'Access denied: you do not have permission to access this task',
      });
      return null;
    }

    res.status(404).json({
      success: false,
      message: 'Task not found',
    });
    return null;
  }

  async function createTask(req, res, next) {
    try {
      const errors = validateTaskInput(req.body, { partial: false });
      if (errors.length > 0) {
        return res.status(400).json({
          success: false,
          message: errors[0],
          errors,
        });
      }

      // Never trust userId supplied by the client; always bind to req.authUserId from JWT
      const task = await TaskModel.create({
        userId: req.authUserId,
        title: req.body.title.trim(),
        description: isPlainString(req.body.description) ? req.body.description.trim() : '',
        priority: req.body.priority,
        dueDate: req.body.dueDate,
        dueTime: req.body.dueTime,
        status: req.body.status || 'Pending',
      });

      return res.status(201).json({
        success: true,
        message: 'Task created successfully',
        data: {
          task: task.toClientJSON(),
        },
      });
    } catch (error) {
      return next(error);
    }
  }

  async function getTasks(req, res, next) {
    try {
      const query = { userId: req.authUserId };
      const {
        search,
        status,
        priority,
        dueDate,
        category,
        overdue,
        upcoming,
        sortBy = 'dueDate',
      } = req.query;

      if (isPlainString(status) && ['Pending', 'Completed'].includes(status)) {
        query.status = status;
      }

      if (isPlainString(priority) && ['High', 'Medium', 'Low'].includes(priority)) {
        query.priority = priority;
      }

      if (isPlainString(dueDate) && dueDate.trim().length > 0) {
        if (!isValidCalendarDate(dueDate.trim())) {
          return res.status(400).json({
            success: false,
            message: 'Invalid dueDate filter. Expected YYYY-MM-DD',
          });
        }
        query.dueDate = dueDate.trim();
      }

      if (isPlainString(search) && search.trim().length > 0) {
        const safePattern = new RegExp(escapeRegex(search.trim()), 'i');
        query.$or = [{ title: safePattern }, { description: safePattern }];
      }

      const allUserTasks = await TaskModel.find({ userId: req.authUserId });
      const stats = computeTaskStats(allUserTasks);

      let tasks = await TaskModel.find(query);
      const now = new Date();

      const activeCategory = isPlainString(category) ? category.toLowerCase() : '';
      if (activeCategory === 'pending') {
        tasks = tasks.filter((t) => t.status === 'Pending');
      } else if (activeCategory === 'completed') {
        tasks = tasks.filter((t) => t.status === 'Completed');
      } else if (activeCategory === 'overdue' || overdue === 'true') {
        tasks = tasks.filter((t) => isOverdue(t, now));
      } else if (activeCategory === 'upcoming' || upcoming === 'true') {
        tasks = tasks.filter((t) => isUpcoming(t, now));
      }

      const sorted = sortTasks(
        tasks.map((t) => t.toClientJSON()),
        isPlainString(sortBy) ? sortBy : 'dueDate'
      );

      return res.status(200).json({
        success: true,
        data: {
          tasks: sorted,
          count: sorted.length,
          stats,
        },
      });
    } catch (error) {
      return next(error);
    }
  }

  async function getTaskStats(req, res, next) {
    try {
      const allUserTasks = await TaskModel.find({ userId: req.authUserId });
      const stats = computeTaskStats(allUserTasks);

      return res.status(200).json({
        success: true,
        data: { stats },
      });
    } catch (error) {
      return next(error);
    }
  }

  async function getTaskById(req, res, next) {
    try {
      const task = await findOwnedTaskOrRespond(req.params.id, req.authUserId, res);
      if (!task) return;

      return res.status(200).json({
        success: true,
        data: {
          task: task.toClientJSON(),
        },
      });
    } catch (error) {
      return next(error);
    }
  }

  async function updateTask(req, res, next) {
    try {
      const task = await findOwnedTaskOrRespond(req.params.id, req.authUserId, res);
      if (!task) return;

      const errors = validateTaskInput(req.body, { partial: true });
      if (errors.length > 0) {
        return res.status(400).json({
          success: false,
          message: errors[0],
          errors,
        });
      }

      if (req.body.title !== undefined) task.title = req.body.title.trim();
      if (req.body.description !== undefined) task.description = req.body.description.trim();
      if (req.body.priority !== undefined) task.priority = req.body.priority;
      if (req.body.dueDate !== undefined) task.dueDate = req.body.dueDate;
      if (req.body.dueTime !== undefined) task.dueTime = req.body.dueTime;
      if (req.body.status !== undefined) task.status = req.body.status;

      await task.save();

      return res.status(200).json({
        success: true,
        message: 'Task updated successfully',
        data: {
          task: task.toClientJSON(),
        },
      });
    } catch (error) {
      return next(error);
    }
  }

  async function updateTaskStatus(req, res, next) {
    try {
      const task = await findOwnedTaskOrRespond(req.params.id, req.authUserId, res);
      if (!task) return;

      const { status } = req.body || {};
      if (status !== undefined) {
        if (!isPlainString(status) || !['Pending', 'Completed'].includes(status)) {
          return res.status(400).json({
            success: false,
            message: 'Status must be Pending or Completed',
          });
        }
        task.status = status;
      } else {
        task.status = task.status === 'Completed' ? 'Pending' : 'Completed';
      }

      await task.save();

      return res.status(200).json({
        success: true,
        message:
          task.status === 'Completed'
            ? 'Task marked as completed'
            : 'Task reopened as pending',
        data: {
          task: task.toClientJSON(),
        },
      });
    } catch (error) {
      return next(error);
    }
  }

  async function deleteTask(req, res, next) {
    try {
      const task = await findOwnedTaskOrRespond(req.params.id, req.authUserId, res);
      if (!task) return;

      await TaskModel.deleteOne({ _id: task._id, userId: req.authUserId });

      return res.status(200).json({
        success: true,
        message: 'Task deleted permanently',
      });
    } catch (error) {
      return next(error);
    }
  }

  return {
    createTask,
    getTasks,
    getTaskStats,
    getTaskById,
    updateTask,
    updateTaskStatus,
    deleteTask,
  };
}

module.exports = createTaskController;
