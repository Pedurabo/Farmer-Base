const express = require('express');
const router = express.Router();
const paymentController = require('../controllers/paymentController');
const authenticate = require('../middleware/authMiddleware');
const { paymentLimiter } = require('../middleware/rateLimitMiddleware');
const { validatePayment } = require('../middleware/validationMiddleware');

/**
 * All payment routes are protected by JWT authentication.
 */
router.use(authenticate);

/**
 * Route to initiate a collection (Buyer paying for produce)
 * Uses paymentLimiter to prevent spam and validatePayment for data integrity.
 */
router.post('/collect', paymentLimiter, validatePayment, paymentController.collectMoney);

/**
 * Route to check payment status
 */
router.get('/status/:transactionId', paymentController.checkStatus);

/**
 * Route to disburse money (Paying the Farmer after delivery)
 * Uses paymentLimiter and validation.
 */
router.post('/disburse', paymentLimiter, validatePayment, paymentController.disburseMoney);

module.exports = router;
