const crypto = require('crypto');
const jwt = require('jsonwebtoken');

let ephemeralFallbackSecret = null;

function getJwtSecret() {
  if (process.env.JWT_SECRET && process.env.JWT_SECRET.trim().length > 0) {
    return process.env.JWT_SECRET.trim();
  }
  if (!ephemeralFallbackSecret) {
    ephemeralFallbackSecret = crypto.randomBytes(32).toString('hex');
    if (process.env.NODE_ENV !== 'test') {
      console.warn(
        '[Security Notice] JWT_SECRET is not set in environment; using ephemeral in-memory secret for this process.'
      );
    }
  }
  return ephemeralFallbackSecret;
}

function signToken(userId) {
  return jwt.sign({ userId: String(userId) }, getJwtSecret(), {
    expiresIn: process.env.JWT_EXPIRES_IN || '7d',
  });
}

function verifyToken(token) {
  return jwt.verify(token, getJwtSecret());
}

module.exports = {
  signToken,
  verifyToken,
};
