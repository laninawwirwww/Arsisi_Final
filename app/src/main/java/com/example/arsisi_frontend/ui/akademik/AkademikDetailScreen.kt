package com.example.arsisi_frontend.ui.akademik
import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.arsisi_frontend.ui.theme.Orange600
import com.example.arsisi_frontend.ui.theme.Orange100
import com.example.arsisi_frontend.ui.theme.TextPrimary
import com.example.arsisi_frontend.ui.theme.TextSecondary
import com.example.arsisi_frontend.ui.theme.Error
import com.example.arsisi_frontend.ui.theme.Black
import com.example.arsisi_frontend.ui.theme.White
import androidx.compose.ui.window.Dialog
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.InputStream
import java.text.SimpleDateFormat
import java.util.Locale
private fun formatDate(dateString: String?): String {
    if (dateString.isNullOrEmpty()) return ""
    return try {
        val inputFormat = if (dateString.contains("T")) {
            SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.getDefault())
        } else {
            SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).apply {
                timeZone = java.util.TimeZone.getTimeZone("UTC")
            }
        }
        val date = inputFormat.parse(dateString.split(".")[0])
        val outputFormat = SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).apply {
            if (!dateString.contains("T")) {
                timeZone = java.util.TimeZone.getTimeZone("UTC")
            }
        }
        outputFormat.format(date ?: return dateString)
    } catch (e: Exception) {
        dateString
    }
}
private val ActionBgColor = Color(0xFFFFF1F1)
private val LightGrayBg = Color(0xFFF9F9F9)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AkademikDetailScreen(
    documentId: Int,
    viewModel: AkademikViewModel,
    onBackClick: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteSuccess: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val document by viewModel.currentDocument
    var showDeleteDialog by remember { mutableStateOf(false) }
    var isDownloading by remember { mutableStateOf(false) }
    var showImagePreview by remember { mutableStateOf(false) }
    var previewImageUrl by remember { mutableStateOf("") }
    LaunchedEffect(documentId) {
        viewModel.loadDocumentById(documentId)
    }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {  }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ActivityCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
    val currentDoc = document
    if (currentDoc == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Dokumen tidak ditemukan")
        }
        return
    }
    fun getFileUrl(filePath: String): String {
        if (filePath.startsWith("http://") || filePath.startsWith("https://")) {
            return filePath
        }
        val baseUrl = "http://10.0.2.2:5000"
        return "$baseUrl/$filePath"
    }
    fun openFile(uriString: String) {
        if (uriString.isEmpty()) {
            Toast.makeText(context, "File tidak valid / rusak", Toast.LENGTH_SHORT).show()
            return
        }
        val fileUrl = getFileUrl(uriString)
        val extension = uriString.substringAfterLast('.', "").lowercase()
        if (extension in listOf("jpg", "jpeg", "png", "gif", "webp", "bmp")) {
            previewImageUrl = fileUrl
            showImagePreview = true
        } else {
            try {
                val intent = Intent(Intent.ACTION_VIEW).apply {
                    data = Uri.parse(fileUrl)
                    flags = Intent.FLAG_GRANT_READ_URI_PERMISSION
                }
                context.startActivity(intent)
            } catch (e: Exception) {
                Toast.makeText(context, "Tidak ada aplikasi untuk membuka file ini", Toast.LENGTH_SHORT).show()
            }
        }
    }
    fun downloadFile(uriString: String, fileName: String) {
        if (uriString.isEmpty()) {
            Toast.makeText(context, "File sumber tidak ditemukan", Toast.LENGTH_SHORT).show()
            return
        }
        isDownloading = true
        Toast.makeText(context, "Mengunduh...", Toast.LENGTH_SHORT).show()
        scope.launch {
            val fileUrl = getFileUrl(uriString)
            val downloadedUri = withContext(Dispatchers.IO) {
                saveToDownloads(context, fileUrl, fileName)
            }
            isDownloading = false
            if (downloadedUri != null) {
                showDownloadNotification(context, fileName, downloadedUri)
                Toast.makeText(context, "Berhasil disimpan di folder Download", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, "Gagal menyimpan file", Toast.LENGTH_SHORT).show()
            }
        }
    }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Detail Dokumen", color = White, fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) { Icon(Icons.Default.ArrowBack, "Kembali", tint = White) }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Orange600)
            )
        },
        bottomBar = {
            BottomActionButtons(onEdit = onEditClick, onDelete = { showDeleteDialog = true })
        },
        containerColor = White
    ) { innerPadding ->
        Column(
            modifier = Modifier.padding(innerPadding).verticalScroll(rememberScrollState())
        ) {
            HeaderImageSection(category = currentDoc.kategori)
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                MainInfoSection(
                    title = currentDoc.judul,
                    date = "Ditambahkan pada ${formatDate(currentDoc.tanggal)}",
                    updatedAt = if (currentDoc.updated_at != null) "Diupdate pada ${formatDate(currentDoc.updated_at)}" else null
                )
                DescriptionSection(description = currentDoc.deskripsi)
                Column {
                    SectionTitle(icon = Icons.Default.Description, title = "File Utama")
                    Spacer(Modifier.height(8.dp))
                    FileItem(
                        fileName = currentDoc.file_name,
                        fileSize = currentDoc.file_size,
                        isMain = true,
                        onClick = { openFile(currentDoc.file_path) },
                        onDownloadClick = { downloadFile(currentDoc.file_path, currentDoc.file_name) }
                    )
                }
                DocumentActionButtons(
                    onViewClick = { openFile(currentDoc.file_path) },
                    onDownloadClick = { downloadFile(currentDoc.file_path, currentDoc.file_name) },
                    isDownloading = isDownloading
                )
                if (currentDoc.attachments.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SectionTitle(icon = Icons.Default.AttachFile, title = "File Pendukung")
                        currentDoc.attachments.forEach { attachment ->
                            FileItem(
                                fileName = if (!attachment.description.isNullOrEmpty()) attachment.description!! else attachment.file_name,
                                fileSize = attachment.file_size,
                                isMain = false,
                                onClick = { openFile(attachment.file_path) },
                                onDownloadClick = { downloadFile(attachment.file_path, attachment.file_name) },
                                subtitle = if (!attachment.description.isNullOrEmpty()) attachment.file_name else null
                            )
                        }
                    }
                }
            }
        }
    }
    if (showDeleteDialog) {
        com.example.arsisi_frontend.ui.akademik.ConfirmationDialog(
            title = "Hapus Dokumen?",
            message = "Yakin hapus '${currentDoc.judul}'?",
            confirmText = "HAPUS",
            isDeleteType = true,
            onDismiss = { showDeleteDialog = false },
            onConfirm = {
                viewModel.deleteDocument(documentId)
                showDeleteDialog = false
                onDeleteSuccess()
            }
        )
    }
    if (showImagePreview && previewImageUrl.isNotEmpty()) {
        Dialog(onDismissRequest = { showImagePreview = false }) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.9f))
                    .clickable { showImagePreview = false },
                contentAlignment = Alignment.Center
            ) {
                IconButton(
                    onClick = { showImagePreview = false },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(16.dp)
                ) {
                    Icon(
                        Icons.Default.Close,
                        contentDescription = "Tutup",
                        tint = Color.White,
                        modifier = Modifier.size(32.dp)
                    )
                }
                var scale by remember { mutableFloatStateOf(1f) }
                var offsetX by remember { mutableFloatStateOf(0f) }
                var offsetY by remember { mutableFloatStateOf(0f) }
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(previewImageUrl)
                        .crossfade(true)
                        .build(),
                    contentDescription = "Preview",
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer(
                            scaleX = scale,
                            scaleY = scale,
                            translationX = offsetX,
                            translationY = offsetY
                        )
                        .pointerInput(Unit) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                scale = (scale * zoom).coerceIn(1f, 5f)
                                if (scale > 1f) {
                                    offsetX += pan.x
                                    offsetY += pan.y
                                } else {
                                    offsetX = 0f
                                    offsetY = 0f
                                }
                            }
                        },
                    contentScale = ContentScale.Fit
                )
                var isLoading by remember { mutableStateOf(true) }
                if (isLoading) {
                    CircularProgressIndicator(
                        color = Orange600,
                        modifier = Modifier.size(48.dp)
                    )
                }
                Button(
                    onClick = {
                        downloadFile(previewImageUrl, currentDoc.file_name)
                        showImagePreview = false
                    },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(24.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Orange600)
                ) {
                    Icon(Icons.Default.Download, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Unduh Gambar")
                }
            }
        }
    }
}
private fun saveToDownloads(context: Context, sourceUrl: String, fileName: String): Uri? {
    return try {
        val resolver = context.contentResolver
        val mimeType = when (fileName.substringAfterLast('.', "").lowercase()) {
            "jpg", "jpeg" -> "image/jpeg"
            "png" -> "image/png"
            "pdf" -> "application/pdf"
            "doc" -> "application/msword"
            "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
            else -> "application/octet-stream"
        }
        val contentValues = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
            put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
            }
        }
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Downloads.EXTERNAL_CONTENT_URI
        } else {
            MediaStore.Files.getContentUri("external")
        }
        val destinationUri = resolver.insert(collection, contentValues) ?: return null
        if (sourceUrl.startsWith("http://") || sourceUrl.startsWith("https://")) {
            val client = okhttp3.OkHttpClient()
            val request = okhttp3.Request.Builder().url(sourceUrl).build()
            val response = client.newCall(request).execute()
            if (!response.isSuccessful) return null
            response.body?.byteStream()?.use { input ->
                resolver.openOutputStream(destinationUri)?.use { output ->
                    input.copyTo(output)
                }
            }
        } else {
            val sourceUri = Uri.parse(sourceUrl)
            resolver.openInputStream(sourceUri)?.use { input ->
                resolver.openOutputStream(destinationUri)?.use { output ->
                    input.copyTo(output)
                }
            }
        }
        destinationUri
    } catch (e: Exception) {
        e.printStackTrace()
        null
    }
}
private fun showDownloadNotification(context: Context, fileName: String, fileUri: Uri) {
    val channelId = "download_channel"
    val notificationId = System.currentTimeMillis().toInt()
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val name = "Unduhan Dokumen"
        val descriptionText = "Notifikasi saat dokumen berhasil diunduh"
        val importance = NotificationManager.IMPORTANCE_DEFAULT
        val channel = NotificationChannel(channelId, name, importance).apply {
            description = descriptionText
        }
        val notificationManager: NotificationManager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.createNotificationChannel(channel)
    }
    val openFileIntent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(fileUri, context.contentResolver.getType(fileUri))
        flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK
    }
    val pendingIntent = PendingIntent.getActivity(
        context,
        notificationId,
        openFileIntent,
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    )
    val builder = NotificationCompat.Builder(context, channelId)
        .setSmallIcon(android.R.drawable.stat_sys_download_done)
        .setContentTitle("Unduhan Selesai")
        .setContentText("$fileName berhasil disimpan.")
        .setStyle(NotificationCompat.BigTextStyle()
            .bigText("$fileName berhasil disimpan.\n\nTap untuk membuka file."))
        .setPriority(NotificationCompat.PRIORITY_DEFAULT)
        .setAutoCancel(true)
        .setContentIntent(pendingIntent)
    if (ActivityCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) {
        NotificationManagerCompat.from(context).notify(notificationId, builder.build())
    } else {
    }
}
@Composable
fun HeaderImageSection(category: String) {
    val (backgroundColor, mainIcon, secondaryIcon, iconColor) = when (category.lowercase()) {
        "administrasi" -> Quadruple(
            Color(0xFFE3F2FD),
            Icons.Default.Folder,
            Icons.Default.Description,
            Color(0xFF1976D2)
        )
        "akademik" -> Quadruple(
            Orange100,
            Icons.Default.School,
            Icons.Default.MenuBook,
            Orange600
        )
        "laporan" -> Quadruple(
            Color(0xFFE8F5E9),
            Icons.Default.Assessment,
            Icons.Default.BarChart,
            Color(0xFF388E3C)
        )
        else -> Quadruple(
            Color(0xFFF5F5F5),
            Icons.Default.Description,
            Icons.Default.FolderOpen,
            Color(0xFF616161)
        )
    }
    Box(modifier = Modifier.fillMaxWidth().height(220.dp)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(backgroundColor)
        )
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .size(120.dp)
                .background(
                    color = iconColor.copy(alpha = 0.1f),
                    shape = androidx.compose.foundation.shape.CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                mainIcon,
                contentDescription = null,
                tint = iconColor,
                modifier = Modifier.size(60.dp)
            )
        }
        Icon(
            secondaryIcon,
            contentDescription = null,
            tint = iconColor.copy(alpha = 0.3f),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(20.dp)
                .size(40.dp)
        )
        Surface(
            color = White,
            shape = RoundedCornerShape(topEnd = 24.dp, bottomEnd = 0.dp),
            modifier = Modifier.align(Alignment.BottomStart),
            shadowElevation = 4.dp
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    mainIcon,
                    contentDescription = null,
                    tint = iconColor,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    category,
                    color = Color.Black,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            }
        }
    }
}
private data class Quadruple<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D
)
@Composable
fun MainInfoSection(title: String, date: String, updatedAt: String? = null) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Default.CalendarToday,
                    null,
                    tint = Color.Gray,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    date,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.Gray
                )
            }
            if (updatedAt != null) {
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.Edit,
                        null,
                        tint = Color.Gray,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "Diupdate pada $updatedAt",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.Gray,
                        fontSize = 12.sp
                    )
                }
            }
        }
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Error.copy(alpha = 0.1f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Default.Description,
                "PDF",
                tint = Error,
                modifier = Modifier.size(28.dp)
            )
        }
    }
}
@Composable
fun DescriptionSection(description: String) {
    Column {
        SectionTitle(icon = Icons.Default.Info, title = "Deskripsi")
        Spacer(Modifier.height(8.dp))
        Text(text = description, style = MaterialTheme.typography.bodyMedium, color = Color(0xFF4A4A4A), lineHeight = 22.sp)
    }
}
@Composable
fun DocumentActionButtons(
    onViewClick: () -> Unit,
    onDownloadClick: () -> Unit,
    isDownloading: Boolean = false
) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedButton(
            onClick = onViewClick,
            modifier = Modifier.weight(1f).height(48.dp),
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = Orange600),
            border = androidx.compose.foundation.BorderStroke(1.5.dp, Orange600)
        ) {
            Icon(Icons.Outlined.Visibility, null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Lihat", fontWeight = FontWeight.SemiBold)
        }
        Button(
            onClick = onDownloadClick,
            modifier = Modifier.weight(1f).height(48.dp),
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Orange600),
            enabled = !isDownloading
        ) {
            if (isDownloading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    color = White
                )
            } else {
                Icon(Icons.Default.Download, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Unduh", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
@Composable
fun FileItem(
    fileName: String,
    fileSize: String,
    isMain: Boolean,
    onClick: () -> Unit,
    onDownloadClick: () -> Unit,
    subtitle: String? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (isMain) Color(0xFFFFF8F3) else LightGrayBg)
            .clickable { onClick() }
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            Icons.Default.Description,
            null,
            tint = if(isMain) Orange600 else Color.Gray,
            modifier = Modifier.size(32.dp)
        )
        Spacer(Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                fileName,
                fontWeight = FontWeight.Medium,
                fontSize = 14.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle != null) {
                Text(
                    subtitle,
                    fontSize = 11.sp,
                    color = Color.Gray,
                    fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                "$fileSize • ${if(isMain) "File Utama" else "Lampiran"}",
                color = Color.Gray,
                fontSize = 12.sp
            )
        }
        if (!isMain) {
            IconButton(onClick = onDownloadClick) {
                Icon(Icons.Default.DownloadForOffline, "Download", tint = Color.Gray)
            }
        }
    }
}
@Composable
fun BottomActionButtons(onEdit: () -> Unit, onDelete: () -> Unit) {
    Surface(shadowElevation = 20.dp, color = White, shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)) {
        Row(modifier = Modifier.padding(20.dp).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            OutlinedButton(onClick = onEdit, modifier = Modifier.weight(1f).height(50.dp), shape = RoundedCornerShape(12.dp), colors = ButtonDefaults.outlinedButtonColors(contentColor = Black), border = androidx.compose.foundation.BorderStroke(1.dp, Color.LightGray)) {
                Icon(Icons.Outlined.Edit, null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text("Edit")
            }
            Button(onClick = onDelete, modifier = Modifier.weight(1f).height(50.dp), shape = RoundedCornerShape(12.dp), colors = ButtonDefaults.buttonColors(containerColor = Error.copy(alpha = 0.1f), contentColor = Error), elevation = ButtonDefaults.buttonElevation(0.dp)) {
                Icon(Icons.Outlined.Delete, null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text("Hapus")
            }
        }
    }
}
@Composable
fun SectionTitle(icon: ImageVector, title: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = Orange600, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(8.dp)); Text(title, fontWeight = FontWeight.Bold, color = Black, fontSize = 16.sp)
    }
}