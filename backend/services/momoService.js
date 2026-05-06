const axios = require('axios');
const { v4: uuidv4 } = require('uuid');

/**
 * MTN MoMo Service
 * Integration with MTN MoMo Sandbox/Production APIs.
 */
class MoMoService {
  constructor() {
    this.baseUrl = process.env.MTN_MOMO_BASE_URL;
    this.subscriptionKey = process.env.MTN_MOMO_SUBSCRIPTION_KEY;
  }

  /**
   * Get Access Token from MTN
   */
  async getAccessToken() {
    // In production, you would use Basic Auth with UserID and API Key
    // For sandbox, the implementation varies based on your provider setup
    try {
      const response = await axios.post(`${this.baseUrl}/collection/token/`, {}, {
        headers: {
          'Ocp-Apim-Subscription-Key': this.subscriptionKey,
          'Authorization': `Basic ${Buffer.from(process.env.MTN_MOMO_USER_ID + ':' + process.env.MTN_MOMO_API_KEY).toString('base64')}`
        }
      });
      return response.data.access_token;
    } catch (error) {
      console.error("MoMo Token Error:", error.response ? error.response.data : error.message);
      throw new Error("Failed to authenticate with MTN MoMo");
    }
  }

  /**
   * Initiate Request to Pay (Collection)
   */
  async requestToPay(amount, currency, phoneNumber, orderId) {
    const token = await this.getAccessToken();
    const externalId = orderId;
    const transactionId = uuidv4(); // Unique ID for this request

    const payload = {
      amount: amount.toString(),
      currency: currency,
      externalId: externalId,
      payer: {
        partyIdType: "MSISDN",
        partyId: phoneNumber
      },
      payerMessage: `Payment for FarmerBase Order ${orderId}`,
      payeeNote: "FarmerBase Marketplace"
    };

    try {
      await axios.post(`${this.baseUrl}/collection/v1_0/requesttopay`, payload, {
        headers: {
          'Authorization': `Bearer ${token}`,
          'X-Reference-Id': transactionId,
          'X-Target-Environment': 'sandbox', // Use 'production' in live
          'Ocp-Apim-Subscription-Key': this.subscriptionKey,
          'Content-Type': 'application/json'
        }
      });

      return { transactionId };
    } catch (error) {
      console.error("MoMo Pay Error:", error.response ? error.response.data : error.message);
      throw new Error("MTN MoMo collection request failed");
    }
  }

  /**
   * Check status of a collection request
   */
  async getTransactionStatus(transactionId) {
    const token = await this.getAccessToken();
    try {
      const response = await axios.get(`${this.baseUrl}/collection/v1_0/requesttopay/${transactionId}`, {
        headers: {
          'Authorization': `Bearer ${token}`,
          'X-Target-Environment': 'sandbox',
          'Ocp-Apim-Subscription-Key': this.subscriptionKey
        }
      });
      return response.data;
    } catch (error) {
      throw new Error("Could not fetch MTN transaction status");
    }
  }
}

module.exports = new MoMoService();
