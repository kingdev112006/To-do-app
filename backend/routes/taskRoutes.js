const express = require('express');
const createTaskController = require('../controllers/taskController');

function createTaskRouter({ TaskModel, protect, isValidObjectId }) {
  const router = express.Router();
  const taskController = createTaskController({ TaskModel, isValidObjectId });

  router.use(protect);

  router.get('/stats', taskController.getTaskStats);
  router.route('/').post(taskController.createTask).get(taskController.getTasks);
  router
    .route('/:id')
    .get(taskController.getTaskById)
    .put(taskController.updateTask)
    .delete(taskController.deleteTask);
  router.patch('/:id/status', taskController.updateTaskStatus);

  return router;
}

module.exports = createTaskRouter;
