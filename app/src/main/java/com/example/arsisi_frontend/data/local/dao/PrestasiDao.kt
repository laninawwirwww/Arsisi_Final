package com.example.arsisi_frontend.data.local.dao
import androidx.room.*
import com.example.arsisi_frontend.data.model.Prestasi
import kotlinx.coroutines.flow.Flow
@Dao
interface PrestasiDao {
    @Query("SELECT * FROM prestasi ORDER BY tanggal DESC, id DESC")
    fun getAllPrestasi(): Flow<List<Prestasi>>
    @Query("SELECT * FROM prestasi WHERE id = :id")
    fun getPrestasiById(id: Int): Flow<Prestasi?>
    @Query("SELECT * FROM prestasi WHERE userId = :userId ORDER BY tanggal DESC, id DESC")
    fun getPrestasiByUserId(userId: Int): Flow<List<Prestasi>>
    @Query("SELECT * FROM prestasi WHERE jenis = :jenis ORDER BY tanggal DESC, id DESC")
    fun getPrestasiByJenis(jenis: String): Flow<List<Prestasi>>
    @Query("SELECT * FROM prestasi WHERE nama LIKE '%' || :searchQuery || '%' OR deskripsi LIKE '%' || :searchQuery || '%' ORDER BY tanggal DESC, id DESC")
    fun searchPrestasi(searchQuery: String): Flow<List<Prestasi>>
    @Query("SELECT * FROM prestasi WHERE jenis = :jenis AND (nama LIKE '%' || :searchQuery || '%' OR deskripsi LIKE '%' || :searchQuery || '%') ORDER BY tanggal DESC, id DESC")
    fun getPrestasiByJenisAndSearch(jenis: String, searchQuery: String): Flow<List<Prestasi>>
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPrestasi(prestasi: Prestasi): Long
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllPrestasi(prestasiList: List<Prestasi>)
    @Update
    suspend fun updatePrestasi(prestasi: Prestasi)
    @Query("DELETE FROM prestasi WHERE id = :id")
    suspend fun deletePrestasiById(id: Int)
    @Delete
    suspend fun deletePrestasi(prestasi: Prestasi)
    @Query("DELETE FROM prestasi")
    suspend fun deleteAllPrestasi()
    @Query("SELECT COUNT(*) FROM prestasi")
    fun getPrestasiCount(): Flow<Int>
    @Query("SELECT COUNT(*) FROM prestasi WHERE jenis = :jenis")
    fun getPrestasiCountByJenis(jenis: String): Flow<Int>
    @Query("SELECT * FROM prestasi ORDER BY tanggal DESC, id DESC LIMIT :limit")
    fun getLatestPrestasi(limit: Int): Flow<List<Prestasi>>
}