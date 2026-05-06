const admin = require('../config/firebaseAdmin');
const db = admin.firestore();

/**
 * TRIGGER: On Order Completion
 * Logic: Updates Farmer, Buyer, and System analytics using atomic increments.
 * This avoids race conditions and ensures data consistency.
 */
exports.handleOrderCompletion = async (orderId) => {
  try {
    const orderDoc = await db.collection('orders').doc(orderId).get();
    if (!orderDoc.exists) return;

    val order = orderDoc.data();
    if (order.status !== 'delivered') return;

    const { farmerId, buyerId, product, totalPrice, currency, quantity } = order;

    const batch = db.batch();

    // 1. Update Farmer Analytics
    const farmerAnalyticsRef = db.collection('farmer_analytics').doc(farmerId);
    batch.set(farmerAnalyticsRef, {
      totalOrders: admin.firestore.FieldValue.increment(1),
      completedOrders: admin.firestore.FieldValue.increment(1),
      [`totalEarnings.${currency}`]: admin.firestore.FieldValue.increment(totalPrice),
      // Update escrow: subtract since it's now completed
      [`escrowBalance.${currency}`]: admin.firestore.FieldValue.increment(-totalPrice)
    }, { merge: true });

    // 2. Update Buyer Analytics
    const buyerAnalyticsRef = db.collection('buyer_analytics').doc(buyerId);
    batch.set(buyerAnalyticsRef, {
      totalOrders: admin.firestore.FieldValue.increment(1),
      [`totalSpent.${currency}`]: admin.firestore.FieldValue.increment(totalPrice),
      favoriteProducts: admin.firestore.FieldValue.arrayUnion(product),
      lastPurchaseDate: admin.firestore.FieldValue.serverTimestamp()
    }, { merge: true });

    // 3. Update Global System Analytics
    const systemAnalyticsRef = db.collection('system_analytics').doc('global_stats');
    batch.set(systemAnalyticsRef, {
      totalTransactions: admin.firestore.FieldValue.increment(1),
      [`totalRevenue.${currency}`]: admin.firestore.FieldValue.increment(totalPrice),
      [`currencyBreakdown.${currency}`]: admin.firestore.FieldValue.increment(totalPrice)
    }, { merge: true });

    await batch.commit();
    console.log(`Analytics updated for order: ${orderId}`);

  } catch (error) {
    console.error('Analytics Trigger Error:', error);
  }
};

/**
 * TRIGGER: On New Order Created (Initial Payment)
 * Logic: Adds funds to the Farmer's escrow balance.
 */
exports.handleOrderCreated = async (orderId) => {
    const orderDoc = await db.collection('orders').doc(orderId).get();
    const { farmerId, totalPrice, currency } = orderDoc.data();

    await db.collection('farmer_analytics').doc(farmerId).set({
        [`escrowBalance.${currency}`]: admin.firestore.FieldValue.increment(totalPrice)
    }, { merge: true });
};
