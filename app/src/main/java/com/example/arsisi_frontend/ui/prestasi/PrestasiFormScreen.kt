package com.example.arsisi_frontend.ui.prestasi
import android.Manifest
import android.app.DatePickerDialog
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.arsisi_frontend.data.model.UiState
import com.example.arsisi_frontend.ui.theme.Orange600
import com.example.arsisi_frontend.ui.theme.Error
import java.util.Calendar
import java.util.Locale
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.material3.TextFieldDefaults
import com.example.arsisi_frontend.R
import com.example.arsisi_frontend.utils.DateUtils
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrestasiFormScreen(
    viewModel: PrestasiViewModel,
    prestasiId: Int? = null,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val calendar = remember { Calendar.getInstance(Locale("id", "ID")) }
    var kategori by remember { mutableStateOf("Prestasi") }
    var judul by remember { mutableStateOf("") }
    var tanggal by remember { mutableStateOf("") }
    var deskripsi by remember { mutableStateOf("") }
    var selectedFileUri by remember { mutableStateOf<Uri?>(null) }
    var showKategoriMenu by remember { mutableStateOf(false) }
    var showSuccessDialog by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val operationState by viewModel.operationState.collectAsStateWithLifecycle()
    val prestasiDetailState by viewModel.prestasiDetailState.collectAsStateWithLifecycle()
    val isEditMode = prestasiId != null
    LaunchedEffect(prestasiId) {
        if (prestasiId != null && prestasiId != -1) {
            viewModel.loadPrestasiDetail(prestasiId)
        }
    }
    LaunchedEffect(prestasiDetailState) {
        if (prestasiDetailState is UiState.Success<*>) {
            val prestasi = (prestasiDetailState as UiState.Success<com.example.arsisi_frontend.data.model.Prestasi>).data
            kategori = when {
                prestasi.jenis.uppercase().contains("PRESTASI") -> "Prestasi"
                prestasi.jenis.uppercase().contains("SERTIFIKAT") -> "Sertifikat"
                prestasi.jenis.uppercase().contains("ORGANISASI") -> "Organisasi"
                else -> prestasi.jenis.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
            }
            judul = prestasi.nama ?: ""
            tanggal = prestasi.tanggal ?: ""
            deskripsi = prestasi.deskripsi ?: ""
        }
    }
    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        selectedFileUri = uri
    }
    var cameraImageUri by remember { mutableStateOf<Uri?>(null) }
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success && cameraImageUri != null) {
            selectedFileUri = cameraImageUri
        }
    }
    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) {
            val imageUri = android.net.Uri.fromFile(
                java.io.File(context.cacheDir, "camera_photo_${System.currentTimeMillis()}.jpg")
            )
            cameraImageUri = imageUri
            cameraLauncher.launch(imageUri)
        } else {
            errorMessage = "Izin kamera diperlukan untuk mengambil foto"
        }
    }
    fun takePicture() {
        when {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED -> {
                val imageUri = android.net.Uri.fromFile(
                    java.io.File(context.cacheDir, "camera_photo_${System.currentTimeMillis()}.jpg")
                )
                cameraImageUri = imageUri
                cameraLauncher.launch(imageUri)
            }
            else -> {
                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
            }
        }
    }
    fun openDatePicker() {
        val year = calendar.get(Calendar.YEAR)
        val month = calendar.get(Calendar.MONTH)
        val day = calendar.get(Calendar.DAY_OF_MONTH)
        val initialYear = if (tanggal.isNotEmpty()) {
            try {
                tanggal.split("-")[0].toInt()
            } catch (e: Exception) {
                year
            }
        } else year
        val initialMonth = if (tanggal.isNotEmpty()) {
            try {
                tanggal.split("-")[1].toInt() - 1
            } catch (e: Exception) {
                month
            }
        } else month
        val initialDay = if (tanggal.isNotEmpty()) {
            try {
                tanggal.split("-")[2].toInt()
            } catch (e: Exception) {
                day
            }
        } else day
        val datePickerDialog = DatePickerDialog(
            context,
            R.style.OrangeDatePickerDialogTheme,
            { _, y, m, d ->
                val monthDisplay = (m + 1).toString().padStart(2, '0')
                val dayDisplay = d.toString().padStart(2, '0')
                tanggal = "$y-$monthDisplay-$dayDisplay"
            },
            initialYear, initialMonth, initialDay
        )
        datePickerDialog.show()
    }
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (isEditMode) "Edit Arsip" else "Tambah Arsip",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Orange600),
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, "Kembali", tint = Color.White)
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(Color(0xFFF5F5F5))
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    Column {
                        Text(
                            text = "Kategori",
                            fontSize = 14.sp,
                            color = Color.Black,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                        ExposedDropdownMenuBox(
                            expanded = showKategoriMenu,
                            onExpandedChange = { showKategoriMenu = !showKategoriMenu }
                        ) {
                            OutlinedTextField(
                                value = kategori,
                                onValueChange = {},
                                readOnly = true,
                                modifier = Modifier.menuAnchor().fillMaxWidth(),
                                trailingIcon = {
                                    ExposedDropdownMenuDefaults.TrailingIcon(
                                        expanded = showKategoriMenu
                                    )
                                },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = Orange600,
                                    unfocusedBorderColor = Color(0xFFE0E0E0),
                                    focusedLabelColor = Orange600,
                                    unfocusedLabelColor = Color(0xFF9E9E9E),
                                    cursorColor = Orange600
                                ),
                                shape = RoundedCornerShape(12.dp)
                            )
                            ExposedDropdownMenu(
                                expanded = showKategoriMenu,
                                onDismissRequest = { showKategoriMenu = false }
                            ) {
                                listOf("Prestasi", "Sertifikat", "Organisasi").forEach { item ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                item,
                                                color = if (item == kategori) Orange600 else Color(0xFF212121)
                                            )
                                        },
                                        onClick = {
                                            kategori = item
                                            showKategoriMenu = false
                                        },
                                        colors = MenuDefaults.itemColors(
                                            textColor = if (item == kategori) Orange600 else Color(0xFF212121)
                                        )
                                    )
                                }
                            }
                        }
                    }
                    OutlinedTextField(
                        value = judul,
                        onValueChange = { judul = it },
                        label = {
                            Text(
                                "Judul",
                                fontSize = 14.sp
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                        isError = judul.isBlank() && errorMessage != null,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Orange600,
                            unfocusedBorderColor = Color(0xFFE0E0E0),
                            focusedLabelColor = Orange600,
                            unfocusedLabelColor = Color(0xFF9E9E9E),
                            errorBorderColor = Error,
                            errorLabelColor = Error,
                            cursorColor = Orange600
                        ),
                        shape = RoundedCornerShape(12.dp),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = if (tanggal.isNotEmpty()) {
                            try {
                                DateUtils.formatDateIndonesian(tanggal)
                            } catch (e: Exception) {
                                tanggal
                            }
                        } else {
                            "Pilih tanggal..."
                        },
                        onValueChange = { },
                        label = {
                            Text(
                                "Tanggal",
                                fontSize = 14.sp
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { openDatePicker() }
                            ),
                        readOnly = true,
                        trailingIcon = {
                            IconButton(
                                onClick = { openDatePicker() }
                            ) {
                                Icon(
                                    Icons.Default.CalendarMonth,
                                    contentDescription = "Pilih tanggal",
                                    tint = if (tanggal.isNotEmpty()) Orange600 else Color(0xFF9E9E9E)
                                )
                            }
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Orange600,
                            unfocusedBorderColor = if (tanggal.isNotEmpty()) Orange600.copy(alpha = 0.6f) else Color(0xFFE0E0E0),
                            focusedLabelColor = Orange600,
                            unfocusedLabelColor = if (tanggal.isNotEmpty()) Orange600.copy(alpha = 0.7f) else Color(0xFF9E9E9E),
                            errorBorderColor = Color(0xFFF44336),
                            cursorColor = Orange600
                        ),
                        shape = RoundedCornerShape(12.dp),
                        singleLine = true,
                        isError = tanggal.isBlank() && errorMessage != null
                    )
                    OutlinedTextField(
                        value = deskripsi,
                        onValueChange = { deskripsi = it },
                        label = {
                            Text(
                                "Deskripsi",
                                fontSize = 14.sp
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp),
                        maxLines = 6,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Orange600,
                            unfocusedBorderColor = Color(0xFFE0E0E0),
                            focusedLabelColor = Orange600,
                            unfocusedLabelColor = Color(0xFF9E9E9E),
                            cursorColor = Orange600
                        ),
                        shape = RoundedCornerShape(12.dp)
                    )
                    Column {
                        Text(
                            text = "File Lampiran",
                            fontSize = 14.sp,
                            color = Color.Black,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { filePickerLauncher.launch("*/*") },
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (selectedFileUri != null) {
                                    Orange600.copy(alpha = 0.08f)
                                } else {
                                    Color.White
                                }
                            ),
                            elevation = CardDefaults.cardElevation(
                                defaultElevation = if (selectedFileUri != null) 2.dp else 0.dp
                            ),
                            border = BorderStroke(
                                width = if (selectedFileUri != null) 1.5.dp else 1.dp,
                                color = if (selectedFileUri != null) Orange600 else Color(0xFFE0E0E0)
                            )
                    ) {
                        Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .background(
                                            color = if (selectedFileUri != null) {
                                                Orange600.copy(alpha = 0.15f)
                                            } else {
                                                Color.White
                                            },
                                            shape = CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (selectedFileUri != null) {
                                            Icons.Default.CheckCircle
                                        } else {
                                            Icons.Default.CloudUpload
                                        },
                                        contentDescription = null,
                                        tint = if (selectedFileUri != null) Orange600 else Color(0xFF9E9E9E),
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = if (selectedFileUri != null) {
                                            val fileName = selectedFileUri?.lastPathSegment ?: "File dipilih"
                                            if (fileName.length > 35) fileName.take(35) + "..." else fileName
                                        } else {
                                            "Pilih File"
                                        },
                                        fontSize = 15.sp,
                                        fontWeight = if (selectedFileUri != null) FontWeight.SemiBold else FontWeight.Medium,
                                        color = if (selectedFileUri != null) Color(0xFF212121) else Color(0xFF757575)
                                    )
                            Text(
                                        text = if (selectedFileUri != null) "File berhasil dipilih" else "PDF, JPG, atau PNG (Opsional)",
                                        fontSize = 12.sp,
                                        color = Color(0xFF9E9E9E)
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Default.ChevronRight,
                                    contentDescription = null,
                                    tint = if (selectedFileUri != null) Orange600 else Color(0xFFBDBDBD),
                                    modifier = Modifier.size(20.dp)
                            )
                            }
                        }
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onNavigateBack,
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = Color(0xFF757575),
                        containerColor = Color.White
                    ),
                    border = BorderStroke(1.dp, Color.Gray.copy(alpha = 0.3f))
                ) {
                    Text(
                        "Batal",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
                Button(
                    onClick = {
                        if (judul.isBlank()) {
                            errorMessage = "Judul tidak boleh kosong"
                            return@Button
                        }
                        if (tanggal.isBlank()) {
                            errorMessage = "Silakan pilih tanggal terlebih dahulu"
                            return@Button
                        }
                        if (deskripsi.isBlank()) {
                            errorMessage = "Deskripsi tidak boleh kosong"
                            return@Button
                        }
                        isLoading = true
                        errorMessage = null
                        val jenisParam = kategori.lowercase()
                        val tingkatParam = "Umum"
                        val tahunParam = tanggal.takeLast(4).toIntOrNull() ?: 2025
                        if (isEditMode && prestasiId != null) {
                            viewModel.updatePrestasi(
                                prestasiId = prestasiId,
                                nama = judul,
                                jenis = jenisParam,
                                tingkat = tingkatParam,
                                tahun = tahunParam,
                                penyelenggara = null,
                                deskripsi = deskripsi,
                                tanggal = tanggal,
                                fileUri = selectedFileUri
                            )
                        } else {
                            viewModel.createPrestasi(
                                nama = judul,
                                jenis = jenisParam,
                                tingkat = tingkatParam,
                                tahun = tahunParam,
                                penyelenggara = null,
                                deskripsi = deskripsi,
                                tanggal = tanggal,
                                fileUri = selectedFileUri
                            )
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Orange600,
                        disabledContainerColor = Orange600.copy(alpha = 0.6f)
                    ),
                    enabled = !isLoading,
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text(
                            "Simpan",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
    LaunchedEffect(operationState) {
        when (val state = operationState) {
            is UiState.Success<*> -> {
                showSuccessDialog = true
                isLoading = false
            }
            is UiState.Error -> {
                errorMessage = state.message
                isLoading = false
            }
            is UiState.Loading -> {
                isLoading = true
            }
            else -> {}
        }
    }
    if (showSuccessDialog) {
        AlertDialog(
            onDismissRequest = { showSuccessDialog = false },
            icon = { Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Orange600, modifier = Modifier.size(48.dp)) },
            title = { Text(if (isEditMode) "Berhasil Diupdate!" else "Arsip Ditambahkan!") },
            text = { Text("Data arsip telah ${if (isEditMode) "diperbarui" else "disimpan"}.") },
            confirmButton = {
                TextButton(onClick = {
                    showSuccessDialog = false
                    onNavigateBack()
                }) { Text("OK") }
            }
        )
    }
    errorMessage?.let {
        LaunchedEffect(it) {
            kotlinx.coroutines.delay(3000)
            errorMessage = null
        }
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFFFEBEE)),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = it,
                    modifier = Modifier.padding(12.dp),
                    color = Error
                )
            }
        }
    }
}