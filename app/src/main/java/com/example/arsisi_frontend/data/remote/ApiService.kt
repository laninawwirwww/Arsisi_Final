package com.example.arsisi_frontend.data.remote
import com.example.arsisi_frontend.data.remote.dto.*
import com.example.arsisi_frontend.data.model.*
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.http.*
interface ApiService {
    @POST("auth/register")
    suspend fun register(@Body request: RegisterRequest): Response<AuthResponse>
    @POST("auth/login")
    suspend fun login(@Body request: LoginRequest): Response<AuthResponse>
    @GET("auth/profile")
    suspend fun getProfile(@Header("Authorization") token: String): Response<AuthResponse>
    @GET("tugas/saya")
    suspend fun getTugasSaya(@Header("Authorization") token: String): List<Tugas>
    @GET("tugas/publik")
    suspend fun getTugasPublik(@Header("Authorization") token: String): List<Tugas>
    @GET("mata-kuliah")
    suspend fun getAllMataKuliah(@Header("Authorization") token: String): List<MataKuliah>
    @GET("tugas/{id}")
    suspend fun getTugasById(@Path("id") tugasId: Int): Tugas
    @POST("tugas")
    suspend fun createTugas(@Header("Authorization") token: String, @Body request: CreateTugasRequest): SimpleResponse
    @PUT("tugas/{id}")
    suspend fun updateTugas(@Path("id") tugasId: Int, @Header("Authorization") token: String, @Body request: CreateTugasRequest): SimpleResponse
    @DELETE("tugas/{id}")
    suspend fun deleteTugas(@Path("id") tugasId: Int, @Header("Authorization") token: String): SimpleResponse
    @GET("agenda")
    suspend fun getAllAgenda(@Header("Authorization") token: String): Response<List<Agenda>>
    @Multipart
    @POST("agenda")
    suspend fun createAgenda(
        @Header("Authorization") token: String,
        @Part("judul") judul: RequestBody,
        @Part("deskripsi") deskripsi: RequestBody?,
        @Part("tanggal") tanggal: RequestBody,
        @Part("waktu") waktu: RequestBody?,
        @Part("kategori") kategori: RequestBody?,
        @Part("prioritas") prioritas: RequestBody?,
        @Part("reminder_setting") reminderSetting: RequestBody?,
        @Part file: MultipartBody.Part?
    ): Response<ApiResponse>
    @Multipart
    @PUT("agenda/{id}")
    suspend fun updateAgenda(
        @Header("Authorization") token: String,
        @Path("id") id: Int,
        @Part("judul") judul: RequestBody,
        @Part("deskripsi") deskripsi: RequestBody?,
        @Part("tanggal") tanggal: RequestBody,
        @Part("waktu") waktu: RequestBody?,
        @Part("kategori") kategori: RequestBody?,
        @Part("prioritas") prioritas: RequestBody?,
        @Part("reminder_setting") reminderSetting: RequestBody?,
        @Part file: MultipartBody.Part?
    ): Response<ApiResponse>
    @DELETE("agenda/{id}")
    suspend fun deleteAgenda(@Header("Authorization") token: String, @Path("id") id: Int): Response<ApiResponse>
    @GET("prestasi")
    suspend fun getPrestasi(@Header("Authorization") token: String, @Query("user_id") userId: Int): Response<PrestasiResponse>
    @GET("prestasi/{id}")
    suspend fun getPrestasiById(@Header("Authorization") token: String, @Path("id") id: Int): Response<PrestasiResponse>
    @POST("prestasi")
    suspend fun createPrestasi(@Header("Authorization") token: String, @Body request: PrestasiRequest): Response<PrestasiResponse>
    @PUT("prestasi/{id}")
    suspend fun updatePrestasi(@Header("Authorization") token: String, @Path("id") id: Int, @Body request: PrestasiRequest): Response<PrestasiResponse>
    @DELETE("prestasi/{id}")
    suspend fun deletePrestasi(@Header("Authorization") token: String, @Path("id") id: Int): Response<PrestasiResponse>
    @GET("prestasi/search")
    suspend fun searchPrestasi(@Header("Authorization") token: String, @Query("mahasiswa_id") userId: Int? = null, @Query("query") query: String, @Query("kategori") kategori: String? = null): Response<PrestasiResponse>
    @GET("prestasi/statistik")
    suspend fun getPrestasiStatistik(@Header("Authorization") token: String, @Query("mahasiswa_id") userId: Int): Response<PrestasiStatistikResponse>
    @GET("arsip")
    suspend fun getArsip(@Header("Authorization") token: String): Response<ArsipListResponse>
    @GET("arsip/{id}")
    suspend fun getArsipById(@Header("Authorization") token: String, @Path("id") arsipId: Int): Response<ArsipResponse>
    @POST("arsip")
    suspend fun createArsip(@Header("Authorization") token: String, @Body request: ArsipRequest): Response<ArsipResponse>
    @PUT("arsip/{id}")
    suspend fun updateArsip(@Header("Authorization") token: String, @Path("id") arsipId: Int, @Body request: ArsipRequest): Response<ArsipResponse>
    @DELETE("arsip/{id}")
    suspend fun deleteArsip(@Header("Authorization") token: String, @Path("id") arsipId: Int): Response<BaseResponse>
    @Multipart
    @POST("arsip")
    suspend fun createArsipWithFile(
        @Header("Authorization") token: String,
        @Part("kategori") kategori: RequestBody,
        @Part("judul") judul: RequestBody,
        @Part("deskripsi") deskripsi: RequestBody,
        @Part("tanggal") tanggal: RequestBody,
        @Part file: MultipartBody.Part
    ): Response<ArsipResponse>
    @Multipart
    @PUT("arsip/{id}")
    suspend fun updateArsipWithFile(
        @Header("Authorization") token: String,
        @Path("id") arsipId: Int,
        @Part("kategori") kategori: RequestBody,
        @Part("judul") judul: RequestBody,
        @Part("deskripsi") deskripsi: RequestBody,
        @Part("tanggal") tanggal: RequestBody,
        @Part file: MultipartBody.Part
    ): Response<ArsipResponse>
    @GET("dokumen")
    suspend fun getAllDokumen(): DokumenListResponse
    @GET("dokumen/{id}")
    suspend fun getDokumenById(@Path("id") id: Int): DokumenDetailResponse
    @Multipart
    @POST("dokumen")
    suspend fun createDokumen(
        @Part("judul") judul: RequestBody,
        @Part("kategori") kategori: RequestBody,
        @Part("deskripsi") deskripsi: RequestBody,
        @Part("tanggal") tanggal: RequestBody,
        @Part file: MultipartBody.Part
    ): DokumenDetailResponse
    @Multipart
    @PUT("dokumen/{id}")
    suspend fun updateDokumen(
        @Path("id") id: Int,
        @Part("judul") judul: RequestBody,
        @Part("kategori") kategori: RequestBody,
        @Part("deskripsi") deskripsi: RequestBody,
        @Part("tanggal") tanggal: RequestBody,
        @Part file: MultipartBody.Part?
    ): BaseResponse
    @DELETE("dokumen/{id}")
    suspend fun deleteDokumen(@Path("id") id: Int): BaseResponse
    @Multipart
    @POST("dokumen/{id}/attachments")
    suspend fun uploadAttachments(@Path("id") id: Int, @Part attachments: List<MultipartBody.Part>, @Part("descriptions") descriptions: RequestBody): AttachmentListResponse
    @GET("dokumen/{id}/attachments")
    suspend fun getAttachments(@Path("id") id: Int): AttachmentListResponse
    @DELETE("dokumen/attachments/{attachmentId}")
    suspend fun deleteAttachment(@Path("attachmentId") id: Int): BaseResponse
    @GET("mahasiswa/profil")
    suspend fun getMahasiswaProfile(@Header("Authorization") token: String): Response<MahasiswaProfileResponse>
    @Multipart
    @PUT("mahasiswa/profil")
    suspend fun updateMahasiswaProfile(
        @Header("Authorization") token: String,
        @Part("nama") nama: RequestBody?,
        @Part("angkatan") angkatan: RequestBody?,
        @Part file: MultipartBody.Part?
    ): Response<SimpleResponse>
    @Multipart
    @POST("file/upload")
    suspend fun uploadFile(@Header("Authorization") token: String, @Part file: MultipartBody.Part, @Part("type") type: RequestBody): Response<FileUploadResponse>
}