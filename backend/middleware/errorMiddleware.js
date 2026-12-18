function notFoundHandler(req, res) {
  return res.status(404).json({
    success: false,
    message: `Route not found: ${req.method} ${req.originalUrl}`,
  });
}

function errorHandler(err, req, res, _next) {
  if (err && err.name === 'ValidationError') {
    const errors = Object.values(err.errors || {}).map((e) => e.message);
    return res.status(400).json({
      success: false,
      message: errors[0] || 'Validation failed',
      errors,
    });
  }

  if (err && err.code === 11000) {
    return res.status(409).json({
      success: false,
      message: 'An account with this email address already exists',
    });
  }

  if (err && err.name === 'CastError') {
    return res.status(400).json({
      success: false,
      message: 'Invalid resource identifier format',
    });
  }

  if (err && err.type === 'entity.parse.failed') {
    return res.status(400).json({
      success: false,
      message: 'Malformed JSON request payload',
    });
  }

  const statusCode = err && err.statusCode ? err.statusCode : 500;
  const message =
    statusCode === 500 && process.env.NODE_ENV === 'production'
      ? 'Internal server error'
      : (err && err.message) || 'Internal server error';

  if (statusCode === 500 && process.env.NODE_ENV !== 'test') {
    console.error('[Server Error]', err);
  }

  return res.status(statusCode).json({
    success: false,
    message,
  });
}

module.exports = {
  notFoundHandler,
  errorHandler,
};
