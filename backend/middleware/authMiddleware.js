const { verifyToken } = require('../utils/jwt');
const DefaultUser = require('../models/User');

function createAuthMiddleware({ UserModel = DefaultUser } = {}) {
  return async function protect(req, res, next) {
    try {
      const authHeader = req.headers.authorization;
      if (!authHeader || typeof authHeader !== 'string' || !authHeader.startsWith('Bearer ')) {
        return res.status(401).json({
          success: false,
          message: 'Authentication required. Please log in to continue.',
        });
      }

      const token = authHeader.slice(7).trim();
      if (!token) {
        return res.status(401).json({
          success: false,
          message: 'Authentication token is missing.',
        });
      }

      const decoded = verifyToken(token);
      if (!decoded || !decoded.userId) {
        return res.status(401).json({
          success: false,
          message: 'Invalid authentication token.',
        });
      }

      const user = await UserModel.findById(decoded.userId);
      if (!user) {
        return res.status(401).json({
          success: false,
          message: 'Account no longer exists. Please log in again.',
        });
      }

      req.user = user;
      req.authUserId = user._id.toString();
      return next();
    } catch (error) {
      if (error.name === 'TokenExpiredError') {
        return res.status(401).json({
          success: false,
          message: 'Your session has expired. Please log in again.',
        });
      }
      if (error.name === 'JsonWebTokenError') {
        return res.status(401).json({
          success: false,
          message: 'Invalid authentication token.',
        });
      }
      return next(error);
    }
  };
}

module.exports = createAuthMiddleware;
module.exports.protect = createAuthMiddleware();
