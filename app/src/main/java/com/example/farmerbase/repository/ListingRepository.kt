package com.example.farmerbase.repository

import com.example.farmerbase.data.local.ListingDao
import com.example.farmerbase.data.local.toEntity
import com.example.farmerbase.models.ProduceListing
import com.example.farmerbase.util.Resource
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.toObjects
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.tasks.await

class ListingRepository(
    private val dao: ListingDao,
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    /**
     * Fetch available listings with offline-first strategy.
     * 1. Emit cached data from Room immediately as Resource.Success.
     * 2. Try fetching from Firestore.
     * 3. On success, update Room cache atomically to avoid flickering (empty state).
     */
    fun getAvailableListings(): Flow<Resource<List<ProduceListing>>> = flow {
        // First, emit whatever we have in cache wrapped in Success (or Loading if preferred)
        val initialCache = dao.getAvailableListings().first().map { it.toProduceListing() }
        emit(Resource.Loading(initialCache))
        
        try {
            // Fetch from network
            val snapshot = db.collection("listings")
                .whereEqualTo("status", "available")
                .get()
                .await()
            
            val networkListings = snapshot.toObjects<ProduceListing>()
            
            // Use transaction to refresh cache to prevent empty list emission
            dao.refreshListings(networkListings.map { it.toEntity() })
            
            // Collect the latest from Room
            emitAll(dao.getAvailableListings().map { entities ->
                Resource.Success(entities.map { it.toProduceListing() })
            })
            
        } catch (e: Exception) {
            // Network failure: Emit cached data with an error message
            emitAll(dao.getAvailableListings().map { entities ->
                Resource.Error("Network error. Showing cached data.", entities.map { it.toProduceListing() })
            })
        }
    }
}
