const momoService = require('../services/momoService');
const airtelService = require('../services/airtelService');

/**
 * Controller to handle collection of money from buyers.
 */
exports.collectMoney = async (req, res) => {
  const { amount, currency, phoneNumber, provider, orderId } = req.body;

  // Basic Input Validation
  if (!amount || !phoneNumber || !provider || !orderId) {
    return res.status(400).json({ error: "Missing required fields: amount, phoneNumber, provider, orderId" });
  }

  try {
    let result;
    if (provider.toLowerCase() === 'mtn') {
      result = await momoService.requestToPay(amount, currency || 'UGX', phoneNumber, orderId);
    } else if (provider.toLowerCase() === 'airtel') {
      result = await airtelService.requestToPay(amount, currency || 'UGX', phoneNumber, orderId);
    } else {
      return res.status(400).json({ error: "Invalid provider. Supported: mtn, airtel" });
    }

    res.status(202).json({
      message: "Payment request initiated",
      transactionId: result.transactionId,
      provider: provider
    });
  } catch (error) {
    console.error("Collection Error:", error.message);
    res.status(500).json({ error: error.message || "Failed to initiate payment" });
  }
};

/**
 * Controller to check status of a transaction.
 */
exports.checkStatus = async (req, res) => {
  const { transactionId } = req.params;
  const { provider } = req.query;

  if (!transactionId || !provider) {
    return res.status(400).json({ error: "transactionId and provider query param are required" });
  }

  try {
    let status;
    if (provider.toLowerCase() === 'mtn') {
      status = await momoService.getTransactionStatus(transactionId);
    } else if (provider.toLowerCase() === 'airtel') {
      status = await airtelService.getTransactionStatus(transactionId);
    }
    res.json(status);
  } catch (error) {
    res.status(500).json({ error: "Failed to fetch status" });
  }
};

/**
 * Controller to disburse money to farmers.
 * Note: High security required here (Internal Admin auth).
 */
exports.disburseMoney = async (req, res) => {
  // Logic for paying out to Farmer's wallet
  res.status(501).json({ message: "Disbursement logic currently in development" });
};
