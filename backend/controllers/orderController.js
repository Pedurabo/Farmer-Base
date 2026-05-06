const admin = require('../config/firebaseAdmin');
const notificationService = require('../services/notificationService');

const db = admin.firestore();

/**
 * Utility to fetch a user's FCM token from any role collection.
 */
async function getUserToken(userId) {
  const collections = ['farmers', 'buyers', 'transporters'];
  for (const col of collections) {
    const doc = await db.collection(col).document(userId).get();
    if (doc.exists && doc.data().fcmToken) {
      return doc.data().fcmToken;
    }
  }
  return null;
}

/**
 * Triggered when a Buyer places a new order.
 * NOTIFY: Farmer
 */
exports.placeOrder = async (req, res) => {
  const { buyerId, farmerId, listingId, quantity, totalPrice } = req.body;

  try {
    const orderRef = db.collection('orders').doc();
    const orderData = {
      id: orderRef.id,
      buyerId,
      farmerId,
      listingId,
      quantity,
      totalPrice,
      status: 'pending',
      createdAt: admin.firestore.FieldValue.serverTimestamp()
    };

    await orderRef.set(orderData);

    // TRIGGER NOTIFICATION
    const farmerToken = await getUserToken(farmerId);
    if (farmerToken) {
      await notificationService.sendNotification(
        farmerToken,
        'New Order Received! 🌾',
        `A buyer has requested ${quantity} units of your produce. View details to accept.`,
        { orderId: orderRef.id, type: 'NEW_ORDER' }
      );
    }

    res.status(201).json({ message: 'Order placed', orderId: orderRef.id });
  } catch (error) {
    res.status(500).json({ error: error.message });
  }
};

/**
 * Triggered when a Farmer accepts an order.
 * NOTIFY: Buyer
 */
exports.acceptOrder = async (req, res) => {
  const { orderId } = req.params;

  try {
    const orderRef = db.collection('orders').doc(orderId);
    const order = (await orderRef.get()).data();

    await orderRef.update({ status: 'accepted' });

    // TRIGGER NOTIFICATION
    const buyerToken = await getUserToken(order.buyerId);
    if (buyerToken) {
      await notificationService.sendNotification(
        buyerToken,
        'Order Accepted! ✅',
        'The farmer has accepted your order. We are now assigning a transporter.',
        { orderId: orderId, status: 'accepted' }
      );
    }

    res.json({ message: 'Order accepted' });
  } catch (error) {
    res.status(500).json({ error: error.message });
  }
};

/**
 * Triggered when delivery status changes.
 * NOTIFY: Buyer + Farmer
 */
exports.updateDeliveryStatus = async (req, res) => {
  const { deliveryId, status } = req.body; // 'in-transit', 'delivered'

  try {
    const deliveryRef = db.collection('deliveries').doc(deliveryId);
    const delivery = (await deliveryRef.get()).data();
    const order = (await db.collection('orders').doc(delivery.orderId).get()).data();

    await deliveryRef.update({ status });
    await db.collection('orders').doc(delivery.orderId).update({ status });

    const buyerToken = await getUserToken(order.buyerId);
    const farmerToken = await getUserToken(order.farmerId);

    const payloads = {
      'in-transit': {
        title: 'Produce in Transit! 🚚',
        body: 'Your delivery is on its way to the destination.'
      },
      'delivered': {
        title: 'Delivery Successful! 📦',
        body: 'The produce has been successfully delivered and received.'
      }
    };

    const notification = payloads[status];
    if (notification) {
      if (buyerToken) await notificationService.sendNotification(buyerToken, notification.title, notification.body, { deliveryId, status });
      if (farmerToken) await notificationService.sendNotification(farmerToken, notification.title, notification.body, { deliveryId, status });
    }

    res.json({ message: `Status updated to ${status}` });
  } catch (error) {
    res.status(500).json({ error: error.message });
  }
};
