const { body, validationResult } = require('express-validator');

/**
 * Middleware to validate incoming order data.
 */
const validateOrder = [
    body('listingId').isString().notEmpty().withMessage('Listing ID is required'),
    body('quantity').isFloat({ min: 0.1 }).withMessage('Quantity must be greater than 0'),
    body('totalPrice').isFloat({ min: 1 }).withMessage('Total price must be valid'),
    body('currency').isString().isLength({ min: 3, max: 3 }).withMessage('Currency must be a 3-letter code'),
    (req, res, next) => {
        const errors = validationResult(req);
        if (!errors.isEmpty()) {
            return res.status(400).json({ errors: errors.array() });
        }
        next();
    }
];

/**
 * Middleware to validate payment initiation.
 */
const validatePayment = [
    body('orderId').isString().notEmpty().withMessage('Order ID is required'),
    body('phoneNumber').isMobilePhone('any').withMessage('Valid phone number is required'),
    body('amount').isFloat({ min: 1 }).withMessage('Amount must be valid'),
    (req, res, next) => {
        const errors = validationResult(req);
        if (!errors.isEmpty()) {
            return res.status(400).json({ errors: errors.array() });
        }
        next();
    }
];

module.exports = { validateOrder, validatePayment };
