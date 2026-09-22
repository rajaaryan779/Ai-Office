package com.officerdiary.data

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.tasks.await

class StorageRepository {

    private val storage = FirebaseStorage.getInstance()
    private val auth = FirebaseAuth.getInstance()

    private val _uploadProgress = MutableStateFlow<Int>(0)
    val uploadProgress: StateFlow<Int> = _uploadProgress

    private val _isUploading = MutableStateFlow(false)
    val isUploading: StateFlow<Boolean> = _isUploading

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error

    // ========== UPLOAD FORM AS IMAGE/PDF ==========

    suspend fun uploadFormScreenshot(
        userId: String,
        fileName: String,
        byteArray: ByteArray
    ): String? {
        return try {
            _isUploading.value = true
            _error.value = null

            val storageRef = storage.reference
                .child("users/$userId/forms/$fileName")

            storageRef.putBytes(byteArray).await()

            val downloadUrl = storageRef.downloadUrl.await().toString()
            _isUploading.value = false
            downloadUrl
        } catch (e: Exception) {
            _error.value = e.message
            _isUploading.value = false
            null
        }
    }

    // ========== DOWNLOAD FILE ==========

    suspend fun downloadFile(userId: String, fileName: String): ByteArray? {
        return try {
            val storageRef = storage.reference
                .child("users/$userId/forms/$fileName")

            storageRef.getBytes(Long.MAX_VALUE).await()
        } catch (e: Exception) {
            _error.value = e.message
            null
        }
    }

    // ========== DELETE FILE ==========

    suspend fun deleteFile(userId: String, fileName: String) {
        try {
            storage.reference
                .child("users/$userId/forms/$fileName")
                .delete()
                .await()
        } catch (e: Exception) {
            _error.value = e.message
        }
    }

    // ========== LIST FILES ==========

    suspend fun listUserFiles(userId: String): List<String> {
        return try {
            val storageRef = storage.reference
                .child("users/$userId/forms")

            val result = storageRef.listAll().await()
            result.items.map { it.name }
        } catch (e: Exception) {
            _error.value = e.message
            emptyList()
        }
    }

    // ========== CLEAR ERROR ==========

    fun clearError() {
        _error.value = null
    }
}
