import React, { useState, useEffect } from 'react';
import { db } from '../firebase';
import {
  collection,
  onSnapshot,
  doc,
  updateDoc,
  query,
  orderBy
} from 'firebase/firestore';
import {
  CreditCard,
  CheckCircle2,
  AlertCircle,
  Lock,
  Unlock,
  Filter,
  DollarSign
} from 'lucide-react';

export default function PaymentDashboard() {
  const [payments, setPayments] = useState([]);
  const [loading, setLoading] = useState(true);
  const [currencyFilter, setCurrencyFilter] = useState('all');

  useEffect(() => {
    const q = query(collection(db, 'payments'), orderBy('id', 'desc'));
    const unsubscribe = onSnapshot(q, (snapshot) => {
      const paymentList = snapshot.docs.map(doc => ({
        id: doc.id,
        ...doc.data()
      }));
      setPayments(paymentList);
      setLoading(false);
    }, (error) => {
      console.error("Error fetching payments:", error);
      setLoading(false);
    });

    return () => unsubscribe();
  }, []);

  const updatePaymentStatus = async (paymentId, newStatus) => {
    try {
      const paymentRef = doc(db, 'payments', paymentId);
      await updateDoc(paymentRef, {
        status: newStatus,
        updatedAt: new Date().toISOString()
      });
    } catch (error) {
      alert("Failed to update payment: " + error.message);
    }
  };

  const filteredPayments = currencyFilter === 'all'
    ? payments
    : payments.filter(p => p.currency === currencyFilter);

  const getStatusBadge = (status) => {
    switch (status) {
      case 'released': return 'bg-green-100 text-green-700 border-green-200';
      case 'held': return 'bg-blue-100 text-blue-700 border-blue-200';
      case 'pending': return 'bg-yellow-100 text-yellow-700 border-yellow-200';
      case 'failed': return 'bg-red-100 text-red-700 border-red-200';
      default: return 'bg-gray-100 text-gray-700 border-gray-200';
    }
  };

  if (loading) return (
    <div className="flex justify-center items-center h-64">
      <div className="animate-spin rounded-full h-8 w-8 border-b-2 border-green-600"></div>
    </div>
  );

  return (
    <div className="space-y-6">
      <div className="flex justify-between items-center">
        <div>
          <h2 className="text-2xl font-bold text-gray-800">Financial Escrow</h2>
          <p className="text-sm text-gray-500">Monitor and manage marketplace transactions</p>
        </div>

        <div className="flex items-center space-x-3 bg-white p-2 rounded-lg border border-gray-200">
          <Filter size={18} className="text-gray-400" />
          <select
            value={currencyFilter}
            onChange={(e) => setCurrencyFilter(e.target.value)}
            className="text-sm bg-transparent outline-none pr-4"
          >
            <option value="all">All Currencies</option>
            <option value="UGX">UGX (Uganda)</option>
            <option value="KES">KES (Kenya)</option>
          </select>
        </div>
      </div>

      <div className="bg-white rounded-xl shadow-sm border border-gray-100 overflow-hidden">
        <table className="w-full text-left">
          <thead className="bg-gray-50 border-b border-gray-100">
            <tr>
              <th className="px-6 py-4 text-xs font-semibold text-gray-500 uppercase">Transaction ID</th>
              <th className="px-6 py-4 text-xs font-semibold text-gray-500 uppercase">Order Ref</th>
              <th className="px-6 py-4 text-xs font-semibold text-gray-500 uppercase">Amount</th>
              <th className="px-6 py-4 text-xs font-semibold text-gray-500 uppercase">Status</th>
              <th className="px-6 py-4 text-xs font-semibold text-gray-500 uppercase text-right">Escrow Actions</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-gray-100">
            {filteredPayments.map((payment) => (
              <tr key={payment.id} className="hover:bg-gray-50 transition">
                <td className="px-6 py-4">
                  <span className="font-mono text-xs text-gray-600">#{payment.id.slice(-8).toUpperCase()}</span>
                </td>
                <td className="px-6 py-4">
                  <span className="text-sm text-gray-500 font-medium">Order: {payment.orderId.slice(-6)}</span>
                </td>
                <td className="px-6 py-4">
                  <div className="flex flex-col">
                    <span className="text-sm font-bold text-gray-900">
                      {new Intl.NumberFormat().format(payment.amount)} {payment.currency}
                    </span>
                  </div>
                </td>
                <td className="px-6 py-4">
                  <span className={`px-2 py-1 rounded-md text-xs font-bold border ${getStatusBadge(payment.status)}`}>
                    {payment.status?.toUpperCase()}
                  </span>
                </td>
                <td className="px-6 py-4 text-right">
                  <div className="flex justify-end space-x-2">
                    {payment.status === 'held' && (
                      <button
                        onClick={() => updatePaymentStatus(payment.id, 'released')}
                        className="flex items-center space-x-1 px-3 py-1.5 bg-green-600 text-white rounded-lg text-xs font-medium hover:bg-green-700 transition"
                      >
                        <Unlock size={14} />
                        <span>Release</span>
                      </button>
                    )}
                    {payment.status !== 'failed' && payment.status !== 'released' && (
                      <button
                        onClick={() => updatePaymentStatus(payment.id, 'failed')}
                        className="flex items-center space-x-1 px-3 py-1.5 bg-red-50 text-red-600 border border-red-100 rounded-lg text-xs font-medium hover:bg-red-100 transition"
                      >
                        <AlertCircle size={14} />
                        <span>Flag Failed</span>
                      </button>
                    )}
                    {payment.status === 'released' && (
                      <span className="text-green-600 flex items-center space-x-1 text-xs font-medium">
                        <CheckCircle2 size={16} />
                        <span>Settled</span>
                      </span>
                    )}
                  </div>
                </td>
              </tr>
            ))}
          </tbody>
        </table>

        {filteredPayments.length === 0 && (
          <div className="p-16 text-center text-gray-400">
            <CreditCard className="mx-auto mb-4 opacity-10" size={64} />
            <p>No transactions found for the selected currency.</p>
          </div>
        )}
      </div>
    </div>
  );
}
