package com.example.arsisi_frontend.data.repository
import android.util.Log
import com.example.arsisi_frontend.data.local.dao.TugasDao
import com.example.arsisi_frontend.data.mapper.toEntity
import com.example.arsisi_frontend.data.mapper.toModel
import com.example.arsisi_frontend.data.model.CreateTugasRequest
import com.example.arsisi_frontend.data.model.SimpleResponse
import com.example.arsisi_frontend.data.model.Tugas
import com.example.arsisi_frontend.data.remote.ApiService
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
class TugasRepository(
    private val apiService: ApiService,
    private val tugasDao: TugasDao
) {
    fun getTugasSaya(authToken: String): Flow<List<Tugas>> = flow {
        try {
            Log.d("TugasRepository", "=================================")
            Log.d("TugasRepository", "📥 API: getTugasSaya")
            Log.d("TugasRepository", "🔑 Token: ${authToken.take(30)}...")
            val authHeader = "Bearer $authToken"
            val response = apiService.getTugasSaya(authHeader)
            Log.d("TugasRepository", "✅ API Response received:")
            Log.d("TugasRepository", "  - Count: ${response.size}")
            if (response.isNotEmpty()) {
                Log.d("TugasRepository", "  - First item: ${response.first().judul}")
                Log.d("TugasRepository", "  - First item ID: ${response.first().tugasId}")
            } else {
                Log.w("TugasRepository", "  - ⚠️ Response is empty!")
            }
            try {
                val entities = response.map { it.toEntity() }
                tugasDao.insertAll(entities)
                Log.d("TugasRepository", "✅ Cached ${entities.size} items")
            } catch (cacheError: Exception) {
                Log.e("TugasRepository", "❌ Error caching: ${cacheError.message}")
            }
            Log.d("TugasRepository", "✅ Emitting ${response.size} items")
            Log.d("TugasRepository", "=================================")
            emit(response)
        } catch (e: Exception) {
            Log.e("TugasRepository", "=================================")
            Log.e("TugasRepository", "❌ API error, trying cache fallback")
            Log.e("TugasRepository", "  - Error type: ${e::class.simpleName}")
            Log.e("TugasRepository", "  - Error message: ${e.message}")
            e.printStackTrace()
            try {
                val cached = tugasDao.getTugasSayaOnce()
                Log.d("TugasRepository", "✅ Using cache: ${cached.size} items")
                emit(cached.map { it.toModel() })
            } catch (cacheError: Exception) {
                Log.e("TugasRepository", "❌ Cache error: ${cacheError.message}")
                emit(emptyList())
            }
            Log.d("TugasRepository", "=================================")
        }
    }
    fun getTugasPublik(authToken: String): Flow<List<Tugas>> = flow {
        try {
            Log.d("TugasRepository", "API: getTugasPublik")
            val authHeader = "Bearer $authToken"
            val response = apiService.getTugasPublik(authHeader)
            tugasDao.insertAll(response.map { it.toEntity() })
            emit(response)
        } catch (e: Exception) {
            Log.e("TugasRepository", "API error, fallback cache", e)
            val cached = tugasDao.getTugasPublikOnce()
            emit(cached.map { it.toModel() })
        }
    }
    fun getTugasById(tugasId: Int): Flow<Tugas> = flow {
        try {
            Log.d("TugasRepository", "API: getTugasById $tugasId")
            val response = apiService.getTugasById(tugasId)
            tugasDao.insertAll(listOf(response.toEntity()))
            emit(response)
        } catch (e: Exception) {
            Log.e("TugasRepository", "API error, fallback cache", e)
            val cached = tugasDao.getTugasByIdOnce(tugasId)
                ?: throw Exception("Data tidak ditemukan")
            emit(cached.toModel())
        }
    }
    fun createTugas(authToken: String, request: CreateTugasRequest): Flow<SimpleResponse> = flow {
        try {
            Log.d("TugasRepository", "📤 Creating tugas with token: ${authToken.take(30)}...")
            val authHeader = "Bearer $authToken"
            val response = apiService.createTugas(authHeader, request)
            Log.d("TugasRepository", "✅ Tugas created successfully: ${response.message}")
            emit(response)
        } catch (e: Exception) {
            Log.e("TugasRepository", "❌ Error creating tugas: ${e.message}", e)
            throw e
        }
    }
    fun updateTugas(
        tugasId: Int,
        authToken: String,
        request: CreateTugasRequest
    ): Flow<SimpleResponse> = flow {
        try {
            Log.d("TugasRepository", "📤 Updating tugas $tugasId with token: ${authToken.take(30)}...")
            val authHeader = "Bearer $authToken"
            val response = apiService.updateTugas(tugasId, authHeader, request)
            Log.d("TugasRepository", "✅ Tugas updated successfully: ${response.message}")
            emit(response)
        } catch (e: Exception) {
            Log.e("TugasRepository", "❌ Error updating tugas: ${e.message}", e)
            throw e
        }
    }
    fun deleteTugas(tugasId: Int, authToken: String): Flow<SimpleResponse> = flow {
        try {
            Log.d("TugasRepository", "📤 Deleting tugas $tugasId with token: ${authToken.take(30)}...")
            val authHeader = "Bearer $authToken"
            val response = apiService.deleteTugas(tugasId, authHeader)
            Log.d("TugasRepository", "✅ Tugas deleted successfully: ${response.message}")
            tugasDao.deleteTugasById(tugasId)
            emit(response)
        } catch (e: Exception) {
            Log.e("TugasRepository", "❌ Error deleting tugas: ${e.message}", e)
            throw e
        }
    }
}