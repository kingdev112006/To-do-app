const express = require('express');
const createAuthController = require('../controllers/authController');

function createAuthRouter({ UserModel, protect }) {
  const router = express.Router();
  const authController = createAuthController({ UserModel });

  router.post('/register', authController.register);
  router.post('/login', authController.login);
  router.get('/me', protect, authController.getMe);

  return router;
}

module.exports = createAuthRouter;
