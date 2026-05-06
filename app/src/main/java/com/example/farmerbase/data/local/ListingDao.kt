package com.example.farmerbase.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface ListingDao {
    @Query("SELECT * FROM listings WHERE status = 'available'")
    fun getAvailableListings(): Flow<List<ListingEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertListings(listings: List<ListingEntity>)

    @Query("DELETE FROM listings")
    suspend fun deleteAllListings()

    @Transaction
    suspend fun refreshListings(listings: List<ListingEntity>) {
        deleteAllListings()
        insertListings(listings)
    }
}
