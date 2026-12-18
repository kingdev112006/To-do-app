const EMAIL_REGEX = /^[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\.[a-zA-Z]{2,}$/;
const DATE_REGEX = /^\d{4}-\d{2}-\d{2}$/;
const TIME_REGEX = /^([01]\d|2[0-3]):[0-5]\d$/;
const PRIORITIES = new Set(['High', 'Medium', 'Low']);
const STATUSES = new Set(['Pending', 'Completed']);

function isPlainString(value) {
  return typeof value === 'string';
}

function escapeRegex(str) {
  return str.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
}

function isValidCalendarDate(dateStr) {
  if (!isPlainString(dateStr) || !DATE_REGEX.test(dateStr)) {
    return false;
  }
  const [year, month, day] = dateStr.split('-').map(Number);
  const parsed = new Date(Date.UTC(year, month - 1, day));
  return (
    parsed.getUTCFullYear() === year &&
    parsed.getUTCMonth() === month - 1 &&
    parsed.getUTCDate() === day
  );
}

function isValidTime(timeStr) {
  return isPlainString(timeStr) && TIME_REGEX.test(timeStr);
}

function validatePasswordStrength(password) {
  if (!isPlainString(password)) {
    return 'Password must be a valid string';
  }
  if (password.length < 8 || password.length > 72) {
    return 'Password must be between 8 and 72 characters';
  }
  if (!/[A-Za-z]/.test(password) || !/\d/.test(password)) {
    return 'Password must contain at least one letter and one number';
  }
  return null;
}

function validateRegisterInput(body) {
  const errors = [];
  const { fullName, email, password, confirmPassword } = body || {};

  if (!isPlainString(fullName) || fullName.trim().length < 2 || fullName.trim().length > 80) {
    errors.push('Full name must be between 2 and 80 characters');
  }
  if (!isPlainString(email) || !EMAIL_REGEX.test(email.trim())) {
    errors.push('Please provide a valid email address');
  }
  const pwErr = validatePasswordStrength(password);
  if (pwErr) {
    errors.push(pwErr);
  }
  if (!isPlainString(confirmPassword) || confirmPassword !== password) {
    errors.push('Confirm password must match password');
  }

  return errors;
}

function validateLoginInput(body) {
  const errors = [];
  const { email, password } = body || {};

  if (!isPlainString(email) || !EMAIL_REGEX.test(email.trim())) {
    errors.push('Please provide a valid email address');
  }
  if (!isPlainString(password) || password.length === 0) {
    errors.push('Password is required');
  }

  return errors;
}

function validateTaskInput(body, { partial = false } = {}) {
  const errors = [];
  const data = body || {};

  if (!partial || data.title !== undefined) {
    if (!isPlainString(data.title) || data.title.trim().length === 0) {
      errors.push('Task title is required');
    } else if (data.title.trim().length > 120) {
      errors.push('Task title cannot exceed 120 characters');
    }
  }

  if (data.description !== undefined) {
    if (!isPlainString(data.description)) {
      errors.push('Description must be text');
    } else if (data.description.trim().length > 1000) {
      errors.push('Description cannot exceed 1000 characters');
    }
  }

  if (!partial || data.priority !== undefined) {
    if (!isPlainString(data.priority) || !PRIORITIES.has(data.priority)) {
      errors.push('Priority must be High, Medium, or Low');
    }
  }

  if (!partial || data.dueDate !== undefined) {
    if (!isValidCalendarDate(data.dueDate)) {
      errors.push('Due date must be a valid date in YYYY-MM-DD format');
    }
  }

  if (!partial || data.dueTime !== undefined) {
    if (!isValidTime(data.dueTime)) {
      errors.push('Due time must be a valid time in HH:mm (24-hour) format');
    }
  }

  if (data.status !== undefined) {
    if (!isPlainString(data.status) || !STATUSES.has(data.status)) {
      errors.push('Status must be Pending or Completed');
    }
  }

  return errors;
}

function validateProfileInput(body) {
  const errors = [];
  const data = body || {};

  if (!isPlainString(data.fullName) || data.fullName.trim().length < 2 || data.fullName.trim().length > 80) {
    errors.push('Full name must be between 2 and 80 characters');
  }
  if (data.phone !== undefined) {
    if (!isPlainString(data.phone) || data.phone.trim().length > 20) {
      errors.push('Phone number cannot exceed 20 characters');
    }
  }
  if (data.bio !== undefined) {
    if (!isPlainString(data.bio) || data.bio.trim().length > 240) {
      errors.push('Bio cannot exceed 240 characters');
    }
  }

  return errors;
}

function validateChangePasswordInput(body) {
  const errors = [];
  const { currentPassword, newPassword, confirmPassword } = body || {};

  if (!isPlainString(currentPassword) || currentPassword.length === 0) {
    errors.push('Current password is required');
  }
  const pwErr = validatePasswordStrength(newPassword);
  if (pwErr) {
    errors.push(`New ${pwErr.charAt(0).toLowerCase()}${pwErr.slice(1)}`);
  }
  if (!isPlainString(confirmPassword) || confirmPassword !== newPassword) {
    errors.push('Confirm password must match new password');
  }
  if (isPlainString(currentPassword) && isPlainString(newPassword) && currentPassword === newPassword) {
    errors.push('New password must be different from your current password');
  }

  return errors;
}

module.exports = {
  isPlainString,
  escapeRegex,
  isValidCalendarDate,
  isValidTime,
  validateRegisterInput,
  validateLoginInput,
  validateTaskInput,
  validateProfileInput,
  validateChangePasswordInput,
};
