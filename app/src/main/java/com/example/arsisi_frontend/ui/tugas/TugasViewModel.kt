package com.example.arsisi_frontend.ui.tugas
import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.arsisi_frontend.data.model.CreateTugasRequest
import com.example.arsisi_frontend.data.model.Tugas
import com.example.arsisi_frontend.data.model.TugasFormState
import com.example.arsisi_frontend.data.repository.MataKuliahRepository
import com.example.arsisi_frontend.data.repository.TugasRepository
import com.example.arsisi_frontend.utils.NotificationHelper
import com.example.arsisi_frontend.utils.PreferencesManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
class TugasViewModel(
    application: Application,
    private val tugasRepository: TugasRepository,
    private val matakuliahRepository: MataKuliahRepository
) : AndroidViewModel(application) {
    private val notificationHelper = NotificationHelper(application.applicationContext)
    private val prefsManager = PreferencesManager(application.applicationContext)
    sealed class ListUiState {
        data object Loading : ListUiState()
        data class Success(val tugasList: List<Tugas>, val isPublic: Boolean) : ListUiState()
        data class Error(val message: String) : ListUiState()
    }
    sealed class DetailUiState {
        data object Loading : DetailUiState()
        data class Success(val tugas: Tugas) : DetailUiState()
        data class Error(val message: String) : DetailUiState()
    }
    enum class TugasType { SAYA, PUBLIK }
    data class MataKuliahEksplorasi(
        val matakuliahId: Int?,
        val namaMatakuliah: String?,
        val kodeMatakuliah: String?,
        val jumlahTugas: Int
    )
    private val _listUiState = MutableStateFlow<ListUiState>(ListUiState.Loading)
    val listUiState: StateFlow<ListUiState> = _listUiState
    private val _detailUiState = MutableStateFlow<DetailUiState>(DetailUiState.Loading)
    val detailUiState: StateFlow<DetailUiState> = _detailUiState
    private val _formState = MutableStateFlow(TugasFormState())
    val formState: StateFlow<TugasFormState> = _formState
    private val _selectedType = MutableStateFlow(TugasType.SAYA)
    val selectedType: StateFlow<TugasType> = _selectedType
    init {
        fetchTugasList(TugasType.SAYA)
        fetchMataKuliah()
    }
    fun switchType(type: TugasType) {
        _selectedType.value = type
        fetchTugasList(type)
    }
    private fun fetchTugasList(type: TugasType) {
        _listUiState.value = ListUiState.Loading
        viewModelScope.launch {
            try {
                val token = prefsManager.getToken()
                if (token.isNullOrEmpty()) {
                    Log.e("TugasVM", "❌ No token for fetchTugasList")
                    _listUiState.value = ListUiState.Error("Token tidak ditemukan. Silakan login ulang.")
                    return@launch
                }
                val flow = when (type) {
                    TugasType.SAYA -> tugasRepository.getTugasSaya(token)
                    TugasType.PUBLIK -> tugasRepository.getTugasPublik(token)
                }
                flow.catch { e ->
                    Log.e("TugasVM", "❌ Error fetching tugas list:")
                    Log.e("TugasVM", "  - Type: ${e::class.simpleName}")
                    Log.e("TugasVM", "  - Message: ${e.message}")
                    Log.e("TugasVM", "  - Localized: ${e.localizedMessage}")
                    e.printStackTrace()
                    _listUiState.value = ListUiState.Error(e.localizedMessage ?: "Gagal memuat tugas.")
                }.collect { tugasList ->
                    Log.d("TugasVM", "✅ Tugas list loaded successfully:")
                    Log.d("TugasVM", "  - Count: ${tugasList.size}")
                    if (tugasList.isNotEmpty()) {
                        Log.d("TugasVM", "  - First tugas: ${tugasList.first().judul}")
                        Log.d("TugasVM", "  - First tugas ID: ${tugasList.first().tugasId}")
                    } else {
                        Log.w("TugasVM", "  - ⚠️ List is empty!")
                    }
                    _listUiState.value = ListUiState.Success(tugasList, type == TugasType.PUBLIK)
                }
            } catch (e: Exception) {
                Log.e("TugasVM", "Exception in fetchTugasList: ${e.message}")
                _listUiState.value = ListUiState.Error("Terjadi kesalahan: ${e.message ?: "Unknown error"}")
            }
        }
    }
    fun refreshTugasList() {
        fetchTugasList(_selectedType.value)
    }
    fun deleteTugas(tugasId: Int) {
        viewModelScope.launch {
            try {
                val token = prefsManager.getToken()
                if (token.isNullOrEmpty()) {
                    Log.e("TugasViewModel", "❌ No token for delete")
                    return@launch
                }
                tugasRepository.deleteTugas(tugasId, token)
                    .catch { e ->
                        Log.e("TugasViewModel", "Error delete: ${e.message}")
                    }
                    .collect {
                        refreshTugasList()
                    }
            } catch (e: Exception) {
                Log.e("TugasViewModel", "Exception in deleteTugas: ${e.message}")
            }
        }
    }
    fun getEksplorasiPerMatkul(tugasList: List<Tugas>): List<MataKuliahEksplorasi> {
        return tugasList
            .filter { it.visibility?.equals("Publik", ignoreCase = true) == true }
            .groupBy { it.matakuliah_id }
            .map { (_, list) ->
                val first = list.first()
                MataKuliahEksplorasi(
                    matakuliahId = first.matakuliah_id,
                    namaMatakuliah = first.namaMatakuliah,
                    kodeMatakuliah = first.kodeMatakuliah,
                    jumlahTugas = list.size
                )
            }
            .sortedBy { it.namaMatakuliah ?: "" }
    }
    fun loadTugasDetail(tugasId: Int) {
        _detailUiState.value = DetailUiState.Loading
        viewModelScope.launch {
            tugasRepository.getTugasById(tugasId)
                .catch { e ->
                    _detailUiState.value = DetailUiState.Error(e.localizedMessage ?: "Gagal memuat detail.")
                }
                .collect { tugas ->
                    _detailUiState.value = DetailUiState.Success(tugas)
                }
        }
    }
    fun loadTugasForEdit(tugasId: Int) {
        _formState.update { it.copy(isLoading = true) }
        viewModelScope.launch {
            tugasRepository.getTugasById(tugasId)
                .catch { e ->
                    _formState.update { it.copy(isLoading = false, errorMessage = e.localizedMessage) }
                }
                .collect { tugas ->
                    _formState.update {
                        it.copy(
                            isLoading = false,
                            selectedMatkulId = tugas.matakuliah_id,
                            judul = tugas.judul ?: "",
                            deskripsi = tugas.deskripsi ?: "",
                            linkTugas = tugas.linkTugas ?: "",
                            visibility = tugas.visibility ?: "Private",
                            tipe_tugas = tugas.tipe_tugas ?: "Individu"
                        )
                    }
                }
        }
    }
    fun submitForm(tugasId: Int? = null) {
        val currentState = _formState.value
        Log.d("TugasVM", "=================================")
        Log.d("TugasVM", "📝 SUBMIT FORM - Tugas ID: $tugasId")
        Log.d("TugasVM", "📝 Form State:")
        Log.d("TugasVM", "  - Judul: ${currentState.judul}")
        Log.d("TugasVM", "  - Deskripsi: ${currentState.deskripsi?.take(50)}...")
        Log.d("TugasVM", "  - Link: ${currentState.linkTugas?.take(50)}...")
        Log.d("TugasVM", "  - Visibility: ${currentState.visibility}")
        Log.d("TugasVM", "  - Tipe Tugas: ${currentState.tipe_tugas}")
        Log.d("TugasVM", "  - Matkul ID: ${currentState.selectedMatkulId}")
        if (currentState.selectedMatkulId == null || currentState.judul.isBlank()) {
            Log.e("TugasVM", "❌ Validation failed: Matkul=${currentState.selectedMatkulId}, Judul=${currentState.judul.isNotBlank()}")
            _formState.update { it.copy(errorMessage = "Judul dan Mata Kuliah wajib diisi.") }
            return
        }
        _formState.update { it.copy(isSaving = true, errorMessage = null) }
        val requestBody = CreateTugasRequest(
            judul = currentState.judul,
            deskripsi = currentState.deskripsi,
            linkTugas = currentState.linkTugas.ifBlank { null },
            visibility = currentState.visibility,
            matakuliahId = currentState.selectedMatkulId!!,
            tipe_tugas = currentState.tipe_tugas
        )
        Log.d("TugasVM", "📝 Request Body:")
        Log.d("TugasVM", "  - judul: ${requestBody.judul}")
        Log.d("TugasVM", "  - matakuliahId: ${requestBody.matakuliahId}")
        Log.d("TugasVM", "  - tipe_tugas: ${requestBody.tipe_tugas}")
        Log.d("TugasVM", "  - visibility: ${requestBody.visibility}")
        viewModelScope.launch {
            try {
                val token = prefsManager.getToken()
                if (token.isNullOrEmpty()) {
                    Log.e("TugasVM", "❌ No token found!")
                    _formState.update {
                        it.copy(
                            isSaving = false,
                            errorMessage = "Token tidak ditemukan. Silakan login ulang."
                        )
                    }
                    return@launch
                }
                Log.d("TugasVM", "🔑 Token found: ${token.take(30)}...")
                val flow = if (tugasId == null) {
                    Log.d("TugasVM", "📤 Creating new tugas...")
                    tugasRepository.createTugas(token, requestBody)
                } else {
                    Log.d("TugasVM", "📤 Updating tugas $tugasId...")
                    tugasRepository.updateTugas(tugasId, token, requestBody)
                }
                flow.catch { e ->
                    Log.e("TugasVM", "❌ ERROR submitting form:")
                    Log.e("TugasVM", "  - Type: ${e::class.simpleName}")
                    Log.e("TugasVM", "  - Message: ${e.message}")
                    Log.e("TugasVM", "  - Localized: ${e.localizedMessage}")
                    e.printStackTrace()
                    val errorMsg = e.localizedMessage ?: e.message ?: "Gagal menyimpan tugas. Silakan coba lagi."
                    _formState.update { it.copy(isSaving = false, errorMessage = errorMsg) }
                }.collect { response ->
                    Log.d("TugasVM", "✅ Response received:")
                    Log.d("TugasVM", "  - Success: ${response.success}")
                    Log.d("TugasVM", "  - Message: ${response.message}")
                    Log.d("TugasVM", "  - ID: ${response.id ?: response.tugasId}")
                    if (response.success != false) {
                        Log.d("TugasVM", "✅ Tugas berhasil disimpan, refreshing list...")
                        _formState.update { it.copy(isSaving = false, successMessage = response.message ?: "Tugas berhasil disimpan") }
                        val notifTitle = if (tugasId == null) "Tugas Baru Ditambahkan" else "Tugas Diperbarui"
                        val notifMessage = "\"${currentState.judul}\" berhasil disimpan"
                        NotificationHelper.showSuccessNotification(
                            context = getApplication<Application>().applicationContext,
                            notificationId = (System.currentTimeMillis() % Int.MAX_VALUE).toInt(),
                            title = notifTitle,
                            message = notifMessage
                        )
                        kotlinx.coroutines.delay(500)
                        refreshTugasList()
                        Log.d("TugasVM", "✅ Refresh triggered")
                    } else {
                        Log.e("TugasVM", "❌ Response indicates failure")
                        _formState.update {
                            it.copy(
                                isSaving = false,
                                errorMessage = response.message ?: "Gagal menyimpan tugas"
                            )
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e("TugasVM", "❌ EXCEPTION in submitForm:", e)
                e.printStackTrace()
                _formState.update {
                    it.copy(
                        isSaving = false,
                        errorMessage = "Terjadi kesalahan: ${e.message ?: "Unknown error"}"
                    )
                }
            }
            Log.d("TugasVM", "=================================")
        }
    }
    fun onJudulChange(v: String) = _formState.update { it.copy(judul = v) }
    fun onDeskripsiChange(v: String) = _formState.update { it.copy(deskripsi = v) }
    fun onLinkTugasChange(v: String) = _formState.update { it.copy(linkTugas = v) }
    fun onMatkulSelected(id: Int) = _formState.update { it.copy(selectedMatkulId = id) }
    fun onTypeSelected(t: String) = _formState.update { it.copy(tipe_tugas = t) }
    fun onVisibilityToggle(isPub: Boolean) = _formState.update {
        it.copy(visibility = if (isPub) "Publik" else "Private")
    }
    fun resetFormState() = _formState.update { TugasFormState(mataKuliahList = it.mataKuliahList) }
    fun onSuccessMessageShown() = _formState.update { it.copy(successMessage = null) }
    fun fetchMataKuliah() {
        viewModelScope.launch {
            try {
                _formState.update { it.copy(isLoading = true) }
                val token = prefsManager.getToken()
                if (token.isNullOrEmpty()) {
                    Log.e("TugasVM", "❌ No token for mata kuliah")
                    _formState.update {
                        it.copy(
                            mataKuliahList = emptyList(),
                            isLoading = false,
                            errorMessage = "Token tidak ditemukan. Silakan login ulang."
                        )
                    }
                    return@launch
                }
                Log.d("TugasVM", "🔑 Token found, fetching mata kuliah...")
                matakuliahRepository.getAllMataKuliah(token)
                    .collect { list ->
                        Log.d("TugasVM", "✅ Loaded ${list.size} mata kuliah")
                        if (list.isEmpty()) {
                            Log.w("TugasVM", "⚠️ Mata kuliah list is empty!")
                        } else {
                            Log.d("TugasVM", "📚 First matkul: ${list.first().namaMatakuliah}")
                        }
                        _formState.update {
                            it.copy(
                                mataKuliahList = list,
                                isLoading = false,
                                errorMessage = if (list.isEmpty()) "Tidak ada mata kuliah tersedia" else null
                            )
                        }
                    }
            } catch (e: Exception) {
                Log.e("TugasVM", "❌ Error fetching mata kuliah: ${e.message}", e)
                e.printStackTrace()
                _formState.update {
                    it.copy(
                        mataKuliahList = emptyList(),
                        isLoading = false,
                        errorMessage = "Gagal memuat mata kuliah: ${e.message}"
                    )
                }
            }
        }
    }
    companion object {
        fun provideFactory(
            application: Application,
            tugasRepository: TugasRepository,
            matakuliahRepository: MataKuliahRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return TugasViewModel(application, tugasRepository, matakuliahRepository) as T
            }
        }
    }
}