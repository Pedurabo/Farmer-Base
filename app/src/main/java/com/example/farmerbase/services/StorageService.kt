package com.example.farmerbase.services

import android.net.Uri
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.tasks.await

/**
 * Service to handle image uploads to Firebase Storage.
 */
class StorageService {
    private val storage = FirebaseStorage.getInstance()
    private val storageRef = storage.reference

    /**
     * Uploads an image to the 'produce_images' folder.
     * @param uri The local URI of the image to upload.
     * @return The public download URL of the uploaded image.
     */
    suspend fun uploadProduceImage(uri: Uri, filename: String): Result<String> {
        return try {
            val imageRef = storageRef.child("produce_images/$filename")
            imageRef.putFile(uri).await()
            val downloadUrl = imageRef.downloadUrl.await().toString()
            Result.success(downloadUrl)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
