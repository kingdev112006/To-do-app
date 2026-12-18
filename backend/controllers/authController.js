const DefaultUser = require('../models/User');
const { signToken } = require('../utils/jwt');
const { validateRegisterInput, validateLoginInput } = require('../utils/validators');

function createAuthController({ UserModel = DefaultUser } = {}) {
  async function register(req, res, next) {
    try {
      const errors = validateRegisterInput(req.body);
      if (errors.length > 0) {
        return res.status(400).json({
          success: false,
          message: errors[0],
          errors,
        });
      }

      const normalizedEmail = req.body.email.trim().toLowerCase();
      const existingUser = await UserModel.findOne({ email: normalizedEmail });
      if (existingUser) {
        return res.status(409).json({
          success: false,
          message: 'An account with this email address already exists',
        });
      }

      const user = await UserModel.create({
        fullName: req.body.fullName.trim(),
        email: normalizedEmail,
        password: req.body.password,
      });

      const token = signToken(user._id);

      return res.status(201).json({
        success: true,
        message: 'Account registered successfully',
        data: {
          token,
          user: user.toPublicJSON(),
        },
      });
    } catch (error) {
      return next(error);
    }
  }

  async function login(req, res, next) {
    try {
      const errors = validateLoginInput(req.body);
      if (errors.length > 0) {
        return res.status(400).json({
          success: false,
          message: errors[0],
          errors,
        });
      }

      const normalizedEmail = req.body.email.trim().toLowerCase();
      const user = await UserModel.findOne({ email: normalizedEmail }).select('+password');

      if (!user) {
        return res.status(401).json({
          success: false,
          message: 'Invalid email address or password',
        });
      }

      const isMatch = await user.comparePassword(req.body.password);
      if (!isMatch) {
        return res.status(401).json({
          success: false,
          message: 'Invalid email address or password',
        });
      }

      const token = signToken(user._id);

      return res.status(200).json({
        success: true,
        message: 'Logged in successfully',
        data: {
          token,
          user: user.toPublicJSON(),
        },
      });
    } catch (error) {
      return next(error);
    }
  }

  async function getMe(req, res, next) {
    try {
      return res.status(200).json({
        success: true,
        data: {
          user: req.user.toPublicJSON(),
        },
      });
    } catch (error) {
      return next(error);
    }
  }

  return {
    register,
    login,
    getMe,
  };
}

module.exports = createAuthController;
