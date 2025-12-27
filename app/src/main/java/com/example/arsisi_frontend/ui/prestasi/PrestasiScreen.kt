package com.example.arsisi_frontend.ui.prestasi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import android.util.Log
import com.example.arsisi_frontend.data.model.ArsipStatistik
import com.example.arsisi_frontend.data.model.KategoriArsip
import com.example.arsisi_frontend.data.model.Prestasi
import com.example.arsisi_frontend.data.model.UiState
import com.example.arsisi_frontend.ui.theme.Orange600
import com.example.arsisi_frontend.ui.theme.Error
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
@Composable
fun PrestasiScreen(
    viewModel: PrestasiViewModel,
    onAddClick: () -> Unit,
    onArsipClick: (Int) -> Unit,
    onBackClick: () -> Unit = {},
    onNavigateToLogin: () -> Unit = {}
) {
    val prestasiListState by viewModel.prestasiListState.collectAsStateWithLifecycle()
    val statistikState by viewModel.statistikState.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedKategori by viewModel.selectedKategori.collectAsStateWithLifecycle()
    val operationState by viewModel.operationState.collectAsStateWithLifecycle()
    val currentSortOption by viewModel.currentSortOption.collectAsStateWithLifecycle()
    val showFavoritesOnly by viewModel.showFavoritesOnly.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var showQuickActions by remember { mutableStateOf(false) }
    var showStatisticsDialog by remember { mutableStateOf(false) }
    var showFilterSortDialog by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        viewModel.loadPrestasiList()
    }
    LaunchedEffect(operationState) {
        when (operationState) {
            is UiState.Success -> {
                val message = (operationState as UiState.Success<String>).data
                scope.launch {
                    snackbarHostState.showSnackbar(
                        message = message,
                        duration = SnackbarDuration.Short
                    )
                }
            }
            is UiState.Error -> {
                val message = (operationState as UiState.Error).message
                scope.launch {
                    snackbarHostState.showSnackbar(
                        message = message,
                        duration = SnackbarDuration.Long
                    )
                }
            }
            else -> {}
        }
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFEFEFEF))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
                .background(Orange600)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp, vertical = 16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { onBackClick() }) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Kembali",
                            tint = Color.White
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "ARSIP KEGIATAN",
                            color = Color.White,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Pusat Arsip Seluruh Aktivitas Mahasiswa",
                            color = Color.White.copy(alpha = 0.9f),
                            fontSize = 12.sp
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SearchBar(
                        query = searchQuery,
                        onQueryChange = { viewModel.setSearchQuery(it) },
                        onClear = { viewModel.clearSearch() },
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .background(Color.White.copy(alpha = 0.2f), RoundedCornerShape(12.dp))
                            .clickable { showQuickActions = true },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Menu,
                            contentDescription = "Quick Actions",
                            tint = Color.White
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .background(Color.White.copy(alpha = 0.2f), RoundedCornerShape(12.dp))
                            .clickable {
                                viewModel.viewRoomDatabaseData()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Storage,
                            contentDescription = "Lihat Database",
                            tint = Color.White
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .background(Color.White, RoundedCornerShape(12.dp))
                            .clickable { onAddClick() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Tambah",
                            tint = Orange600
                        )
                    }
                }
            }
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 200.dp)
        ) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = Color(0xFFEFEFEF)
            ) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Text(
                            text = "Telusuri Kategori",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.Black,
                            modifier = Modifier.padding(bottom = 12.dp)
                        )
                        KategoriRow(
                            selected = selectedKategori,
                            onSelected = { viewModel.setKategori(it) }
                        )
                    }
                    item {
                        Spacer(Modifier.height(12.dp))
                        StatistikBigCard(statistikState)
                    }
                    item {
                        Spacer(Modifier.height(20.dp))
                        Text(
                            text = "Arsip Terbaru",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.Black,
                            modifier = Modifier.padding(bottom = 16.dp)
                        )
                    }
                    when (prestasiListState) {
                        is UiState.Loading -> {
                            item {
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
                        is UiState.Success -> {
                            val filteredList = (prestasiListState as UiState.Success<List<Prestasi>>).data
                            if (filteredList.isEmpty()) {
                                item { EmptyState() }
                            } else {
                                items(
                                    items = filteredList,
                                    key = { it.id }
                                ) { prestasi ->
                                    ArsipItemCard(
                                        prestasi = prestasi,
                                        onClick = {
                                            val id = prestasi.id
                                            Log.d("PrestasiScreen", "🔍 Clicked arsip ID: $id, name: ${prestasi.nama}")
                                            if (id != null && id > 0) {
                                                onArsipClick(id)
                                            } else {
                                                Log.e("PrestasiScreen", "❌ Invalid ID: $id")
                                            }
                                        }
                                    )
                                }
                            }
                        }
                        is UiState.Error -> {
                            item {
                                val errorMessage = (prestasiListState as UiState.Error).message
                                val isSessionExpired = errorMessage.contains("Sesi telah berakhir", ignoreCase = true) ||
                                                       errorMessage.contains("login ulang", ignoreCase = true) ||
                                                       errorMessage.contains("belum login", ignoreCase = true)
                                ErrorState(
                                    message = errorMessage,
                                    isSessionExpired = isSessionExpired,
                                    onRetry = { viewModel.loadPrestasiList() },
                                    onLogin = { onNavigateToLogin() }
                                )
                            }
                        }
                        else -> {}
                    }
                }
            }
        }
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
        if (showQuickActions) {
            val context = LocalContext.current
            QuickActionsBottomSheet(
                onExportPDF = {
                    viewModel.exportPrestasiToPdf(context) { uri ->
                        scope.launch {
                            snackbarHostState.showSnackbar(
                                message = "✅ PDF berhasil disimpan di Downloads!",
                                duration = SnackbarDuration.Short
                            )
                        }
                    }
                },
                onViewStats = {
                    showStatisticsDialog = true
                },
                onFilterSort = {
                    showFilterSortDialog = true
                },
                onToggleFavorites = {
                    viewModel.toggleShowFavoritesOnly()
                    scope.launch {
                        val message = if (showFavoritesOnly) {
                            "⭐ Menampilkan favorit saja"
                        } else {
                            "📋 Menampilkan semua arsip"
                        }
                        snackbarHostState.showSnackbar(message)
                    }
                },
                onDismiss = { showQuickActions = false }
            )
        }
        if (showStatisticsDialog) {
            val stats = (statistikState as? UiState.Success)?.data
            if (stats != null) {
                StatisticsDialog(
                    statistik = stats,
                    onDismiss = { showStatisticsDialog = false }
                )
            }
        }
        if (showFilterSortDialog) {
            FilterSortDialog(
                currentSort = currentSortOption,
                onSortChanged = { option ->
                    viewModel.setSortOption(option)
                },
                onDismiss = { showFilterSortDialog = false }
            )
        }
    }
}
@Composable
private fun SearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = modifier
            .height(44.dp),
        placeholder = {
            Text("Q Cari Arsip...", color = Color.Gray)
        },
        leadingIcon = {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = null,
                tint = Color(0xFF666666)
            )
        },
        trailingIcon = if (query.isNotEmpty()) {
            {
                IconButton(onClick = onClear) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = null,
                        tint = Color(0xFF666666)
                    )
                }
            }
        } else null,
        shape = RoundedCornerShape(24.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = Color.Transparent,
            unfocusedBorderColor = Color.Transparent,
            cursorColor = Orange600,
            focusedContainerColor = Color.White,
            unfocusedContainerColor = Color.White,
            focusedTextColor = Color.Black,
            unfocusedTextColor = Color.Black,
            focusedLeadingIconColor = Color(0xFF666666),
            unfocusedLeadingIconColor = Color(0xFF666666)
        ),
        singleLine = true
    )
}
@Composable
private fun KategoriRow(
    selected: KategoriArsip,
    onSelected: (KategoriArsip) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        KategoriChip(
            label = "Semua",
            icon = Icons.Default.Layers,
            selected = selected == KategoriArsip.SEMUA
        ) { onSelected(KategoriArsip.SEMUA) }
        KategoriChip(
            label = "Prestasi",
            icon = Icons.Default.EmojiEvents,
            selected = selected == KategoriArsip.PRESTASI
        ) { onSelected(KategoriArsip.PRESTASI) }
        KategoriChip(
            label = "Sertifikat",
            icon = Icons.Default.Badge,
            selected = selected == KategoriArsip.SERTIFIKAT
        ) { onSelected(KategoriArsip.SERTIFIKAT) }
        KategoriChip(
            label = "Organisasi",
            icon = Icons.Default.Groups,
            selected = selected == KategoriArsip.ORGANISASI
        ) { onSelected(KategoriArsip.ORGANISASI) }
    }
}
@Composable
private fun KategoriChip(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable { onClick() }
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .background(
                    color = if (selected) Orange600 else Color.White,
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) Color.White else Orange600,
                modifier = Modifier.size(28.dp)
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) Orange600 else Color.Black
        )
    }
}
@Composable
private fun StatistikBigCard(statistikState: UiState<*>) {
    val stats = if (statistikState is UiState.Success<*>) {
        statistikState.data as? ArsipStatistik
    } else null
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                color = Color(0xFFF5F5F5),
                shape = RoundedCornerShape(16.dp)
            )
            .padding(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            StatistikCard(
                value = stats?.totalArsip ?: 0,
                label = "Total Arsip",
                isHighlight = true,
                isFirst = true,
                isLast = false
            )
            StatistikCard(
                value = stats?.totalPrestasi ?: 0,
                label = "Prestasi",
                isHighlight = false,
                isFirst = false,
                isLast = false
            )
            StatistikCard(
                value = stats?.totalSertifikat ?: 0,
                label = "Sertifikat",
                isHighlight = false,
                isFirst = false,
                isLast = false
            )
            StatistikCard(
                value = stats?.totalOrganisasi ?: 0,
                label = "Organisasi",
                isHighlight = false,
                isFirst = false,
                isLast = true
            )
        }
    }
}
@Composable
private fun RowScope.StatistikCard(
    value: Int,
    label: String,
    isHighlight: Boolean = false,
    isFirst: Boolean = false,
    isLast: Boolean = false
) {
    val shape = when {
        isFirst -> RoundedCornerShape(
            topStart = 12.dp,
            bottomStart = 12.dp,
            topEnd = 0.dp,
            bottomEnd = 0.dp
        )
        isLast -> RoundedCornerShape(
            topStart = 0.dp,
            bottomStart = 0.dp,
            topEnd = 12.dp,
            bottomEnd = 12.dp
        )
        else -> RoundedCornerShape(0.dp)
    }
    Box(
        modifier = Modifier
            .weight(1f)
            .background(
                color = if (isHighlight) Orange600 else Color(0xFFFFCC80),
                shape = shape
            )
            .padding(vertical = 16.dp, horizontal = 6.dp),
        contentAlignment = Alignment.Center
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = value.toString(),
                fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
                color = Color.White,
                lineHeight = 32.sp
        )
            Spacer(Modifier.height(4.dp))
        Text(
            text = label,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = if (isHighlight) Color.White else Orange600,
                lineHeight = 14.sp
        )
        }
    }
}
@Composable
private fun ArsipItemCard(
    prestasi: Prestasi,
    onClick: () -> Unit
) {
    val kategoriIcon = when {
        prestasi.jenis.uppercase().contains("PRESTASI") -> Icons.Default.EmojiEvents
        prestasi.jenis.uppercase().contains("SERTIFIKAT") -> Icons.Default.Badge
        prestasi.jenis.uppercase().contains("ORGANISASI") -> Icons.Default.Groups
        else -> Icons.Default.Layers
    }
    val formattedDate = com.example.arsisi_frontend.utils.DateUtils.formatDateIndonesianShort(prestasi.tanggal)
    val fileSize = prestasi.fileSize ?: if (!prestasi.filePath.isNullOrEmpty()) {
        "2.4 MB"
    } else {
        ""
    }
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp, horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .background(Orange600, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = kategoriIcon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(28.dp)
            )
            }
            Spacer(Modifier.width(16.dp))
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = prestasi.nama ?: "",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    color = Color.Black,
                    lineHeight = 20.sp
                )
                Spacer(Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .background(
                            color = Orange600,
                            shape = RoundedCornerShape(6.dp)
                        )
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = prestasi.jenis.uppercase(),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.White
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Event,
                        contentDescription = null,
                        tint = Color(0xFF9E9E9E),
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = formattedDate,
                        fontSize = 11.sp,
                        color = Color.Gray
                    )
                    if (fileSize.isNotEmpty()) {
                        Text(
                            text = "•",
                            fontSize = 11.sp,
                            color = Color(0xFF9E9E9E),
                            modifier = Modifier.padding(horizontal = 2.dp)
                        )
                        Icon(
                            imageVector = Icons.Default.AttachFile,
                            contentDescription = null,
                            tint = Color(0xFF9E9E9E),
                            modifier = Modifier.size(12.dp)
                        )
                Text(
                            text = fileSize,
                    fontSize = 11.sp,
                    color = Color(0xFF9E9E9E)
                )
            }
                }
            }
            Spacer(Modifier.width(12.dp))
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = Orange600,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}
@Composable
private fun EmptyState() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(64.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Default.StarBorder,
            contentDescription = null,
            tint = Color(0xFFBDBDBD),
            modifier = Modifier.size(64.dp)
        )
        Spacer(Modifier.height(16.dp))
        Text(
            text = "Belum ada arsip",
            fontSize = 18.sp,
            fontWeight = FontWeight.Medium,
            color = Color(0xFF424242)
        )
        Text(
            text = "Tambahkan arsip pertama Anda",
            fontSize = 14.sp,
            color = Color(0xFF757575)
        )
    }
}
@Composable
private fun ErrorState(
    message: String,
    isSessionExpired: Boolean = false,
    onRetry: () -> Unit,
    onLogin: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(64.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Default.Error,
            contentDescription = null,
            tint = Error,
            modifier = Modifier.size(64.dp)
        )
        Spacer(Modifier.height(16.dp))
        Text(
            text = message,
            fontSize = 16.sp,
            color = Color(0xFF424242),
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(24.dp))
        Button(
            onClick = if (isSessionExpired) onLogin else onRetry,
            colors = ButtonDefaults.buttonColors(containerColor = Orange600),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = if (isSessionExpired) "Login Ulang" else "Coba Lagi",
                color = Color.White
            )
        }
    }
}