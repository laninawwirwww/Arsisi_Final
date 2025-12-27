package com.example.arsisi_frontend.data.local.entity
import androidx.room.Entity
import androidx.room.PrimaryKey
@Entity(tableName = "akademik_documents")
data class AkademikDocumentEntity(
    @PrimaryKey(autoGenerate = true)
    val dokumen_id: Int = 0,
    val mahasiswa_id: Int,
    val judul: String,
    val kategori: String,
    val deskripsi: String,
    val tanggal: String,
    val file_name: String,
    val file_size: String,
    val file_path: String,
    val attachments: List<AttachmentData>,
    val created_at: String,
    val updated_at: String? = null
)