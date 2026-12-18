require('dotenv').config();
const express = require('express');
const cors = require('cors');
const helmet = require('helmet');
const mongoose = require('mongoose');

const connectDB = require('./config/db');
const DefaultUser = require('./models/User');
const DefaultTask = require('./models/Task');
const createAuthMiddleware = require('./middleware/authMiddleware');
const { notFoundHandler, errorHandler } = require('./middleware/errorMiddleware');
const createAuthRouter = require('./routes/authRoutes');
const createTaskRouter = require('./routes/taskRoutes');
const createUserRouter = require('./routes/userRoutes');

function createApp({
  UserModel = DefaultUser,
  TaskModel = DefaultTask,
  isValidObjectId = (id) => mongoose.Types.ObjectId.isValid(id),
} = {}) {
  const app = express();

  app.use(helmet());

  const allowedOrigins = (process.env.ALLOWED_ORIGINS || '')
    .split(',')
    .map((o) => o.trim())
    .filter(Boolean);

  app.use(
    cors({
      origin(origin, callback) {
        // Mobile clients (Flutter / Android native / curl) send no Origin header
        if (!origin) {
          return callback(null, true);
        }
        if (allowedOrigins.length === 0 || allowedOrigins.includes(origin)) {
          return callback(null, true);
        }
        return callback(new Error('Not allowed by CORS policy'));
      },
      methods: ['GET', 'POST', 'PUT', 'PATCH', 'DELETE', 'OPTIONS'],
      allowedHeaders: ['Content-Type', 'Authorization'],
    })
  );

  app.use(express.json({ limit: '100kb' }));

  app.get('/api/health', (_req, res) => {
    res.status(200).json({
      success: true,
      message: 'Personal To-Do API is running',
      timestamp: new Date().toISOString(),
    });
  });

  const protect = createAuthMiddleware({ UserModel });

  app.use('/api/auth', createAuthRouter({ UserModel, protect }));
  app.use('/api/tasks', createTaskRouter({ TaskModel, protect, isValidObjectId }));
  app.use('/api/users', createUserRouter({ UserModel, protect }));

  app.use(notFoundHandler);
  app.use(errorHandler);

  return app;
}

if (require.main === module) {
  const PORT = process.env.PORT || 5000;
  connectDB()
    .then(() => {
      const app = createApp();
      app.listen(PORT, () => {
        console.log(`Server listening on port ${PORT}`);
      });
    })
    .catch((err) => {
      console.error('Failed to connect to MongoDB:', err.message);
      process.exit(1);
    });
}

module.exports = { createApp };
