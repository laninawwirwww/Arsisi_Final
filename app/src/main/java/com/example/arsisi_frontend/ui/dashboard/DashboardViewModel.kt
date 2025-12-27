package com.example.arsisi_frontend.ui.dashboard
import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import com.example.arsisi_frontend.data.model.DashboardStats
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import com.example.arsisi_frontend.data.repository.AgendaRepository
import com.example.arsisi_frontend.data.repository.AkademikRepository
import com.example.arsisi_frontend.data.remote.ApiClient
import com.example.arsisi_frontend.utils.PreferencesManager
import com.example.arsisi_frontend.utils.Constants
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import androidx.lifecycle.viewModelScope
class DashboardViewModel(
    application: Application,
    private val agendaRepository: AgendaRepository,
    private val akademikRepository: AkademikRepository
) : AndroidViewModel(application) {
    private val apiService = ApiClient.apiService
    private val prefsManager = PreferencesManager(application.applicationContext)
    private val _stats = MutableStateFlow(
        DashboardStats(
            totalAgenda = 0,
            totalMataKuliah = 0,
            totalDokumen = 0,
            totalPrestasi = 0,
            totalTugas = 0
        )
    )
    val stats: StateFlow<DashboardStats> = _stats.asStateFlow()
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()
    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()
    private val _userName = MutableStateFlow("")
    val userName: StateFlow<String> = _userName.asStateFlow()
    private val _userPhotoUrl = MutableStateFlow<String?>(null)
    val userPhotoUrl: StateFlow<String?> = _userPhotoUrl.asStateFlow()
    init {
        fetchStats()
        fetchProfile()
    }
    private fun fetchProfile() {
        viewModelScope.launch {
            try {
                val token = prefsManager.getToken()
                if (token.isNullOrEmpty()) return@launch
                val response = apiService.getMahasiswaProfile("Bearer $token")
                if (response.isSuccessful) {
                    val profile = response.body()
                    _userName.value = profile?.nama ?: ""
                    if (!profile?.fotoProfil.isNullOrEmpty()) {
                        val photoPath = profile?.fotoProfil?.removePrefix("/")
                        _userPhotoUrl.value = "${Constants.BASE_URL}$photoPath"
                        Log.d("DashboardVM", "✅ Profile photo URL: ${_userPhotoUrl.value}")
                    }
                    profile?.nama?.let { prefsManager.saveUserName(it) }
                }
            } catch (e: Exception) {
                Log.e("DashboardVM", "Error fetching profile: ${e.message}")
            }
        }
    }
    private fun fetchStats() {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                combine(
                    agendaRepository.getAgendas(),
                    akademikRepository.getAllDocuments()
                ) { agendas, documents ->
                    DashboardStats(
                        totalAgenda = agendas.size,
                        totalMataKuliah = 0,
                        totalDokumen = documents.size,
                        totalPrestasi = 0,
                        totalTugas = 0
                    )
                }.collect { newStats ->
                    _stats.value = newStats
                    _isLoading.value = false
                    fetchTugasCount()
                    fetchArsipPrestasiCount()
                }
            } catch (e: Exception) {
                Log.e("DashboardVM", "Error fetching stats: ${e.message}")
                _error.value = e.message
                _isLoading.value = false
            }
        }
    }
    private fun fetchTugasCount() {
        viewModelScope.launch {
            try {
                val token = prefsManager.getToken()
                if (token.isNullOrEmpty()) return@launch
                val response = apiService.getTugasSaya("Bearer $token")
                val count = response.size
                Log.d("DashboardVM", "✅ Tugas count: $count")
                _stats.value = _stats.value.copy(totalTugas = count)
            } catch (e: Exception) {
                Log.e("DashboardVM", "Error fetching tugas count: ${e.message}")
            }
        }
    }
    private fun fetchArsipPrestasiCount() {
        viewModelScope.launch {
            try {
                val token = prefsManager.getToken()
                if (token.isNullOrEmpty()) return@launch
                val response = apiService.getArsip("Bearer $token")
                if (response.isSuccessful) {
                    val arsipList = response.body()?.data ?: emptyList()
                    val prestasiCount = arsipList.size
                    Log.d("DashboardVM", "✅ Arsip Prestasi count: $prestasiCount")
                    _stats.value = _stats.value.copy(totalPrestasi = prestasiCount)
                }
            } catch (e: Exception) {
                Log.e("DashboardVM", "Error fetching arsip count: ${e.message}")
            }
        }
    }
}