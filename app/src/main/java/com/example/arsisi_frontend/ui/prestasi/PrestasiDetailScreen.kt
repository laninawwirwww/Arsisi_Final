package com.example.arsisi_frontend.ui.prestasi
import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.arsisi_frontend.data.model.Prestasi
import com.example.arsisi_frontend.data.model.UiState
import com.example.arsisi_frontend.ui.theme.*
import com.example.arsisi_frontend.utils.Constants
import com.example.arsisi_frontend.utils.DateUtils
import com.example.arsisi_frontend.utils.FileDownloader
import coil.compose.AsyncImage
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import coil.request.CachePolicy
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import java.io.File
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrestasiDetailScreen(
    prestasiId: Int,
    onNavigateBack: () -> Unit,
    onNavigateToEdit: (Int) -> Unit,
    viewModel: PrestasiViewModel = viewModel()
) {
    val prestasiDetailState by viewModel.prestasiDetailState.collectAsState()
    val operationState by viewModel.operationState.collectAsState()
    val context = LocalContext.current
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showSuccessDialog by remember { mutableStateOf(false) }
    var showImageDialog by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(prestasiId) {
        viewModel.loadPrestasiDetail(prestasiId)
    }
    LaunchedEffect(operationState) {
        when (operationState) {
            is UiState.Success -> {
                showSuccessDialog = true
                viewModel.resetOperationState()
            }
            is UiState.Error -> {
                viewModel.resetOperationState()
            }
            else -> {}
        }
    }
    when (prestasiDetailState) {
        is UiState.Loading -> {
            Dialog(onDismissRequest = onNavigateBack) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
        Box(
            modifier = Modifier
                            .fillMaxWidth()
                            .padding(64.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = Orange600)
                    }
                }
            }
                }
                is UiState.Success -> {
                    val prestasi = (prestasiDetailState as UiState.Success<Prestasi>).data
            PrestasiDetailDialog(
                        prestasi = prestasi,
                onDismiss = onNavigateBack,
                        onDownload = {
                            prestasi.filePath?.let { path ->
                                downloadFile(context, path, prestasi.nama)
                    } ?: run {
                        android.widget.Toast.makeText(
                            context,
                            "File tidak tersedia",
                            android.widget.Toast.LENGTH_SHORT
                        ).show()
                            }
                        },
                onEdit = {
                    onNavigateBack()
                    onNavigateToEdit(prestasi.id ?: 0)
                },
                        onDelete = { showDeleteDialog = true }
                    )
                }
                is UiState.Error -> {
            Dialog(onDismissRequest = onNavigateBack) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(64.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.Error,
                            contentDescription = "Error",
                            modifier = Modifier.size(64.dp),
                            tint = ErrorRed
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = (prestasiDetailState as UiState.Error).message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = { viewModel.loadPrestasiDetail(prestasiId) },
                            colors = ButtonDefaults.buttonColors(containerColor = Orange600)
                        ) {
                            Text("Coba Lagi")
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        TextButton(onClick = onNavigateBack) {
                            Text("Tutup")
                        }
                    }
                        }
                    }
                }
                else -> {}
    }
    if (showDeleteDialog) {
        DeleteConfirmationDialog(
            onConfirm = {
                viewModel.deletePrestasi(prestasiId)
                showDeleteDialog = false
            },
            onDismiss = { showDeleteDialog = false }
        )
    }
    if (showSuccessDialog) {
        SuccessDialog(
            message = "Arsip berhasil dihapus",
            onDismiss = {
                showSuccessDialog = false
                onNavigateBack()
            }
        )
    }
    showImageDialog?.let { imagePath ->
        ImageViewerDialog(
            imagePath = imagePath,
            onDismiss = { showImageDialog = null }
        )
    }
}
@Composable
private fun PrestasiDetailDialog(
    prestasi: Prestasi,
    onDismiss: () -> Unit,
    onDownload: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Transparent)
                .clickable { onDismiss() },
            contentAlignment = Alignment.Center
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth(0.95f)
                    .fillMaxHeight(0.9f)
                    .clickable(enabled = false) {},
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 12.dp)
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
                Box(
            modifier = Modifier
                .fillMaxWidth()
                        .background(Orange600)
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Text(
                        text = "Detail Arsip",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(Modifier.height(24.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                        .padding(horizontal = 20.dp)
            ) {
                Box(
                    modifier = Modifier
                            .size(120.dp)
                            .align(Alignment.CenterHorizontally)
                        .clip(CircleShape)
                            .background(Orange600.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = when (prestasi.jenis.uppercase()) {
                            "PRESTASI" -> Icons.Default.EmojiEvents
                                "SERTIFIKAT" -> Icons.Default.Badge
                            "ORGANISASI" -> Icons.Default.Groups
                            else -> Icons.Default.Description
                        },
                            contentDescription = null,
                            modifier = Modifier.size(70.dp),
                            tint = Orange600
                    )
                }
                    Spacer(Modifier.height(20.dp))
                Text(
                        text = prestasi.nama ?: "",
                        fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                        color = Color(0xFF1A1A1A),
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center
                )
                    Spacer(Modifier.height(8.dp))
                    if (!prestasi.filePath.isNullOrEmpty()) {
                        val fileType = if (isImageFile(prestasi.filePath)) {
                            prestasi.filePath.substringAfterLast(".").uppercase()
                        } else {
                            "PDF"
                        }
                        Row(
                            modifier = Modifier.align(Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = fileType,
                                fontSize = 12.sp,
                                color = Color(0xFF9E9E9E)
                            )
                            Text(
                                text = "•",
                                fontSize = 12.sp,
                                color = Color(0xFF9E9E9E)
                            )
                Text(
                                text = prestasi.fileSize ?: "2.4 MB",
                                fontSize = 12.sp,
                                color = Color(0xFF9E9E9E)
                )
            }
        }
                    Spacer(Modifier.height(20.dp))
                    Text(
                        text = "Kategori",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF1A1A1A),
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                    Spacer(Modifier.height(8.dp))
                    Box(
            modifier = Modifier
                            .align(Alignment.Start)
                            .background(
                                color = Orange600,
                                shape = RoundedCornerShape(8.dp)
                            )
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = prestasi.jenis.uppercase(),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White
                        )
                    }
                    Spacer(Modifier.height(20.dp))
                    Text(
                        text = "Tanggal Arsip",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF1A1A1A),
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = com.example.arsisi_frontend.utils.DateUtils.formatDateIndonesian(prestasi.tanggal),
                        fontSize = 14.sp,
                        color = Color(0xFF666666),
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                    Spacer(Modifier.height(20.dp))
                    Text(
                        text = "Deskripsi",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF1A1A1A),
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = prestasi.deskripsi ?: "",
                        fontSize = 14.sp,
                        color = Color(0xFF666666),
                        lineHeight = 22.sp,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                    if (!prestasi.filePath.isNullOrEmpty() && isImageFile(prestasi.filePath)) {
                        Spacer(Modifier.height(20.dp))
                        Text(
                            text = "Preview File",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF1A1A1A),
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                        Spacer(Modifier.height(8.dp))
                        val baseUrl = "http://10.0.2.2:5000"
                        val normalizedPath = prestasi.filePath.trim().let { path ->
                            when {
                                path.startsWith("http://") || path.startsWith("https://") -> path
                                path.startsWith("/") -> path
                                else -> "/$path"
                            }
                        }.replace("\\", "/")
                        val imageUrl = when {
                            normalizedPath.startsWith("http://") || normalizedPath.startsWith("https://") -> {
                                normalizedPath
                            }
                            else -> {
                                "$baseUrl$normalizedPath"
                            }
                        }
                        android.util.Log.d("PrestasiDetail", "=================================")
                        android.util.Log.d("PrestasiDetail", "🖼️ IMAGE URL BUILDING")
                        android.util.Log.d("PrestasiDetail", "Original filePath: ${prestasi.filePath}")
                        android.util.Log.d("PrestasiDetail", "Normalized path: $normalizedPath")
                        android.util.Log.d("PrestasiDetail", "Final imageUrl: $imageUrl")
                        android.util.Log.d("PrestasiDetail", "=================================")
                        var showImageViewer by remember { mutableStateOf(false) }
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp)
                                .clickable { showImageViewer = true },
                            shape = RoundedCornerShape(12.dp),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                        ) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                val context = LocalContext.current
                                SubcomposeAsyncImage(
                                    model = ImageRequest.Builder(context)
                                        .data(imageUrl)
                                        .crossfade(true)
                                        .diskCachePolicy(CachePolicy.ENABLED)
                                        .memoryCachePolicy(CachePolicy.ENABLED)
                                        .networkCachePolicy(CachePolicy.ENABLED)
                                        .allowHardware(false)
                                        .listener(
                                            onStart = {
                                                android.util.Log.d("PrestasiDetail", "📥 Loading image from: $imageUrl")
                                            },
                                            onSuccess = { _, _ ->
                                                android.util.Log.d("PrestasiDetail", "✅ Image loaded successfully from: $imageUrl")
                                            },
                                            onError = { _, result ->
                                                android.util.Log.e("PrestasiDetail", "❌ Image load FAILED")
                                                android.util.Log.e("PrestasiDetail", "URL: $imageUrl")
                                                android.util.Log.e("PrestasiDetail", "Error: ${result.throwable.message}")
                                                android.util.Log.e("PrestasiDetail", "Error type: ${result.throwable::class.simpleName}")
                                                result.throwable.printStackTrace()
                                            }
                                        )
                                        .build(),
                                    contentDescription = "Preview ${prestasi.nama}",
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Fit,
                                    loading = {
                                        Box(
                                            modifier = Modifier.fillMaxSize(),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            CircularProgressIndicator(
                                                color = Orange600,
                                                modifier = Modifier.size(40.dp)
                                            )
                                        }
                                    },
                                    error = {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(
                                                    color = Orange600.copy(alpha = 0.05f),
                                                    shape = RoundedCornerShape(12.dp)
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                modifier = Modifier.padding(24.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(80.dp)
                                                        .background(
                                                            Orange600.copy(alpha = 0.1f),
                                                            CircleShape
                                                        ),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Description,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(40.dp),
                                                        tint = Orange600
                                                    )
                                                }
                                                Spacer(modifier = Modifier.height(16.dp))
                                                Text(
                                                    text = "File Terupload",
                                                    fontSize = 14.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = Color(0xFF1A1A1A)
                                                )
                                                Spacer(modifier = Modifier.height(8.dp))
                                                Text(
                                                    text = "Gagal memuat preview gambar.\nPastikan server berjalan dan file tersedia.",
                                                    fontSize = 11.sp,
                                                    color = Color(0xFF9E9E9E),
                                                    textAlign = TextAlign.Center,
                                                    lineHeight = 16.sp
                                                )
                                                Spacer(modifier = Modifier.height(12.dp))
                                                val downloadContext = LocalContext.current
                                                Button(
                                                    onClick = {
                                                        prestasi.filePath?.let { path ->
                                                            downloadFile(downloadContext, path, prestasi.nama)
                                                        }
                                                    },
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = Orange600
                                                    ),
                                                    modifier = Modifier.height(36.dp),
                                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Download,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(8.dp))
                                                    Text(
                                                        text = "Unduh File",
                                                        fontSize = 12.sp
                                                    )
                                                }
                                            }
                                        }
                                    }
                                )
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(8.dp)
                                        .background(
                                            color = Color.Black.copy(alpha = 0.6f),
                                            shape = RoundedCornerShape(8.dp)
                                        )
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ZoomIn,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = "Tap untuk perbesar",
                                            fontSize = 11.sp,
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                        }
                        if (showImageViewer) {
                            ImageViewerDialog(
                                imagePath = prestasi.filePath,
                                onDismiss = { showImageViewer = false }
                            )
                        }
                    }
                }
                Spacer(Modifier.height(24.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
                    val hasFile = !prestasi.filePath.isNullOrEmpty()
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(60.dp)
                            .background(
                                color = if (hasFile) Color(0xFF4CAF50) else Color(0xFFE0E0E0),
                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable(enabled = hasFile) {
                                if (hasFile) {
                                    onDownload()
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(vertical = 6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Download,
                    contentDescription = "Download",
                                tint = if (hasFile) Color.White else Color(0xFF9E9E9E),
                                modifier = Modifier.size(22.dp)
                )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Unduh",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (hasFile) Color.White else Color(0xFF9E9E9E)
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(60.dp)
                            .background(
                                color = Color.White,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .border(
                                width = 1.5.dp,
                                color = Color(0xFFE0E0E0),
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable { onEdit() },
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(vertical = 6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = "Edit",
                                tint = Color(0xFF757575),
                                modifier = Modifier.size(22.dp)
                )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Edit",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF757575)
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(60.dp)
                            .background(
                                color = Color.White,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .border(
                                width = 1.5.dp,
                                color = ErrorRed,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable { onDelete() },
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(vertical = 6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Delete",
                                tint = ErrorRed,
                                modifier = Modifier.size(22.dp)
                )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Hapus",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = ErrorRed
                            )
                        }
            }
        }
        Spacer(modifier = Modifier.height(24.dp))
            }
            }
        }
    }
}
@Composable
private fun DetailRow(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color = TextPrimary,
    showBadge: Boolean = false
) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = TextPrimary
        )
        Spacer(modifier = Modifier.height(8.dp))
        if (showBadge) {
            Surface(
                color = valueColor,
                shape = RoundedCornerShape(6.dp)
            ) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextWhite,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        } else {
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                color = valueColor,
                fontWeight = FontWeight.Medium
            )
        }
    }
}
@Composable
fun DeleteConfirmationDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Default.Delete,
                contentDescription = "Delete",
                tint = ErrorRed,
                modifier = Modifier.size(64.dp)
            )
        },
        title = {
            Text(
                text = "Apakah Anda yakin ingin menghapus arsip ini?",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        },
        text = {
            Text(
                text = "Arsip yang dihapus tidak dapat dikembalikan",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = ErrorRed),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("YAKIN", color = Color.White)
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = Color(0xFF757575)
                )
            ) {
                Text("BATAL")
            }
        },
        containerColor = Color.White,
        shape = RoundedCornerShape(16.dp)
    )
}
@Composable
fun SuccessDialog(
    message: String,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = SurfaceWhite)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = "Success",
                    tint = SuccessGreen,
                    modifier = Modifier.size(64.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Berhasil",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(24.dp))
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Orange600)
                ) {
                    Text("OK")
                }
            }
        }
    }
}
private fun isImageFile(filePath: String): Boolean {
    val extension = filePath.substringAfterLast(".", "").lowercase()
    return extension in listOf("jpg", "jpeg", "png", "gif", "webp", "bmp")
}
private fun downloadFile(context: Context, filePath: String, fileName: String?) {
    try {
        val baseUrl = "http://10.0.2.2:5000"
        val normalizedPath = filePath.replace("\\", "/").let { path ->
            when {
                path.startsWith("http://") || path.startsWith("https://") -> path
                path.startsWith("/") -> path
                else -> "/$path"
            }
        }
        val fileUrl = when {
            normalizedPath.startsWith("http://") || normalizedPath.startsWith("https://") -> normalizedPath
            else -> "$baseUrl$normalizedPath"
        }
        android.util.Log.d("PrestasiDownload", "=================================")
        android.util.Log.d("PrestasiDownload", "📥 Starting download")
        android.util.Log.d("PrestasiDownload", "Original path: $filePath")
        android.util.Log.d("PrestasiDownload", "Normalized path: $normalizedPath")
        android.util.Log.d("PrestasiDownload", "Final URL: $fileUrl")
        android.util.Log.d("PrestasiDownload", "=================================")
        val extension = filePath.substringAfterLast(".", "").takeIf { it.isNotEmpty() && it.length <= 5 } ?: "file"
        val baseName = fileName?.replace(Regex("[^a-zA-Z0-9._\\- ]"), "_")
            ?: filePath.substringAfterLast("/").substringBeforeLast(".").takeIf { it.isNotEmpty() }
            ?: "arsip_${System.currentTimeMillis()}"
        val actualFileName = if (baseName.contains(".")) baseName else "$baseName.$extension"
        android.util.Log.d("PrestasiDownload", "Save as: $actualFileName")
        val downloadManager = context.getSystemService(Context.DOWNLOAD_SERVICE) as android.app.DownloadManager
        val request = android.app.DownloadManager.Request(android.net.Uri.parse(fileUrl)).apply {
            setTitle("📥 Mengunduh: $baseName")
            setDescription("Arsip dari ArsiSI")
            setNotificationVisibility(android.app.DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            setDestinationInExternalPublicDir(android.os.Environment.DIRECTORY_DOWNLOADS, "ArsiSI/$actualFileName")
            setAllowedOverMetered(true)
            setAllowedOverRoaming(true)
            val mimeType = when (extension.lowercase()) {
                "pdf" -> "application/pdf"
                "jpg", "jpeg" -> "image/jpeg"
                "png" -> "image/png"
                "gif" -> "image/gif"
                "webp" -> "image/webp"
                "doc" -> "application/msword"
                "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
                "xls" -> "application/vnd.ms-excel"
                "xlsx" -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                else -> "application/octet-stream"
            }
            setMimeType(mimeType)
        }
        val downloadId = downloadManager.enqueue(request)
        android.util.Log.d("PrestasiDownload", "✅ Download started with ID: $downloadId")
        android.widget.Toast.makeText(
            context,
            "📥 Mengunduh file... Lihat notifikasi di atas.",
            android.widget.Toast.LENGTH_SHORT
        ).show()
    } catch (e: Exception) {
        android.util.Log.e("PrestasiDownload", "❌ Download error: ${e.message}", e)
        android.widget.Toast.makeText(
            context,
            "Gagal mengunduh file: ${e.message}",
            android.widget.Toast.LENGTH_LONG
        ).show()
    }
}
@Composable
fun ImageViewerDialog(
    imagePath: String,
    onDismiss: () -> Unit
) {
    val baseUrl = "http://10.0.2.2:5000"
    val normalizedPath = imagePath.replace("\\", "/").let { path ->
        when {
            path.startsWith("http://") || path.startsWith("https://") -> path
            path.startsWith("/") -> path
            else -> "/$path"
        }
    }
    val imageUrl = when {
        normalizedPath.startsWith("http://") || normalizedPath.startsWith("https://") -> normalizedPath
        else -> "$baseUrl$normalizedPath"
    }
    android.util.Log.d("ImageViewer", "Original path: $imagePath, Final URL: $imageUrl")
    var scale by remember { mutableStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    val transformableState = rememberTransformableState { zoomChange, panChange, rotationChange ->
        scale = (scale * zoomChange).coerceIn(1f, 5f)
        offset += panChange
    }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.9f))
                .clickable { onDismiss() },
            contentAlignment = Alignment.Center
        ) {
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(16.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Tutup",
                    tint = Color.White,
                    modifier = Modifier.size(32.dp)
                )
            }
            val context = LocalContext.current
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer(
                        scaleX = scale,
                        scaleY = scale,
                        translationX = offset.x,
                        translationY = offset.y
                    )
                    .transformable(state = transformableState),
                contentAlignment = Alignment.Center
            ) {
                SubcomposeAsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(imageUrl)
                        .crossfade(true)
                        .diskCachePolicy(CachePolicy.ENABLED)
                        .memoryCachePolicy(CachePolicy.ENABLED)
                        .networkCachePolicy(CachePolicy.ENABLED)
                        .listener(
                            onStart = {
                                android.util.Log.d("ImageViewer", "Loading image: $imageUrl")
                            },
                            onSuccess = { _, _ ->
                                android.util.Log.d("ImageViewer", "Image loaded successfully")
                            },
                            onError = { _, result ->
                                android.util.Log.e("ImageViewer", "Image load error: ${result.throwable.message}")
                            }
                        )
                        .build(),
                    contentDescription = "Gambar arsip",
                    modifier = Modifier
                        .fillMaxWidth(0.95f)
                        .fillMaxHeight(0.8f),
                    contentScale = ContentScale.Fit,
                    loading = {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(
                                color = Orange600,
                                modifier = Modifier.size(48.dp)
                            )
                        }
                    },
                    error = {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color(0xFF333333)),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Default.BrokenImage,
                                    contentDescription = "Gambar tidak dapat dimuat",
                                    modifier = Modifier.size(64.dp),
                                    tint = Color.White.copy(alpha = 0.7f)
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                Text(
                                    text = "Gambar tidak dapat dimuat",
                                    fontSize = 14.sp,
                                    color = Color.White.copy(alpha = 0.7f)
                                )
                            }
                        }
                    }
                )
            }
            Text(
                text = "Pinch untuk zoom • Tap untuk tutup",
                color = Color.White.copy(alpha = 0.7f),
                fontSize = 12.sp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 32.dp)
            )
        }
    }
}