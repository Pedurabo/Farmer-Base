const admin = require('firebase-admin');

/**
 * JWT Authentication Middleware using Firebase Admin SDK.
 * Verifies the ID token passed in the Authorization header.
 */
const authenticate = async (req, res, next) => {
    const authHeader = req.headers.authorization;

    if (!authHeader || !authHeader.startsWith('Bearer ')) {
        return res.status(401).json({ error: 'No token provided' });
    }

    const idToken = authHeader.split('Bearer ')[1];

    try {
        const decodedToken = await admin.auth().verifyIdToken(idToken);
        req.user = decodedToken; // Add decoded user info to request object
        next();
    } catch (error) {
        console.error('Error verifying Firebase ID token:', error);
        res.status(403).json({ error: 'Unauthorized access' });
    }
};

module.exports = authenticate;
