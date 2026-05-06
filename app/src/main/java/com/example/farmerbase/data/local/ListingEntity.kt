package com.example.farmerbase.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.farmerbase.models.ProduceListing

@Entity(tableName = "listings")
data class ListingEntity(
    @PrimaryKey val id: String,
    val farmerId: String,
    val product: String,
    val quantity: Double,
    val pricePerUnit: Double,
    val currency: String,
    val location: String,
    val imageUrl: String?,
    val status: String
) {
    fun toProduceListing() = ProduceListing(
        id = id,
        farmerId = farmerId,
        product = product,
        quantity = quantity,
        pricePerUnit = pricePerUnit,
        currency = currency,
        location = location,
        imageUrl = imageUrl,
        status = status
    )
}

fun ProduceListing.toEntity() = ListingEntity(
    id = id,
    farmerId = farmerId,
    product = product,
    quantity = quantity,
    pricePerUnit = pricePerUnit,
    currency = currency,
    location = location,
    imageUrl = imageUrl,
    status = status
)
