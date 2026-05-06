import React, { useState, useEffect } from 'react';
import { db } from '../firebase';
import {
  collection,
  onSnapshot,
  doc,
  updateDoc,
  query,
  where,
  getDocs,
  serverTimestamp
} from 'firebase/firestore';
import {
  Truck,
  UserPlus,
  Clock,
  CheckCircle2,
  MapPin,
  Calendar,
  ChevronRight,
  MoreVertical
} from 'lucide-react';

export default function DeliveryManagement() {
  const [deliveries, setDeliveries] = useState([]);
  const [transporters, setTransporters] = useState([]);
  const [loading, setLoading] = useState(true);
  const [selectedDelivery, setSelectedDelivery] = useState(null);
  const [isAssignModalOpen, setIsAssignModalOpen] = useState(false);

  useEffect(() => {
    // Fetch all deliveries
    const q = query(collection(db, 'deliveries'));
    const unsubscribe = onSnapshot(q, (snapshot) => {
      const list = snapshot.docs.map(doc => ({
        id: doc.id,
        ...doc.data()
      }));
      setDeliveries(list);
      setLoading(false);
    });

    // Fetch all transporters for assignment
    const fetchTransporters = async () => {
      const qT = query(collection(db, 'users'), where('role', '==', 'transporter'));
      const snapshot = await getDocs(qT);
      setTransporters(snapshot.docs.map(doc => ({ id: doc.id, ...doc.data() })));
    };
    fetchTransporters();

    return () => unsubscribe();
  }, []);

  const handleAssignTransporter = async (transporterId) => {
    if (!selectedDelivery) return;
    try {
      const deliveryRef = doc(db, 'deliveries', selectedDelivery.id);
      await updateDoc(deliveryRef, {
        transporterId: transporterId,
        status: 'assigned',
        assignedAt: serverTimestamp()
      });
      setIsAssignModalOpen(false);
      setSelectedDelivery(null);
    } catch (error) {
      alert("Assignment failed: " + error.message);
    }
  };

  const updateStatus = async (deliveryId, newStatus) => {
    try {
      const deliveryRef = doc(db, 'deliveries', deliveryId);
      const updates = { status: newStatus };
      if (newStatus === 'delivered') updates.endTime = Date.now();
      if (newStatus === 'in-transit') updates.startTime = Date.now();

      await updateDoc(deliveryRef, updates);
    } catch (error) {
      alert("Update failed: " + error.message);
    }
  };

  if (loading) return <div className="p-8 text-center">Loading Logistics Data...</div>;

  return (
    <div className="space-y-6">
      <div className="flex justify-between items-center">
        <div>
          <h2 className="text-2xl font-bold text-gray-800">Logistics & Deliveries</h2>
          <p className="text-sm text-gray-500">Manage transporter assignments and track shipment progress</p>
        </div>
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        {/* Delivery List */}
        <div className="lg:col-span-2 space-y-4">
          {deliveries.map((delivery) => (
            <div
              key={delivery.id}
              onClick={() => setSelectedDelivery(delivery)}
              className={`bg-white p-5 rounded-xl border transition cursor-pointer hover:shadow-md ${
                selectedDelivery?.id === delivery.id ? 'border-green-500 ring-1 ring-green-500' : 'border-gray-100'
              }`}
            >
              <div className="flex justify-between items-start">
                <div className="flex items-center space-x-4">
                  <div className={`p-3 rounded-lg ${
                    delivery.status === 'delivered' ? 'bg-green-100 text-green-600' : 'bg-blue-100 text-blue-600'
                  }`}>
                    <Truck size={24} />
                  </div>
                  <div>
                    <h4 className="font-bold text-gray-900">Order #{delivery.orderId.slice(-6).toUpperCase()}</h4>
                    <p className="text-sm text-gray-500">ID: {delivery.id}</p>
                  </div>
                </div>
                <span className={`px-2 py-1 rounded text-xs font-bold uppercase ${
                  delivery.status === 'delivered' ? 'bg-green-100 text-green-700' : 'bg-orange-100 text-orange-700'
                }`}>
                  {delivery.status}
                </span>
              </div>

              <div className="mt-4 flex items-center text-sm text-gray-600 space-x-6">
                <div className="flex items-center space-x-1">
                  <UserPlus size={14} />
                  <span>{delivery.transporterId ? 'Assigned' : 'Unassigned'}</span>
                </div>
                <div className="flex items-center space-x-1">
                  <Clock size={14} />
                  <span>Started: {delivery.startTime ? new Date(delivery.startTime).toLocaleTimeString() : 'N/A'}</span>
                </div>
              </div>
            </div>
          ))}
        </div>

        {/* Details Panel */}
        <div className="bg-white rounded-xl border border-gray-100 shadow-sm overflow-hidden h-fit sticky top-8">
          {selectedDelivery ? (
            <div className="p-6 space-y-6">
              <h3 className="font-bold text-lg border-b pb-4">Delivery Details</h3>

              <div className="space-y-4">
                <div className="flex items-start space-x-3">
                  <MapPin size={18} className="text-gray-400 mt-1" />
                  <div>
                    <p className="text-xs font-semibold text-gray-400 uppercase">Current Location</p>
                    <p className="text-sm">{selectedDelivery.lastLat ? `${selectedDelivery.lastLat}, ${selectedDelivery.lastLng}` : 'No GPS data yet'}</p>
                  </div>
                </div>

                <div className="flex items-start space-x-3">
                  <Calendar size={18} className="text-gray-400 mt-1" />
                  <div>
                    <p className="text-xs font-semibold text-gray-400 uppercase">Assigned Transporter</p>
                    <p className="text-sm font-medium">{selectedDelivery.transporterId || 'None'}</p>
                    {!selectedDelivery.transporterId && (
                      <button
                        onClick={() => setIsAssignModalOpen(true)}
                        className="mt-2 text-blue-600 text-xs font-bold hover:underline"
                      >
                        Assign Now
                      </button>
                    )}
                  </div>
                </div>
              </div>

              <div className="pt-4 border-t">
                <p className="text-xs font-semibold text-gray-400 uppercase mb-3">Timeline</p>
                <div className="space-y-4">
                  <TimelineItem status="Order Placed" active={true} />
                  <TimelineItem status="Transporter Assigned" active={!!selectedDelivery.transporterId} />
                  <TimelineItem status="In-Transit" active={selectedDelivery.status === 'in-transit' || selectedDelivery.status === 'delivered'} />
                  <TimelineItem status="Delivered" active={selectedDelivery.status === 'delivered'} />
                </div>
              </div>

              <div className="pt-6 flex flex-col space-y-2">
                <button
                  onClick={() => updateStatus(selectedDelivery.id, 'in-transit')}
                  className="w-full py-2 bg-blue-600 text-white rounded-lg text-sm font-bold hover:bg-blue-700"
                >
                  Force In-Transit
                </button>
                <button
                   onClick={() => updateStatus(selectedDelivery.id, 'delivered')}
                  className="w-full py-2 bg-green-600 text-white rounded-lg text-sm font-bold hover:bg-green-700"
                >
                  Mark as Delivered
                </button>
              </div>
            </div>
          ) : (
            <div className="p-12 text-center text-gray-400">
              <Truck size={48} className="mx-auto mb-4 opacity-10" />
              <p>Select a delivery to view details</p>
            </div>
          )}
        </div>
      </div>

      {/* Assignment Modal */}
      {isAssignModalOpen && (
        <div className="fixed inset-0 bg-black/50 flex items-center justify-center p-4 z-50">
          <div className="bg-white rounded-2xl w-full max-w-md p-6 shadow-2xl">
            <h3 className="text-xl font-bold mb-4">Select Transporter</h3>
            <div className="max-h-60 overflow-y-auto space-y-2">
              {transporters.map(t => (
                <button
                  key={t.id}
                  onClick={() => handleAssignTransporter(t.id)}
                  className="w-full text-left p-3 rounded-lg hover:bg-gray-50 border border-gray-100 transition flex justify-between items-center"
                >
                  <div>
                    <p className="font-bold">{t.name || 'Unnamed'}</p>
                    <p className="text-xs text-gray-500">{t.phone}</p>
                  </div>
                  <ChevronRight size={16} className="text-gray-400" />
                </button>
              ))}
            </div>
            <button
              onClick={() => setIsAssignModalOpen(false)}
              className="mt-6 w-full py-3 text-gray-500 font-bold"
            >
              Cancel
            </button>
          </div>
        </div>
      )}
    </div>
  );
}

const TimelineItem = ({ status, active }) => (
  <div className="flex items-center space-x-3">
    <div className={`w-2.5 h-2.5 rounded-full ${active ? 'bg-green-500' : 'bg-gray-200'}`} />
    <span className={`text-sm ${active ? 'text-gray-900 font-medium' : 'text-gray-400'}`}>{status}</span>
  </div>
);
