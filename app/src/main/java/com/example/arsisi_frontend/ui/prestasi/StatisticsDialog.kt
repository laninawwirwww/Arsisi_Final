package com.example.arsisi_frontend.ui.prestasi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.arsisi_frontend.data.model.ArsipStatistik
import com.example.arsisi_frontend.ui.theme.Orange600
@Composable
fun StatisticsDialog(
    statistik: ArsipStatistik,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "📊 Statistik Arsip",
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
                Spacer(modifier = Modifier.height(24.dp))
                StatCard(
                    icon = Icons.Default.Layers,
                    label = "Total Arsip",
                    value = statistik.totalArsip,
                    color = Orange600,
                    isHighlight = true
                )
                Spacer(modifier = Modifier.height(12.dp))
                StatCard(
                    icon = Icons.Default.EmojiEvents,
                    label = "Prestasi",
                    value = statistik.totalPrestasi,
                    color = Color(0xFFFFB300)
                )
                Spacer(modifier = Modifier.height(12.dp))
                StatCard(
                    icon = Icons.Default.Badge,
                    label = "Sertifikat",
                    value = statistik.totalSertifikat,
                    color = Color(0xFF43A047)
                )
                Spacer(modifier = Modifier.height(12.dp))
                StatCard(
                    icon = Icons.Default.Groups,
                    label = "Organisasi",
                    value = statistik.totalOrganisasi,
                    color = Color(0xFF1E88E5)
                )
                Spacer(modifier = Modifier.height(24.dp))
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Orange600),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = "Tutup",
                        modifier = Modifier.padding(vertical = 4.dp),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}
@Composable
private fun StatCard(
    icon: ImageVector,
    label: String,
    value: Int,
    color: Color,
    isHighlight: Boolean = false
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                color = if (isHighlight) color.copy(alpha = 0.1f) else Color(0xFFF5F5F5),
                shape = RoundedCornerShape(12.dp)
            )
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .background(
                    color = color.copy(alpha = 0.15f),
                    shape = RoundedCornerShape(12.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(24.dp)
            )
        }
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                fontSize = 13.sp,
                color = Color(0xFF757575),
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value.toString(),
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = if (isHighlight) color else Color(0xFF1A1A1A)
            )
        }
    }
}