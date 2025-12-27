package com.example.arsisi_frontend.ui.splash
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material3.*
import androidx.compose.foundation.Image
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.arsisi_frontend.R
import com.example.arsisi_frontend.data.model.OnboardingData
import com.example.arsisi_frontend.ui.theme.Orange500
import com.example.arsisi_frontend.ui.theme.White
import com.example.arsisi_frontend.ui.theme.Gray100
import com.example.arsisi_frontend.ui.theme.Gray300
import com.example.arsisi_frontend.ui.theme.Gray500
import com.example.arsisi_frontend.ui.theme.Gray600
import com.google.accompanist.pager.ExperimentalPagerApi
import com.google.accompanist.pager.HorizontalPager
import com.google.accompanist.pager.rememberPagerState
import kotlinx.coroutines.launch
import com.example.arsisi_frontend.navigation.Screen
import kotlinx.coroutines.delay
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SplashScreen(
    onNavigateToLogin: () -> Unit,
    onNavigateToRegister: () -> Unit,
    onNavigateToDashboard: () -> Unit,
    isFirstTime: Boolean,
    userName: String?
) {
    val viewModel: SplashViewModel = viewModel()
    val routeState by viewModel.nextRoute.collectAsState()
    val currentOnNavigateToLogin by rememberUpdatedState(onNavigateToLogin)
    val currentOnNavigateToRegister by rememberUpdatedState(onNavigateToRegister)
    val currentOnNavigateToDashboard by rememberUpdatedState(onNavigateToDashboard)
    LaunchedEffect(routeState) {
        if (routeState is NavigationRoute.Navigate) {
            val route = (routeState as NavigationRoute.Navigate).route
            when (route) {
                Screen.Login.route -> currentOnNavigateToLogin()
                Screen.Dashboard.route -> currentOnNavigateToDashboard()
            }
        }
    }
    if (isFirstTime) {
        OnboardingContent(
            onNavigateToRegister = {
                currentOnNavigateToRegister()
            }
        )
    } else {
        SplashContent()
    }
}
@Composable
fun SplashContent() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(White),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.logo_arsisi),
                contentDescription = "Logo ArsiSI",
                modifier = Modifier.size(150.dp)
            )
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = "Sistem Informasi Arsip Mahasiswa",
                style = MaterialTheme.typography.bodyLarge,
                color = Gray600,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(32.dp))
            CircularProgressIndicator(
                color = Orange500,
                modifier = Modifier.size(40.dp)
            )
        }
    }
}
@OptIn(ExperimentalPagerApi::class)
@Composable
fun OnboardingContent(
    onNavigateToRegister: () -> Unit
) {
    val pages = OnboardingData.getPages()
    val pagerState = rememberPagerState()
    val scope = rememberCoroutineScope()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(White)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(24.dp)
                .background(Color(0xFFF5F5F5))
        )
        HorizontalPager(
            count = pages.size,
            state = pagerState,
            modifier = Modifier.weight(1f)
        ) { page ->
            OnboardingPage(pages[page])
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFFF5F5F5))
                .padding(horizontal = 24.dp, vertical = 32.dp)
        ) {
            if (pagerState.currentPage == pages.size - 1) {
                Button(
                    onClick = {
                        scope.launch {
                            delay(200)
                            onNavigateToRegister()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Orange500
                    ),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text(
                        text = "Mulai Sekarang",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = White
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        repeat(pages.size) { index ->
                            Box(
                                modifier = Modifier
                                    .size(if (pagerState.currentPage == index) 10.dp else 8.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (pagerState.currentPage == index)
                                            Orange500
                                        else
                                            Color(0xFFE0E0E0)
                                    )
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(Orange500)
                            .clickable {
                                val nextPage = pagerState.currentPage + 1
                                if (nextPage < pages.size) {
                                    scope.launch {
                                        pagerState.animateScrollToPage(nextPage)
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.ArrowForward,
                            contentDescription = "Next",
                            tint = White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
        }
    }
}
@Composable
fun OnboardingPage(page: com.example.arsisi_frontend.data.model.OnboardingPage) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(White)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(24.dp)
                .background(Color(0xFFF5F5F5))
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 32.dp, vertical = 40.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(300.dp),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(page.image),
                    contentDescription = page.imageDescription,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Spacer(modifier = Modifier.height(48.dp))
            Text(
                text = page.title,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF1A1A1A),
                textAlign = TextAlign.Center,
                fontSize = 24.sp
            )
            Spacer(modifier = Modifier.height(12.dp))
            if (page.subtitle.isNotEmpty()) {
                Text(
                    text = page.subtitle,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = Orange500,
                    textAlign = TextAlign.Center,
                    fontSize = 18.sp
                )
                Spacer(modifier = Modifier.height(16.dp))
            }
            Text(
                text = page.description,
                style = MaterialTheme.typography.bodyLarge,
                color = Color(0xFF666666),
                textAlign = TextAlign.Center,
                lineHeight = 24.sp,
                fontSize = 14.sp
            )
        }
    }
}