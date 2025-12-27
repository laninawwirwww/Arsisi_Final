package com.example.arsisi_frontend.ui.prestasi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.arsisi_frontend.ui.theme.Orange600
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickActionsBottomSheet(
    onExportPDF: () -> Unit,
    onViewStats: () -> Unit,
    onFilterSort: () -> Unit,
    onToggleFavorites: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.White,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Quick Actions",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1A1A1A)
                )
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close",
                        tint = Color(0xFF9E9E9E)
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            QuickActionItem(
                icon = Icons.Default.PictureAsPdf,
                title = "Export to PDF",
                subtitle = "Generate achievement portfolio",
                iconColor = Color(0xFFE53935),
                onClick = {
                    onExportPDF()
                    onDismiss()
                }
            )
            Divider(modifier = Modifier.padding(vertical = 8.dp))
            QuickActionItem(
                icon = Icons.Default.Analytics,
                title = "View Statistics",
                subtitle = "Achievement insights & charts",
                iconColor = Color(0xFF43A047),
                onClick = {
                    onViewStats()
                    onDismiss()
                }
            )
            Divider(modifier = Modifier.padding(vertical = 8.dp))
            QuickActionItem(
                icon = Icons.Default.Star,
                title = "Show Favorites",
                subtitle = "Display favorited achievements",
                iconColor = Orange600,
                onClick = {
                    onToggleFavorites()
                    onDismiss()
                }
            )
            Divider(modifier = Modifier.padding(vertical = 8.dp))
            QuickActionItem(
                icon = Icons.Default.FilterList,
                title = "Filter & Sort",
                subtitle = "Advanced filtering options",
                iconColor = Color(0xFF1E88E5),
                onClick = {
                    onFilterSort()
                    onDismiss()
                }
            )
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
@Composable
private fun QuickActionItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    iconColor: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .background(
                    color = iconColor.copy(alpha = 0.1f),
                    shape = RoundedCornerShape(12.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconColor,
                modifier = Modifier.size(24.dp)
            )
        }
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF1A1A1A)
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = Color(0xFF9E9E9E)
            )
        }
        Icon(
            imageVector = Icons.Default.ChevronRight,
            contentDescription = null,
            tint = Color(0xFF9E9E9E),
            modifier = Modifier.size(20.dp)
        )
    }
}