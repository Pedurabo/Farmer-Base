const admin = require('firebase-admin');
const path = require('path');

/**
 * Initialize Firebase Admin SDK.
 * Note: You must place your service-account-file.json in the backend/config/ directory.
 */
const serviceAccountPath = path.join(__dirname, 'service-account-file.json');

try {
  admin.initializeApp({
    credential: admin.credential.cert(require(serviceAccountPath)),
    // Optional: databaseURL: "https://your-project-id.firebaseio.com"
  });
  console.log('Firebase Admin initialized successfully.');
} catch (error) {
  console.error('Firebase Admin initialization error:', error.stack);
}

module.exports = admin;
