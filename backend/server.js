require('dotenv').config();
const express = require('express');
const cors = require('cors');
const helmet = require('helmet');
const morgan = require('morgan');
const admin = require('firebase-admin');

// Initialize Firebase Admin (Required for authMiddleware)
if (!admin.apps.length) {
    admin.initializeApp({
        credential: admin.credential.applicationDefault(),
    });
}

const paymentRoutes = require('./routes/paymentRoutes');
const orderRoutes = require('./routes/orderRoutes');
const { apiLimiter } = require('./middleware/rateLimitMiddleware');
const errorHandler = require('./middleware/errorMiddleware');

const app = express();
const PORT = process.env.PORT || 5000;

// 1. Security & Logging Middleware
app.use(helmet()); // Basic security headers
app.use(cors()); // Enable CORS
app.use(morgan('combined')); // Request logging
app.use(express.json({ limit: '10kb' })); // Body parser with payload limit

// 2. Global Rate Limiter
app.use('/api/', apiLimiter);

// 3. Routes
app.get('/', (req, res) => {
    res.json({
        message: "FarmerBase Production API",
        status: "Running"
    });
});

app.use('/api/v1/payments', paymentRoutes);
app.use('/api/v1/orders', orderRoutes);

// 4. Centralized Error Handling
app.use(errorHandler);

app.listen(PORT, () => {
    console.log(`[Production] Server hardened and running on port ${PORT}`);
});
