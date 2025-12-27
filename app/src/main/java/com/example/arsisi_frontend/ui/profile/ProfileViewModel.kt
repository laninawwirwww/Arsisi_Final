package com.example.arsisi_frontend.ui.profile
import android.app.Application
import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.arsisi_frontend.data.model.UiState
import com.example.arsisi_frontend.data.remote.ApiClient
import com.example.arsisi_frontend.utils.PreferencesManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.io.FileOutputStream
data class ProfileData(
    val mahasiswaId: Int? = null,
    val nim: String? = null,
    val nama: String? = null,
    val email: String? = null,
    val angkatan: String? = null,
    val fotoProfil: String? = null
)
class ProfileViewModel(application: Application) : AndroidViewModel(application) {
    private val apiService = ApiClient.apiService
    private val prefsManager = PreferencesManager(application)
    private val _profileState = MutableStateFlow<UiState<ProfileData>>(UiState.Loading)
    val profileState: StateFlow<UiState<ProfileData>> = _profileState.asStateFlow()
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()
    private val _isUploading = MutableStateFlow(false)
    val isUploading: StateFlow<Boolean> = _isUploading.asStateFlow()
    private val _uploadSuccess = MutableStateFlow<String?>(null)
    val uploadSuccess: StateFlow<String?> = _uploadSuccess.asStateFlow()
    private val _uploadError = MutableStateFlow<String?>(null)
    val uploadError: StateFlow<String?> = _uploadError.asStateFlow()
    fun loadProfile() {
        viewModelScope.launch {
            try {
                _isLoading.value = true
                _profileState.value = UiState.Loading
                val token = prefsManager.getToken()
                if (token == null) {
                    _profileState.value = UiState.Error("Token tidak ditemukan")
                    return@launch
                }
                val response = apiService.getMahasiswaProfile("Bearer $token")
                if (response.isSuccessful && response.body() != null) {
                    val profileResponse = response.body()!!
                    val angkatanStr = when (profileResponse.angkatan) {
                        is String -> profileResponse.angkatan
                        is Int -> profileResponse.angkatan.toString()
                        else -> profileResponse.angkatan?.toString()
                    }
                    val profileData = ProfileData(
                        mahasiswaId = profileResponse.mahasiswaId,
                        nim = profileResponse.nim,
                        nama = profileResponse.nama,
                        email = profileResponse.email,
                        angkatan = angkatanStr,
                        fotoProfil = profileResponse.fotoProfil
                    )
                    _profileState.value = UiState.Success(profileData)
                    Log.d("ProfileVM", "✅ Profile loaded: ${profileData.nama}")
                } else {
                    val errorMessage = response.message() ?: "Gagal memuat profil"
                    _profileState.value = UiState.Error(errorMessage)
                    Log.e("ProfileVM", "❌ Error: $errorMessage")
                }
            } catch (e: Exception) {
                _profileState.value = UiState.Error("Terjadi kesalahan: ${e.message}")
                Log.e("ProfileVM", "❌ Exception: ${e.message}", e)
            } finally {
                _isLoading.value = false
            }
        }
    }
    fun uploadProfilePhoto(context: Context, imageUri: Uri) {
        viewModelScope.launch {
            try {
                _isUploading.value = true
                _uploadError.value = null
                val token = prefsManager.getToken()
                if (token == null) {
                    _uploadError.value = "Token tidak ditemukan"
                    return@launch
                }
                val file = uriToFile(context, imageUri) ?: run {
                    _uploadError.value = "Gagal membaca file"
                    return@launch
                }
                val requestFile = file.asRequestBody("image/*".toMediaTypeOrNull())
                val filePart = MultipartBody.Part.createFormData("file", file.name, requestFile)
                val currentProfile = (profileState.value as? UiState.Success)?.data
                val nama = currentProfile?.nama?.toRequestBody("text/plain".toMediaTypeOrNull())
                val angkatan = currentProfile?.angkatan?.toRequestBody("text/plain".toMediaTypeOrNull())
                Log.d("ProfileVM", "📷 Uploading photo: ${file.name}")
                val response = apiService.updateMahasiswaProfile(
                    token = "Bearer $token",
                    nama = nama,
                    angkatan = angkatan,
                    file = filePart
                )
                if (response.isSuccessful) {
                    _uploadSuccess.value = "Foto profil berhasil diupdate!"
                    Log.d("ProfileVM", "✅ Photo uploaded successfully")
                    loadProfile()
                } else {
                    val error = response.errorBody()?.string() ?: response.message()
                    _uploadError.value = "Gagal upload: $error"
                    Log.e("ProfileVM", "❌ Upload failed: $error")
                }
                file.delete()
            } catch (e: Exception) {
                _uploadError.value = "Error: ${e.message}"
                Log.e("ProfileVM", "❌ Upload exception: ${e.message}", e)
            } finally {
                _isUploading.value = false
            }
        }
    }
    private fun uriToFile(context: Context, uri: Uri): File? {
        return try {
            val inputStream = context.contentResolver.openInputStream(uri) ?: return null
            val fileName = "profile_${System.currentTimeMillis()}.jpg"
            val tempFile = File(context.cacheDir, fileName)
            val outputStream = FileOutputStream(tempFile)
            inputStream.copyTo(outputStream)
            inputStream.close()
            outputStream.close()
            tempFile
        } catch (e: Exception) {
            Log.e("ProfileVM", "Error converting URI to file: ${e.message}")
            null
        }
    }
    fun logout(): Boolean {
        return try {
            prefsManager.clearData()
            Log.d("ProfileVM", "✅ Logged out successfully")
            true
        } catch (e: Exception) {
            Log.e("ProfileVM", "❌ Logout error: ${e.message}")
            false
        }
    }
    fun clearUploadSuccess() {
        _uploadSuccess.value = null
    }
    fun clearUploadError() {
        _uploadError.value = null
    }
}