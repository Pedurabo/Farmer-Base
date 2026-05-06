const admin = require('firebase-admin');

/**
 * Fraud Detection Service for FarmerBase
 *
 * Implements rule-based detection for:
 * 1. Velocity (Rapid repeat orders)
 * 2. Abnormal Payment Patterns
 * 3. Fake Account Indicators
 */
class FraudService {
    constructor() {
        this.db = admin.firestore();
    }

    /**
     * Main entry point to analyze a transaction/order for fraud.
     * @param {Object} orderData The order details
     * @returns {Object} Result of the analysis
     */
    async analyzeOrder(orderData) {
        const { userId, totalPrice, id: orderId } = orderData;
        const alerts = [];

        // 1. Velocity Check: Multiple orders in seconds
        const velocityAlert = await this.checkVelocity(userId);
        if (velocityAlert) alerts.push(velocityAlert);

        // 2. Abnormal Payment Pattern
        const paymentAlert = await this.checkPaymentPattern(userId, totalPrice);
        if (paymentAlert) alerts.push(paymentAlert);

        // 3. Fake Account Check
        const fakeAccountAlert = await this.checkFakeAccount(userId, totalPrice);
        if (fakeAccountAlert) alerts.push(fakeAccountAlert);

        if (alerts.length > 0) {
            await this.flagOrder(orderId, userId, alerts);
            return { isSuspicious: true, reasons: alerts };
        }

        return { isSuspicious: false };
    }

    /**
     * Rule 1: Detect if user placed > 3 orders in the last 60 seconds.
     */
    async checkVelocity(userId) {
        const sixtySecondsAgo = new Date(Date.now() - 60000);
        const recentOrders = await this.db.collection('orders')
            .where('userId', '==', userId)
            .where('timestamp', '>=', sixtySecondsAgo)
            .get();

        if (recentOrders.size >= 3) {
            return {
                type: 'VELOCITY_ATTACK',
                severity: 'HIGH',
                description: `User placed ${recentOrders.size} orders in 60 seconds.`
            };
        }
        return null;
    }

    /**
     * Rule 2: Detect if order value is 5x higher than the user's average.
     */
    async checkPaymentPattern(userId, currentAmount) {
        const pastOrders = await this.db.collection('orders')
            .where('userId', '==', userId)
            .limit(10)
            .get();

        if (pastOrders.size > 2) {
            let total = 0;
            pastOrders.forEach(doc => total += doc.data().totalPrice);
            const average = total / pastOrders.size;

            if (currentAmount > average * 5) {
                return {
                    type: 'ABNORMAL_PAYMENT',
                    severity: 'MEDIUM',
                    description: `Transaction amount ${currentAmount} is significantly higher than average ${average.toFixed(2)}.`
                };
            }
        }
        return null;
    }

    /**
     * Rule 3: New account (< 24h) making a high value transaction.
     */
    async checkFakeAccount(userId, currentAmount) {
        const userDoc = await this.db.collection('users').doc(userId).get();
        if (!userDoc.exists) return null;

        const userData = userDoc.data();
        const accountAgeHours = (Date.now() - userData.createdAt.toDate()) / (1000 * 60 * 60);

        if (accountAgeHours < 24 && currentAmount > 500000) { // Example threshold 500k UGX
            return {
                type: 'FAKE_ACCOUNT_INDICATOR',
                severity: 'CRITICAL',
                description: `New account (< 24h old) attempting high value transaction: ${currentAmount}.`
            };
        }
        return null;
    }

    /**
     * Store fraud alert in Firestore for admin review.
     */
    async flagOrder(orderId, userId, alerts) {
        await this.db.collection('fraud_alerts').add({
            orderId,
            userId,
            alerts,
            status: 'PENDING_REVIEW',
            timestamp: admin.firestore.FieldValue.serverTimestamp()
        });

        // Optionally update the order status to 'FLAGGED'
        await this.db.collection('orders').doc(orderId).update({
            fraudStatus: 'FLAGGED'
        });
    }
}

module.exports = new FraudService();

/**
 * ML Anomaly Detection Suggestion (Upgrade Path):
 *
 * Move from hard-coded thresholds to an Isolation Forest or Autoencoder model.
 * 1. Features: [hour_of_day, transaction_count_1h, amount_z_score, user_age_days, geo_velocity].
 * 2. Model: Train on historical transaction data using unsupervised learning.
 * 3. Inference: Python (Scikit-learn/PyTorch) microservice that returns a 'risk_score' (0-1).
 */
