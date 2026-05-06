package com.example.farmerbase.services

import retrofit2.Call
import retrofit2.http.Body
import retrofit2.http.POST

/**
 * Data model for the payment request sent to the Node.js backend.
 */
data class PaymentRequest(
    val orderId: String,
    val amount: Double,
    val phone: String,
    val network: String // "MTN" or "AIRTEL"
)

/**
 * Data model for the backend's response.
 */
data class PaymentResponse(
    val success: Boolean,
    val message: String,
    val data: Map<String, Any>? = null,
    val error: String? = null
)

/**
 * Retrofit interface for the Unified Payment Backend.
 */
interface PaymentApiService {
    @POST("payments/initiate")
    fun initiatePayment(@Body request: PaymentRequest): Call<PaymentResponse>
}
