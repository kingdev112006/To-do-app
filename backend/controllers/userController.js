const DefaultUser = require('../models/User');
const {
  isPlainString,
  validateProfileInput,
  validateChangePasswordInput,
} = require('../utils/validators');

function createUserController({ UserModel = DefaultUser } = {}) {
  async function getProfile(req, res, next) {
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

  async function updateProfile(req, res, next) {
    try {
      const errors = validateProfileInput(req.body);
      if (errors.length > 0) {
        return res.status(400).json({
          success: false,
          message: errors[0],
          errors,
        });
      }

      const user = await UserModel.findById(req.authUserId);
      if (!user) {
        return res.status(404).json({
          success: false,
          message: 'User account not found',
        });
      }

      user.fullName = req.body.fullName.trim();
      if (req.body.phone !== undefined && isPlainString(req.body.phone)) {
        user.phone = req.body.phone.trim();
      }
      if (req.body.bio !== undefined && isPlainString(req.body.bio)) {
        user.bio = req.body.bio.trim();
      }

      await user.save();

      return res.status(200).json({
        success: true,
        message: 'Profile updated successfully',
        data: {
          user: user.toPublicJSON(),
        },
      });
    } catch (error) {
      return next(error);
    }
  }

  async function changePassword(req, res, next) {
    try {
      const errors = validateChangePasswordInput(req.body);
      if (errors.length > 0) {
        return res.status(400).json({
          success: false,
          message: errors[0],
          errors,
        });
      }

      const user = await UserModel.findById(req.authUserId).select('+password');
      if (!user) {
        return res.status(404).json({
          success: false,
          message: 'User account not found',
        });
      }

      const isCurrentValid = await user.comparePassword(req.body.currentPassword);
      if (!isCurrentValid) {
        return res.status(401).json({
          success: false,
          message: 'Current password is incorrect',
        });
      }

      user.password = req.body.newPassword;
      await user.save();

      return res.status(200).json({
        success: true,
        message: 'Password changed successfully',
      });
    } catch (error) {
      return next(error);
    }
  }

  return {
    getProfile,
    updateProfile,
    changePassword,
  };
}

module.exports = createUserController;
