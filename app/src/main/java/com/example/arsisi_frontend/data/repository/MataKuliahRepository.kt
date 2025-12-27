package com.example.arsisi_frontend.data.repository
import android.util.Log
import com.example.arsisi_frontend.data.local.dao.MataKuliahDao
import com.example.arsisi_frontend.data.mapper.toEntity
import com.example.arsisi_frontend.data.mapper.toModel
import com.example.arsisi_frontend.data.model.MataKuliah
import com.example.arsisi_frontend.data.remote.ApiService
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
class MataKuliahRepository(
    private val apiService: ApiService,
    private val mataKuliahDao: MataKuliahDao
) {
    fun getAllMataKuliah(authToken: String): Flow<List<MataKuliah>> = flow {
        try {
            Log.d("MataKuliahRepo", "=================================")
            Log.d("MataKuliahRepo", "🔵 Mulai fetching API...")
            Log.d("MataKuliahRepo", "🔑 Token: ${authToken.take(30)}...")
            val authHeader = "Bearer $authToken"
            Log.d("MataKuliahRepo", "📡 Calling API with header: ${authHeader.take(40)}...")
            val apiData = apiService.getAllMataKuliah(authHeader)
            Log.d("MataKuliahRepo", "✅ API berhasil, jumlah data: ${apiData.size}")
            if (apiData.isEmpty()) {
                Log.w("MataKuliahRepo", "⚠️ API mengembalikan empty list!")
                Log.w("MataKuliahRepo", "⚠️ Kemungkinan: 1) Tidak ada data untuk mahasiswa_id ini, 2) Token tidak valid, 3) Backend error")
            } else {
                Log.d("MataKuliahRepo", "📚 First matkul: ${apiData.first().namaMatakuliah} (ID: ${apiData.first().matakuliahId})")
                Log.d("MataKuliahRepo", "📚 Mahasiswa ID: ${apiData.first().mahasiswaId}")
                apiData.forEachIndexed { index, matkul ->
                    Log.d("MataKuliahRepo", "  [$index] ${matkul.namaMatakuliah} (ID: ${matkul.matakuliahId}, Mahasiswa: ${matkul.mahasiswaId})")
                }
            }
            try {
                mataKuliahDao.clearAll()
                val entities = apiData.map { it.toEntity() }
                mataKuliahDao.insertAll(entities)
                Log.d("MataKuliahRepo", "✅ Berhasil simpan ${entities.size} items ke Room database")
            } catch (cacheError: Exception) {
                Log.e("MataKuliahRepo", "❌ Error saving to cache: ${cacheError.message}")
                cacheError.printStackTrace()
            }
            Log.d("MataKuliahRepo", "✅ Emitting ${apiData.size} items")
            Log.d("MataKuliahRepo", "=================================")
            emit(apiData)
        } catch (e: Exception) {
            Log.e("MataKuliahRepo", "=================================")
            Log.e("MataKuliahRepo", "❌ DETAIL ERROR: ${e.message}")
            Log.e("MataKuliahRepo", "❌ Error type: ${e::class.simpleName}")
            Log.e("MataKuliahRepo", "❌ Stack trace:")
            e.printStackTrace()
            Log.e("MataKuliahRepo", "=================================")
            try {
                val cached = mataKuliahDao.getAllOnce()
                if (cached.isNotEmpty()) {
                    Log.d("MataKuliahRepo", "✅ Menggunakan data dari Cache (${cached.size} items)")
                    emit(cached.map { it.toModel() })
                } else {
                    Log.e("MataKuliahRepo", "❌ Database kosong dan API error!")
                    emit(emptyList())
                }
            } catch (cacheError: Exception) {
                Log.e("MataKuliahRepo", "❌ Error reading cache: ${cacheError.message}")
                emit(emptyList())
            }
        }
    }
}