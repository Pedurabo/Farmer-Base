const admin = require('../config/firebaseAdmin');

/**
 * Service to handle Firebase Cloud Messaging (FCM) operations.
 */
class NotificationService {

  /**
   * Sends a notification to one or more devices.
   * @param {string|string[]} target - A single FCM token or an array of tokens.
   * @param {string} title - Title of the notification.
   * @param {string} body - Body text of the notification.
   * @param {object} data - Optional key-value pairs for the data payload.
   */
  async sendNotification(target, title, body, data = {}) {
    try {
      const message = {
        notification: { title, body },
        data: data,
      };

      if (Array.isArray(target)) {
        // Handle Multicast (Multiple Tokens)
        if (target.length === 0) return;

        const response = await admin.messaging().sendEachForMulticast({
          tokens: target,
          ...message
        });

        console.log(`Successfully sent ${response.successCount} messages; ${response.failureCount} failed.`);

        // Clean up invalid tokens if necessary
        if (response.failureCount > 0) {
          response.responses.forEach((resp, idx) => {
            if (!resp.success) {
              console.error(`Token at index ${idx} error:`, resp.error.message);
            }
          });
        }
        return response;

      } else {
        // Handle Single User
        const response = await admin.messaging().send({
          token: target,
          ...message
        });
        console.log('Successfully sent single message:', response);
        return response;
      }
    } catch (error) {
      console.error('Error sending FCM message:', error);
      throw error;
    }
  }

  /**
   * Specifically for Delivery updates.
   */
  async notifyDeliveryUpdate(token, status, deliveryId) {
    const title = 'Delivery Update';
    const body = `Your delivery #${deliveryId.takeLast(6)} is now ${status}.`;
    return this.sendNotification(token, title, body, { deliveryId, status });
  }
}

module.exports = new NotificationService();
