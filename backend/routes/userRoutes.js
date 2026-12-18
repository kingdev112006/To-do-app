const express = require('express');
const createUserController = require('../controllers/userController');

function createUserRouter({ UserModel, protect }) {
  const router = express.Router();
  const userController = createUserController({ UserModel });

  router.use(protect);

  router.get('/profile', userController.getProfile);
  router.put('/profile', userController.updateProfile);
  router.put('/change-password', userController.changePassword);

  return router;
}

module.exports = createUserRouter;
