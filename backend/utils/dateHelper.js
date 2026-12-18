const PRIORITY_RANK = {
  High: 3,
  Medium: 2,
  Low: 1,
};

function formatLocalDateTimeParts(now = new Date()) {
  const year = now.getFullYear();
  const month = String(now.getMonth() + 1).padStart(2, '0');
  const day = String(now.getDate()).padStart(2, '0');
  const hours = String(now.getHours()).padStart(2, '0');
  const minutes = String(now.getMinutes()).padStart(2, '0');
  return {
    date: `${year}-${month}-${day}`,
    time: `${hours}:${minutes}`,
    combined: `${year}-${month}-${day}T${hours}:${minutes}`,
  };
}

function getDueKey(task) {
  return `${task.dueDate}T${task.dueTime}`;
}

function isOverdue(task, referenceNow = new Date()) {
  if (!task || task.status === 'Completed') {
    return false;
  }
  const { combined } = formatLocalDateTimeParts(referenceNow);
  return getDueKey(task) < combined;
}

function isUpcoming(task, referenceNow = new Date()) {
  if (!task || task.status === 'Completed') {
    return false;
  }
  const { combined } = formatLocalDateTimeParts(referenceNow);
  return getDueKey(task) >= combined;
}

function computeTaskStats(tasks, referenceNow = new Date()) {
  let pending = 0;
  let completed = 0;
  let overdue = 0;
  let upcoming = 0;

  for (const task of tasks) {
    if (task.status === 'Completed') {
      completed += 1;
    } else {
      pending += 1;
      if (isOverdue(task, referenceNow)) {
        overdue += 1;
      } else {
        upcoming += 1;
      }
    }
  }

  return {
    total: tasks.length,
    pending,
    completed,
    overdue,
    upcoming,
  };
}

function sortTasks(tasks, sortBy = 'dueDate') {
  const copy = [...tasks];
  switch (sortBy) {
    case 'priority':
      return copy.sort((a, b) => {
        const diff = (PRIORITY_RANK[b.priority] || 0) - (PRIORITY_RANK[a.priority] || 0);
        if (diff !== 0) return diff;
        return getDueKey(a).localeCompare(getDueKey(b));
      });
    case 'newest':
      return copy.sort((a, b) => new Date(b.createdAt) - new Date(a.createdAt));
    case 'oldest':
      return copy.sort((a, b) => new Date(a.createdAt) - new Date(b.createdAt));
    case 'dueDate':
    default:
      return copy.sort((a, b) => getDueKey(a).localeCompare(getDueKey(b)));
  }
}

module.exports = {
  PRIORITY_RANK,
  formatLocalDateTimeParts,
  getDueKey,
  isOverdue,
  isUpcoming,
  computeTaskStats,
  sortTasks,
};
