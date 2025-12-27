package com.example.arsisi_frontend.ui.prestasi
import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.arsisi_frontend.data.model.*
import com.example.arsisi_frontend.data.remote.ApiService
import com.example.arsisi_frontend.utils.PreferencesManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import java.io.File
import android.util.Log
import okhttp3.RequestBody.Companion.toRequestBody
import com.example.arsisi_frontend.data.local.AppDatabase
import com.example.arsisi_frontend.utils.NotificationHelper
import com.example.arsisi_frontend.utils.PdfExporter
enum class SortOption(val displayName: String) {
    NEWEST("Terbaru"),
    OLDEST("Terlama"),
    NAME_ASC("Nama A-Z"),
    NAME_DESC("Nama Z-A")
}
class PrestasiViewModel(
    application: Application
) : AndroidViewModel(application) {
    companion object {
        private const val TAG = "PrestasiVM"
    }
    private val prefsManager = PreferencesManager(application.applicationContext)
    private val context: Context = application.applicationContext
    private val apiService: ApiService = com.example.arsisi_frontend.data.remote.ApiClient.apiService
    private val _prestasiListState = MutableStateFlow<UiState<List<Prestasi>>>(UiState.Idle)
    val prestasiListState: StateFlow<UiState<List<Prestasi>>> = _prestasiListState.asStateFlow()
    private val _prestasiDetailState = MutableStateFlow<UiState<Prestasi>>(UiState.Idle)
    val prestasiDetailState: StateFlow<UiState<Prestasi>> = _prestasiDetailState.asStateFlow()
    private val _operationState = MutableStateFlow<UiState<String>>(UiState.Idle)
    val operationState: StateFlow<UiState<String>> = _operationState.asStateFlow()
    private val _statistikState = MutableStateFlow<UiState<ArsipStatistik>>(UiState.Idle)
    val statistikState: StateFlow<UiState<ArsipStatistik>> = _statistikState.asStateFlow()
    private val _selectedJenis = MutableStateFlow("SEMUA")
    val selectedJenis: StateFlow<String> = _selectedJenis.asStateFlow()
    private val _selectedKategori = MutableStateFlow(KategoriArsip.SEMUA)
    val selectedKategori: StateFlow<KategoriArsip> = _selectedKategori.asStateFlow()
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()
    private val _currentSortOption = MutableStateFlow(SortOption.NEWEST)
    val currentSortOption: StateFlow<SortOption> = _currentSortOption.asStateFlow()
    private val _showFavoritesOnly = MutableStateFlow(false)
    val showFavoritesOnly: StateFlow<Boolean> = _showFavoritesOnly.asStateFlow()
    private val favoriteIds = mutableSetOf<Int>()
    private var originalPrestasiList: List<Prestasi> = emptyList()
    private var originalArsipList: List<com.example.arsisi_frontend.data.model.Arsip> = emptyList()
    private var isLoadingPrestasi = false
    fun loadPrestasiList() {
        if (isLoadingPrestasi) {
            Log.d("PrestasiVM", "⏳ Already loading, skip...")
            return
        }
        isLoadingPrestasi = true
        viewModelScope.launch {
            _prestasiListState.value = UiState.Loading
            Log.d("PrestasiVM", "🚀 Loading prestasi...")
            val token = try {
                val t = prefsManager.getToken()
                Log.d("PrestasiVM", "🔍 Token retrieved: ${t?.take(30) ?: "NULL"}...")
                t
            } catch (e: Exception) {
                Log.e("PrestasiVM", "❌ Error getting token: ${e.message}", e)
                null
            }
            if (token.isNullOrEmpty()) {
                Log.e("PrestasiVM", "❌ No token found - user needs to login")
                _prestasiListState.value = UiState.Error("User belum login. Silakan login ulang.")
                isLoadingPrestasi = false
                return@launch
            }
            Log.d("PrestasiVM", "🔑 Token found: ${token.take(30)}...")
            try {
                val authHeader = "Bearer $token"
                Log.d("PrestasiVM", "📡 Calling API with header: ${authHeader.take(30)}...")
                val response = withTimeoutOrNull(15000) {
                    apiService.getArsip(authHeader)
                }
                if (response == null) {
                    Log.e("PrestasiVM", "⏰ TIMEOUT")
                    _prestasiListState.value = UiState.Error("Server timeout")
                    isLoadingPrestasi = false
                    return@launch
                }
                Log.d("PrestasiVM", "📥 Response: ${response.code()}, message: ${response.message()}")
                if (response.isSuccessful) {
                    val body = response.body()
                    val arsipList = body?.data ?: emptyList()
                    originalArsipList = arsipList
                    val prestasiList = arsipList.map { arsip ->
                        val tahun = try {
                            arsip.tanggal?.take(4)?.toIntOrNull() ?: 2024
                        } catch (e: Exception) {
                            2024
                        }
                        Prestasi(
                            id = arsip.arsipId,
                            userId = arsip.mahasiswaId,
                            nama = arsip.judul ?: "Tanpa Judul",
                            jenis = arsip.kategori,
                            tingkat = "Lokal",
                            tahun = tahun,
                            penyelenggara = "Penyelenggara",
                            deskripsi = arsip.deskripsi ?: "",
                            filePath = arsip.filePath,
                            tanggal = arsip.tanggal,
                            fileSize = if (!arsip.filePath.isNullOrEmpty()) "2.4 MB" else null
                        )
                    }
                    val sortedPrestasiList = prestasiList.sortedWith(compareByDescending<Prestasi> { prestasi ->
                        try {
                            prestasi.tanggal?.let { dateStr ->
                                val parts = dateStr.split("-")
                                if (parts.size == 3) {
                                    val year = parts[0].toIntOrNull() ?: 0
                                    val month = parts[1].toIntOrNull() ?: 0
                                    val day = parts[2].toIntOrNull() ?: 0
                                    year * 10000 + month * 100 + day
                                } else {
                                    0L
                                }
                            } ?: 0L
                        } catch (e: Exception) {
                            0L
                        }
                    }.thenByDescending { it.id ?: 0 })
                    originalPrestasiList = sortedPrestasiList
                    updateStatistik(arsipList)
                    savePrestasiToRoomDatabase(sortedPrestasiList)
                    filterPrestasiList()
                    Log.d("PrestasiVM", "✅ Loaded ${prestasiList.size} arsip, filtered: ${(_prestasiListState.value as? UiState.Success)?.data?.size ?: 0}")
                    if (prestasiList.isNotEmpty()) {
                        NotificationHelper.showInfoNotification(
                            context = context,
                            notificationId = 1001,
                            title = "Data Berhasil Dimuat",
                            message = "${prestasiList.size} arsip berhasil dimuat"
                        )
                    }
                } else {
                    Log.e("PrestasiVM", "❌ HTTP ${response.code()}, message: ${response.message()}")
                    if (response.code() == 401) {
                        viewModelScope.launch {
                            prefsManager.clearAll()
                        }
                        _prestasiListState.value = UiState.Error("Sesi telah berakhir, silakan login ulang")
                    } else {
                        val errorMessage = when (response.code()) {
                            403 -> "Akses ditolak"
                            404 -> "Data tidak ditemukan"
                            500 -> "Server error"
                            else -> "Error: ${response.code()}"
                        }
                        _prestasiListState.value = UiState.Error(errorMessage)
                    }
                }
            } catch (e: Exception) {
                Log.e("PrestasiVM", "💥 Error: ${e.message}", e)
                _prestasiListState.value = UiState.Error("Network error: ${e.message}")
            } finally {
                isLoadingPrestasi = false
            }
        }
    }
    private fun updateStatistik(arsipList: List<com.example.arsisi_frontend.data.model.Arsip>) {
        val totalArsip = arsipList.size
        val totalPrestasi = arsipList.count { it.kategori.uppercase().contains("PRESTASI") }
        val totalSertifikat = arsipList.count { it.kategori.uppercase().contains("SERTIFIKAT") }
        val totalOrganisasi = arsipList.count { it.kategori.uppercase().contains("ORGANISASI") }
        val stats = ArsipStatistik(
            totalArsip = totalArsip,
            totalPrestasi = totalPrestasi,
            totalSertifikat = totalSertifikat,
            totalOrganisasi = totalOrganisasi
        )
        _statistikState.value = UiState.Success(stats)
        Log.d("PrestasiVM", "📊 Stats: Total=$totalArsip, Prestasi=$totalPrestasi, Sertifikat=$totalSertifikat, Organisasi=$totalOrganisasi")
    }
    fun loadStatistik() {
    }
    fun loadPrestasiDetail(prestasiId: Int) {
        viewModelScope.launch {
            _prestasiDetailState.value = UiState.Loading
            Log.d("PrestasiVM", "🔍 Loading detail prestasi ID: $prestasiId")
            if (prestasiId <= 0) {
                Log.e("PrestasiVM", "❌ Invalid ID: $prestasiId")
                _prestasiDetailState.value = UiState.Error("ID arsip tidak valid")
                return@launch
            }
            Log.d("PrestasiVM", "📦 Cache size: ${originalPrestasiList.size}")
            val cachedPrestasi = originalPrestasiList.find { it.id == prestasiId }
            if (cachedPrestasi != null) {
                Log.d("PrestasiVM", "✅ Found in cache: ${cachedPrestasi.nama}")
                _prestasiDetailState.value = UiState.Success(cachedPrestasi)
                return@launch
            }
            if (originalPrestasiList.isEmpty()) {
                Log.d("PrestasiVM", "📦 Cache empty, loading list first...")
                loadPrestasiList()
                kotlinx.coroutines.delay(500)
                val cachedAfterLoad = originalPrestasiList.find { it.id == prestasiId }
                if (cachedAfterLoad != null) {
                    Log.d("PrestasiVM", "✅ Found after loading list: ${cachedAfterLoad.nama}")
                    _prestasiDetailState.value = UiState.Success(cachedAfterLoad)
                    return@launch
                }
            }
            Log.d("PrestasiVM", "📡 Not in cache, fetching from API...")
            try {
                val token = try {
                    prefsManager.getToken()
                } catch (e: Exception) {
                    Log.e("PrestasiVM", "❌ Error getting token: ${e.message}", e)
                    null
                }
                if (token.isNullOrEmpty()) {
                    Log.e("PrestasiVM", "❌ No token")
                    _prestasiDetailState.value = UiState.Error("User belum login. Silakan login ulang.")
                    return@launch
                }
                val authHeader = "Bearer $token"
                Log.d("PrestasiVM", "📡 Calling getArsipById with ID: $prestasiId")
                val response = withTimeoutOrNull(15000) {
                    apiService.getArsipById(authHeader, prestasiId)
                }
                if (response == null) {
                    Log.e("PrestasiVM", "⏰ TIMEOUT")
                    _prestasiDetailState.value = UiState.Error("Server timeout")
                    return@launch
                }
                Log.d("PrestasiVM", "📥 Response: ${response.code()}, message: ${response.message()}")
                Log.d("PrestasiVM", "📥 Response body: ${response.body()}")
                if (response.isSuccessful) {
                    val arsip = response.body()?.data
                    Log.d("PrestasiVM", "📦 Arsip from API: ${arsip?.arsipId}, ${arsip?.judul}")
                    if (arsip != null) {
                        val tahun = try {
                            arsip.tanggal?.take(4)?.toIntOrNull() ?: 2024
                        } catch (e: Exception) {
                            2024
                        }
                        val prestasi = Prestasi(
                            id = arsip.arsipId,
                            userId = arsip.mahasiswaId,
                            nama = arsip.judul ?: "Tanpa Judul",
                            jenis = arsip.kategori,
                            tingkat = "Lokal",
                            tahun = tahun,
                            penyelenggara = "Penyelenggara",
                            deskripsi = arsip.deskripsi ?: "",
                            filePath = arsip.filePath,
                            tanggal = arsip.tanggal,
                            fileSize = if (!arsip.filePath.isNullOrEmpty()) "2.4 MB" else null
                        )
                        Log.d("PrestasiVM", "✅ Loaded from API: ${prestasi.nama} (ID: ${prestasi.id})")
                        _prestasiDetailState.value = UiState.Success(prestasi)
                    } else {
                        Log.e("PrestasiVM", "❌ Arsip is null in response body")
                        _prestasiDetailState.value = UiState.Error("Arsip tidak ditemukan")
                    }
                } else {
                    Log.e("PrestasiVM", "❌ API Error: ${response.code()}, ${response.message()}")
                    val errorBody = response.errorBody()?.string()
                    Log.e("PrestasiVM", "❌ Error body: $errorBody")
                    if (response.code() == 401) {
                        viewModelScope.launch {
                            prefsManager.clearAll()
                        }
                        _prestasiDetailState.value = UiState.Error("Sesi telah berakhir, silakan login ulang")
                    } else if (response.code() == 404) {
                        _prestasiDetailState.value = UiState.Error("Arsip tidak ditemukan")
                    } else {
                        _prestasiDetailState.value = UiState.Error("Error: ${response.code()} - ${response.message()}")
                    }
                }
            } catch (e: Exception) {
                Log.e("PrestasiVM", "💥 Error loading detail: ${e.message}", e)
                e.printStackTrace()
                _prestasiDetailState.value = UiState.Error("Network error: ${e.message}")
            }
        }
    }
    private suspend fun uploadFile(fileUri: Uri?): String? {
        val token = try { prefsManager.getToken() } catch (e: Exception) {
            Log.e("PrestasiVM", "❌ No token for upload")
            return null
        }
        if (token == null || fileUri == null) {
            Log.e("PrestasiVM", "❌ Token or fileUri is null")
            return null
        }
        return try {
            Log.d("PrestasiVM", "📤 Starting file upload, URI: $fileUri")
            val mimeType = context.contentResolver.getType(fileUri)
            Log.d("PrestasiVM", "🔍 Detected MIME type: $mimeType")
            val extension = when {
                mimeType?.contains("pdf") == true -> ".pdf"
                mimeType?.contains("image") == true -> {
                    val uriPath = fileUri.path ?: ""
                    when {
                        uriPath.endsWith(".jpg", ignoreCase = true) ||
                        uriPath.endsWith(".jpeg", ignoreCase = true) -> ".jpg"
                        uriPath.endsWith(".png", ignoreCase = true) -> ".png"
                        else -> ".jpg"
                    }
                }
                else -> {
                    val uriPath = fileUri.path ?: ""
                    when {
                        uriPath.endsWith(".pdf", ignoreCase = true) -> ".pdf"
                        uriPath.endsWith(".png", ignoreCase = true) -> ".png"
                        uriPath.endsWith(".jpg", ignoreCase = true) ||
                        uriPath.endsWith(".jpeg", ignoreCase = true) -> ".jpg"
                        else -> ".jpg"
                    }
                }
            }
            val fileName = "prestasi_${System.currentTimeMillis()}$extension"
            val file = File(context.cacheDir, fileName)
            Log.d("PrestasiVM", "📁 Temp file: ${file.absolutePath}")
            context.contentResolver.openInputStream(fileUri)?.use { input ->
                file.outputStream().use { output ->
                    input.copyTo(output)
                }
            } ?: run {
                Log.e("PrestasiVM", "❌ Cannot open input stream from URI")
                return null
            }
            Log.d("PrestasiVM", "✅ File copied to cache, size: ${file.length()} bytes")
            val uploadMimeType = mimeType ?: when (extension) {
                ".pdf" -> "application/pdf"
                ".png" -> "image/png"
                ".jpg" -> "image/jpeg"
                else -> "application/octet-stream"
            }
            Log.d("PrestasiVM", "📦 Upload MIME type: $uploadMimeType")
            val requestFile = file.asRequestBody(uploadMimeType.toMediaTypeOrNull())
            val filePart = MultipartBody.Part.createFormData("file", file.name, requestFile)
            val typePart = "prestasi".toRequestBody("text/plain".toMediaTypeOrNull())
            Log.d("PrestasiVM", "🚀 Uploading to API...")
            val response = apiService.uploadFile("Bearer $token", filePart, typePart)
            Log.d("PrestasiVM", "📥 Upload response: code=${response.code()}, message=${response.message()}")
            if (response.isSuccessful) {
                val filePath = response.body()?.filePath
                Log.d("PrestasiVM", "✅ Upload successful, path: $filePath")
                try {
                    file.delete()
                    Log.d("PrestasiVM", "🗑️ Temp file deleted")
                } catch (e: Exception) {
                    Log.w("PrestasiVM", "⚠️ Could not delete temp file: ${e.message}")
                }
                filePath
            } else {
                val errorBody = response.errorBody()?.string()
                Log.e("PrestasiVM", "❌ Upload failed: ${response.code()} - ${response.message()}")
                Log.e("PrestasiVM", "❌ Error body: $errorBody")
                null
            }
        } catch (e: Exception) {
            Log.e("PrestasiVM", "💥 Upload exception: ${e.message}", e)
            e.printStackTrace()
            null
        }
    }
    fun createPrestasi(
        nama: String, jenis: String, tingkat: String, tahun: Int,
        penyelenggara: String?, deskripsi: String, tanggal: String, fileUri: Uri? = null
    ) {
        viewModelScope.launch {
            _operationState.value = UiState.Loading
            try {
                val token = prefsManager.getToken() ?: run {
                    _operationState.value = UiState.Error("Token tidak ada")
                    return@launch
                }
                val kategoriUpper = jenis.uppercase()
                Log.d("PrestasiVM", "📤 Create arsip: kategori=$kategoriUpper, judul=$nama, tanggal=$tanggal, hasFile=${fileUri != null}")
                val response = if (fileUri != null) {
                    Log.d("PrestasiVM", "📦 Using multipart request with file")
                    val mimeType = context.contentResolver.getType(fileUri)
                    val extension = when {
                        mimeType?.contains("pdf") == true -> ".pdf"
                        mimeType?.contains("image") == true -> {
                            val uriPath = fileUri.path ?: ""
                            when {
                                uriPath.endsWith(".png", ignoreCase = true) -> ".png"
                                else -> ".jpg"
                            }
                        }
                        else -> ".jpg"
                    }
                    val fileName = "arsip_${System.currentTimeMillis()}$extension"
                    val file = File(context.cacheDir, fileName)
                    context.contentResolver.openInputStream(fileUri)?.use { input ->
                        file.outputStream().use { output ->
                            input.copyTo(output)
                        }
                    }
                    val uploadMimeType = mimeType ?: when (extension) {
                        ".pdf" -> "application/pdf"
                        ".png" -> "image/png"
                        else -> "image/jpeg"
                    }
                    val requestFile = file.asRequestBody(uploadMimeType.toMediaTypeOrNull())
                    val filePart = MultipartBody.Part.createFormData("file", file.name, requestFile)
                    val kategoriPart = kategoriUpper.toRequestBody("text/plain".toMediaTypeOrNull())
                    val judulPart = nama.toRequestBody("text/plain".toMediaTypeOrNull())
                    val deskripsiPart = deskripsi.toRequestBody("text/plain".toMediaTypeOrNull())
                    val tanggalPart = tanggal.toRequestBody("text/plain".toMediaTypeOrNull())
                    Log.d("PrestasiVM", "🚀 Sending multipart request...")
                    val resp = apiService.createArsipWithFile(
                        "Bearer $token",
                        kategoriPart,
                        judulPart,
                        deskripsiPart,
                        tanggalPart,
                        filePart
                    )
                    try { file.delete() } catch (e: Exception) { }
                    resp
                } else {
                    Log.d("PrestasiVM", "📄 Using JSON request without file")
                    val request = ArsipRequest(
                        kategori = kategoriUpper,
                        judul = nama,
                        deskripsi = deskripsi,
                        tanggal = tanggal,
                        filePath = null
                    )
                    apiService.createArsip("Bearer $token", request)
                }
                Log.d("PrestasiVM", "📥 Create response: ${response.code()}, message: ${response.message()}")
                if (response.isSuccessful) {
                    val successMsg = if (fileUri != null) {
                        "✅ Prestasi dan file berhasil ditambahkan!"
                    } else {
                        "✅ Prestasi ditambahkan!"
                    }
                    _operationState.value = UiState.Success(successMsg)
                    NotificationHelper.showSuccessNotification(
                        context = context,
                        notificationId = 1002,
                        title = "Prestasi Ditambahkan",
                        message = "Prestasi \"$nama\" berhasil ditambahkan"
                    )
                    isLoadingPrestasi = false
                    loadPrestasiList()
                } else {
                    Log.e("PrestasiVM", "❌ Create failed: ${response.code()}, message: ${response.message()}")
                    val errorBody = response.errorBody()?.string()
                    Log.e("PrestasiVM", "❌ Error body: $errorBody")
                    if (response.code() == 401) {
                        viewModelScope.launch {
                            prefsManager.clearAll()
                        }
                        _operationState.value = UiState.Error("Sesi telah berakhir, silakan login ulang")
                    } else {
                        val errorMsg = when (response.code()) {
                            400 -> "Data tidak valid"
                            500 -> "Server error - coba lagi nanti"
                            else -> "Gagal: ${response.code()}"
                        }
                        _operationState.value = UiState.Error(errorMsg)
                    }
                }
            } catch (e: Exception) {
                Log.e("PrestasiVM", "💥 Create error:", e)
                e.printStackTrace()
                _operationState.value = UiState.Error("Error: ${e.message}")
            }
        }
    }
    fun updatePrestasi(
        prestasiId: Int, nama: String, jenis: String, tingkat: String,
        tahun: Int, penyelenggara: String?, deskripsi: String, tanggal: String, fileUri: Uri? = null
    ) {
        viewModelScope.launch {
            _operationState.value = UiState.Loading
            try {
                val token = prefsManager.getToken() ?: run {
                    _operationState.value = UiState.Error("Token tidak ada")
                    return@launch
                }
                val kategoriUpper = jenis.uppercase()
                Log.d("PrestasiVM", "📤 Update arsip: id=$prestasiId, kategori=$kategoriUpper, judul=$nama, hasFile=${fileUri != null}")
                val response = if (fileUri != null) {
                    Log.d("PrestasiVM", "📦 Using multipart request with file")
                    val mimeType = context.contentResolver.getType(fileUri)
                    val extension = when {
                        mimeType?.contains("pdf") == true -> ".pdf"
                        mimeType?.contains("image") == true -> {
                            val uriPath = fileUri.path ?: ""
                            when {
                                uriPath.endsWith(".png", ignoreCase = true) -> ".png"
                                else -> ".jpg"
                            }
                        }
                        else -> ".jpg"
                    }
                    val fileName = "arsip_${System.currentTimeMillis()}$extension"
                    val file = File(context.cacheDir, fileName)
                    context.contentResolver.openInputStream(fileUri)?.use { input ->
                        file.outputStream().use { output ->
                            input.copyTo(output)
                        }
                    }
                    val uploadMimeType = mimeType ?: when (extension) {
                        ".pdf" -> "application/pdf"
                        ".png" -> "image/png"
                        else -> "image/jpeg"
                    }
                    val requestFile = file.asRequestBody(uploadMimeType.toMediaTypeOrNull())
                    val filePart = MultipartBody.Part.createFormData("file", file.name, requestFile)
                    val kategoriPart = kategoriUpper.toRequestBody("text/plain".toMediaTypeOrNull())
                    val judulPart = nama.toRequestBody("text/plain".toMediaTypeOrNull())
                    val deskripsiPart = deskripsi.toRequestBody("text/plain".toMediaTypeOrNull())
                    val tanggalPart = tanggal.toRequestBody("text/plain".toMediaTypeOrNull())
                    Log.d("PrestasiVM", "🚀 Sending multipart update request...")
                    val resp = apiService.updateArsipWithFile(
                        "Bearer $token",
                        prestasiId,
                        kategoriPart,
                        judulPart,
                        deskripsiPart,
                        tanggalPart,
                        filePart
                    )
                    try { file.delete() } catch (e: Exception) { }
                    resp
                } else {
                    Log.d("PrestasiVM", "📄 Using JSON request without new file")
                    val request = ArsipRequest(
                        kategori = kategoriUpper,
                        judul = nama,
                        deskripsi = deskripsi,
                        tanggal = tanggal,
                        filePath = null
                    )
                    apiService.updateArsip("Bearer $token", prestasiId, request)
                }
                Log.d("PrestasiVM", "📥 Update response: ${response.code()}, message: ${response.message()}")
                if (response.isSuccessful) {
                    val successMsg = if (fileUri != null) {
                        "✅ Prestasi dan file berhasil diupdate!"
                    } else {
                        "✅ Prestasi diupdate!"
                    }
                    _operationState.value = UiState.Success(successMsg)
                    NotificationHelper.showSuccessNotification(
                        context = context,
                        notificationId = 1003,
                        title = "Prestasi Diupdate",
                        message = "Prestasi \"$nama\" berhasil diupdate"
                    )
                    isLoadingPrestasi = false
                    loadPrestasiList()
                } else {
                    val errorBody = response.errorBody()?.string()
                    Log.e("PrestasiVM", "❌ Update failed: ${response.code()}, ${response.message()}")
                    Log.e("PrestasiVM", "❌ Error body: $errorBody")
                    if (response.code() == 401) {
                        viewModelScope.launch {
                            prefsManager.clearAll()
                        }
                        _operationState.value = UiState.Error("Sesi telah berakhir, silakan login ulang")
                    } else {
                        _operationState.value = UiState.Error("Gagal: ${response.code()}")
                    }
                }
            } catch (e: Exception) {
                Log.e("PrestasiVM", "💥 Update error:", e)
                e.printStackTrace()
                _operationState.value = UiState.Error("Error: ${e.message}")
            }
        }
    }
    fun deletePrestasi(prestasiId: Int) {
        viewModelScope.launch {
            _operationState.value = UiState.Loading
            val token = try { prefsManager.getToken() } catch (e: Exception) { null }
            if (token == null) {
                _operationState.value = UiState.Error("Token tidak ada")
                return@launch
            }
            try {
                val response = apiService.deleteArsip("Bearer $token", prestasiId)
                if (response.isSuccessful) {
                    _operationState.value = UiState.Success("✅ Dihapus!")
                    NotificationHelper.showInfoNotification(
                        context = context,
                        notificationId = 1004,
                        title = "Prestasi Dihapus",
                        message = "Prestasi berhasil dihapus"
                    )
                    isLoadingPrestasi = false
                    loadPrestasiList()
                } else {
                    if (response.code() == 401) {
                        viewModelScope.launch {
                            prefsManager.clearAll()
                        }
                        _operationState.value = UiState.Error("Sesi telah berakhir, silakan login ulang")
                    } else {
                        _operationState.value = UiState.Error("Gagal: ${response.code()}")
                    }
                }
            } catch (e: Exception) {
                _operationState.value = UiState.Error("Error: ${e.message}")
            }
        }
    }
    fun setKategori(kategori: KategoriArsip) {
        _selectedKategori.value = kategori
        filterPrestasiList()
    }
    fun setJenisFilter(jenis: String) {
        _selectedJenis.value = jenis
        filterPrestasiList()
    }
    fun setSearchQuery(query: String) {
        _searchQuery.value = query
        filterPrestasiList()
    }
    fun clearSearch() {
        setSearchQuery("")
    }
    private fun filterPrestasiList() {
        var filtered = originalPrestasiList.filter { prestasi ->
            val matchKategori = when (_selectedKategori.value) {
                KategoriArsip.SEMUA -> true
                KategoriArsip.PRESTASI -> prestasi.jenis.uppercase().contains("PRESTASI")
                KategoriArsip.SERTIFIKAT -> prestasi.jenis.uppercase().contains("SERTIFIKAT")
                KategoriArsip.ORGANISASI -> prestasi.jenis.uppercase().contains("ORGANISASI")
            }
            val matchQuery = _searchQuery.value.isEmpty() ||
                    (prestasi.nama?.contains(_searchQuery.value, ignoreCase = true) ?: false)
            val matchFavorites = !_showFavoritesOnly.value || favoriteIds.contains(prestasi.id)
            matchKategori && matchQuery && matchFavorites
        }
        filtered = when (_currentSortOption.value) {
            SortOption.NEWEST -> filtered.sortedWith(compareByDescending<Prestasi> { prestasi ->
                try {
                    prestasi.tanggal?.let { dateStr ->
                        val parts = dateStr.split("-")
                        if (parts.size == 3) {
                            val year = parts[0].toIntOrNull() ?: 0
                            val month = parts[1].toIntOrNull() ?: 0
                            val day = parts[2].toIntOrNull() ?: 0
                            year * 10000 + month * 100 + day
                        } else 0L
                    } ?: 0L
                } catch (e: Exception) { 0L }
            }.thenByDescending { it.id ?: 0 })
            SortOption.OLDEST -> filtered.sortedWith(compareBy<Prestasi> { prestasi ->
                try {
                    prestasi.tanggal?.let { dateStr ->
                        val parts = dateStr.split("-")
                        if (parts.size == 3) {
                            val year = parts[0].toIntOrNull() ?: 0
                            val month = parts[1].toIntOrNull() ?: 0
                            val day = parts[2].toIntOrNull() ?: 0
                            year * 10000 + month * 100 + day
                        } else 0L
                    } ?: 0L
                } catch (e: Exception) { 0L }
            }.thenBy { it.id ?: 0 })
            SortOption.NAME_ASC -> filtered.sortedBy { it.nama.lowercase() }
            SortOption.NAME_DESC -> filtered.sortedByDescending { it.nama.lowercase() }
        }
        _prestasiListState.value = UiState.Success(filtered)
    }
    fun resetOperationState() {
        _operationState.value = UiState.Idle
    }
    private fun savePrestasiToRoomDatabase(prestasiList: List<Prestasi>) {
        viewModelScope.launch {
            try {
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    val database = AppDatabase.getDatabase(context)
                    val prestasiDao = database.prestasiDao()
                    prestasiDao.insertAllPrestasi(prestasiList)
                }
                Log.d("RoomDB", "✅ ${prestasiList.size} prestasi tersimpan ke Room database")
            } catch (e: Exception) {
                Log.e("RoomDB", "❌ Error menyimpan ke Room database: ${e.message}", e)
            }
        }
    }
    fun viewRoomDatabaseData() {
        viewModelScope.launch {
            try {
                val (allPrestasi, totalCount) = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    val database = AppDatabase.getDatabase(context)
                    val prestasiDao = database.prestasiDao()
                    val all = prestasiDao.getAllPrestasi().first()
                    val count = prestasiDao.getPrestasiCount().first()
                    Pair(all, count)
                }
                Log.d("RoomDB", "═══════════════════════════════════════════════════════")
                Log.d("RoomDB", "📊 DATA ROOM DATABASE - PRESTASI")
                Log.d("RoomDB", "═══════════════════════════════════════════════════════")
                Log.d("RoomDB", "Total Data: $totalCount")
                Log.d("RoomDB", "═══════════════════════════════════════════════════════")
                if (allPrestasi.isEmpty()) {
                    Log.d("RoomDB", "⚠️ Database kosong - tidak ada data prestasi")
                } else {
                    allPrestasi.forEachIndexed { index, prestasi ->
                        Log.d("RoomDB", "\n📄 Data #${index + 1}:")
                        Log.d("RoomDB", "   ID: ${prestasi.id}")
                        Log.d("RoomDB", "   User ID: ${prestasi.userId}")
                        Log.d("RoomDB", "   Nama: ${prestasi.nama}")
                        Log.d("RoomDB", "   Jenis: ${prestasi.jenis}")
                        Log.d("RoomDB", "   Tingkat: ${prestasi.tingkat}")
                        Log.d("RoomDB", "   Tahun: ${prestasi.tahun}")
                        Log.d("RoomDB", "   Penyelenggara: ${prestasi.penyelenggara}")
                        Log.d("RoomDB", "   Deskripsi: ${prestasi.deskripsi}")
                        Log.d("RoomDB", "   File Path: ${prestasi.filePath ?: "Tidak ada"}")
                        Log.d("RoomDB", "   Tanggal: ${prestasi.tanggal ?: "Tidak ada"}")
                        Log.d("RoomDB", "   File Size: ${prestasi.fileSize ?: "Tidak ada"}")
                        Log.d("RoomDB", "   Created At: ${prestasi.createdAt}")
                    }
                }
                Log.d("RoomDB", "\n📊 STATISTIK PER KATEGORI:")
                val (prestasiCount, sertifikatCount, organisasiCount) = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    val database = AppDatabase.getDatabase(context)
                    val prestasiDao = database.prestasiDao()
                    val pCount = prestasiDao.getPrestasiCountByJenis("PRESTASI").first()
                    val sCount = prestasiDao.getPrestasiCountByJenis("SERTIFIKAT").first()
                    val oCount = prestasiDao.getPrestasiCountByJenis("ORGANISASI").first()
                    Triple(pCount, sCount, oCount)
                }
                Log.d("RoomDB", "   PRESTASI: $prestasiCount")
                Log.d("RoomDB", "   SERTIFIKAT: $sertifikatCount")
                Log.d("RoomDB", "   ORGANISASI: $organisasiCount")
                Log.d("RoomDB", "═══════════════════════════════════════════════════════")
                Log.d("RoomDB", "✅ Selesai membaca data Room database")
                Log.d("RoomDB", "═══════════════════════════════════════════════════════")
            } catch (e: Exception) {
                Log.e("RoomDB", "❌ Error membaca Room database: ${e.message}", e)
            }
        }
    }
    fun exportPrestasiToPdf(
        context: Context,
        onSuccess: (Uri) -> Unit
    ) {
        viewModelScope.launch {
            try {
                val currentList = prestasiListState.value
                if (currentList is UiState.Success) {
                    val prestasiList = currentList.data
                    if (prestasiList.isEmpty()) {
                        _operationState.value = UiState.Error("Tidak ada prestasi untuk di-export")
                        return@launch
                    }
                    val mahasiswaName = "Mahasiswa"
                    val mahasiswaNim = "123456"
                    _operationState.value = UiState.Loading
                    Log.d(TAG, "📄 Exporting ${prestasiList.size} prestasi to PDF")
                    val pdfExporter = PdfExporter(context)
                    pdfExporter.exportPrestasiToPdf(
                        prestasiList = prestasiList,
                        mahasiswaName = mahasiswaName,
                        mahasiswaNim = mahasiswaNim,
                        onSuccess = { uri ->
                            Log.d(TAG, "✅ PDF exported: $uri")
                            _operationState.value = UiState.Success("PDF berhasil disimpan!")
                            onSuccess(uri)
                        },
                        onError = { error ->
                            Log.e(TAG, "❌ PDF export failed: $error")
                            _operationState.value = UiState.Error("Gagal export PDF: $error")
                        }
                    )
                } else {
                    _operationState.value = UiState.Error("Data prestasi tidak tersedia")
                }
            } catch (e: Exception) {
                Log.e(TAG, "💥 Export PDF error", e)
                _operationState.value = UiState.Error("Export gagal: ${e.message}")
            }
        }
    }
    fun setSortOption(option: SortOption) {
        _currentSortOption.value = option
        filterPrestasiList()
        Log.d(TAG, "📊 Sort option changed to: ${option.displayName}")
    }
    fun toggleFavorite(prestasiId: Int) {
        if (favoriteIds.contains(prestasiId)) {
            favoriteIds.remove(prestasiId)
            Log.d(TAG, "⭐ Removed from favorites: $prestasiId")
        } else {
            favoriteIds.add(prestasiId)
            Log.d(TAG, "⭐ Added to favorites: $prestasiId")
        }
        if (_showFavoritesOnly.value) {
            filterPrestasiList()
        }
    }
    fun isFavorite(prestasiId: Int): Boolean {
        return favoriteIds.contains(prestasiId)
    }
    fun toggleShowFavoritesOnly() {
        _showFavoritesOnly.value = !_showFavoritesOnly.value
        filterPrestasiList()
        Log.d(TAG, "⭐ Show favorites only: ${_showFavoritesOnly.value}")
    }
}