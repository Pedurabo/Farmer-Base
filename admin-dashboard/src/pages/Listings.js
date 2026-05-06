import React, { useState, useEffect } from 'react';
import { db } from '../firebase';
import {
  collection,
  onSnapshot,
  doc,
  deleteDoc,
  updateDoc,
  query
} from 'firebase/firestore';
import { Package, Trash2, ShieldAlert, CheckCircle } from 'lucide-react';

export default function ListingManagement() {
  const [listings, setListings] = useState([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    const q = query(collection(db, 'listings'));
    const unsubscribe = onSnapshot(q, (snapshot) => {
      const list = snapshot.docs.map(doc => ({
        id: doc.id,
        ...doc.data()
      }));
      setListings(list);
      setLoading(false);
    });

    return () => unsubscribe();
  }, []);

  const deleteListing = async (listingId) => {
    if (!window.confirm("Permanently delete this listing?")) return;
    try {
      await deleteDoc(doc(db, 'listings', listingId));
    } catch (error) {
      alert("Error deleting: " + error.message);
    }
  };

  const flagListing = async (listingId, isFlagged) => {
    try {
      await updateDoc(doc(db, 'listings', listingId), {
        status: isFlagged ? 'available' : 'flagged'
      });
    } catch (error) {
      alert("Error updating status: " + error.message);
    }
  };

  if (loading) return <div className="p-8 text-center">Loading Listings...</div>;

  return (
    <div className="space-y-6">
      <div className="flex justify-between items-center">
        <h2 className="text-2xl font-bold text-gray-800">Produce Listings</h2>
        <span className="bg-green-100 text-green-700 px-3 py-1 rounded-full text-sm font-medium">
          {listings.length} Active Listings
        </span>
      </div>

      <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-6">
        {listings.map((listing) => (
          <div key={listing.id} className={`bg-white rounded-xl shadow-sm border ${listing.status === 'flagged' ? 'border-red-200 bg-red-50' : 'border-gray-100'} overflow-hidden transition`}>
            <div className="p-5">
              <div className="flex justify-between items-start mb-4">
                <div>
                  <h3 className="text-lg font-bold text-gray-900">{listing.product}</h3>
                  <p className="text-sm text-gray-500">{listing.location}</p>
                </div>
                <span className={`px-2 py-1 rounded text-xs font-bold ${
                  listing.status === 'flagged' ? 'bg-red-200 text-red-800' : 'bg-green-100 text-green-800'
                }`}>
                  {listing.status?.toUpperCase()}
                </span>
              </div>

              <div className="space-y-2 mb-6">
                <div className="flex justify-between text-sm">
                  <span className="text-gray-500">Price:</span>
                  <span className="font-semibold">{listing.pricePerUnit} {listing.currency}/kg</span>
                </div>
                <div className="flex justify-between text-sm">
                  <span className="text-gray-500">Stock:</span>
                  <span className="font-semibold">{listing.quantity} kg</span>
                </div>
              </div>

              <div className="flex space-x-2">
                <button
                  onClick={() => flagListing(listing.id, listing.status === 'flagged')}
                  className={`flex-1 flex items-center justify-center space-x-2 py-2 rounded-lg text-sm font-medium transition ${
                    listing.status === 'flagged'
                      ? 'bg-white text-green-600 border border-green-200 hover:bg-green-50'
                      : 'bg-white text-orange-600 border border-orange-200 hover:bg-orange-50'
                  }`}
                >
                  {listing.status === 'flagged' ? <CheckCircle size={16} /> : <ShieldAlert size={16} />}
                  <span>{listing.status === 'flagged' ? 'Restore' : 'Flag'}</span>
                </button>
                <button
                  onClick={() => deleteListing(listing.id)}
                  className="px-3 py-2 bg-red-50 text-red-600 rounded-lg hover:bg-red-100 transition"
                  title="Delete Listing"
                >
                  <Trash2 size={18} />
                </button>
              </div>
            </div>
          </div>
        ))}
      </div>

      {listings.length === 0 && (
        <div className="p-20 text-center text-gray-400">
          <Package className="mx-auto mb-3 opacity-20" size={64} />
          <p>No listings found in the market.</p>
        </div>
      )}
    </div>
  );
}
