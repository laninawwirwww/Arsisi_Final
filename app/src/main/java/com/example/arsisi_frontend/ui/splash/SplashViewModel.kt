package com.example.arsisi_frontend.ui.splash
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.arsisi_frontend.utils.PreferencesManager
import com.example.arsisi_frontend.navigation.Screen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
sealed class NavigationRoute {
    object Loading : NavigationRoute()
    data class Navigate(val route: String) : NavigationRoute()
}
class SplashViewModel(application: Application) : AndroidViewModel(application) {
    private val prefsManager = PreferencesManager(application)
    private val _nextRoute = MutableStateFlow<NavigationRoute>(NavigationRoute.Loading)
    val nextRoute: StateFlow<NavigationRoute> = _nextRoute.asStateFlow()
    private val _isFirstTimeState = MutableStateFlow(true)
    val isFirstTimeState: StateFlow<Boolean> = _isFirstTimeState.asStateFlow()
    private val _userNameState = MutableStateFlow<String?>("Pengguna")
    val userNameState: StateFlow<String?> = _userNameState.asStateFlow()
    init {
        checkUserSession()
    }
    private fun checkUserSession() {
        viewModelScope.launch {
            val (data, route) = withContext(Dispatchers.IO) {
                val isLoggedIn = prefsManager.isLoggedIn()
                val isFirstTime = prefsManager.isFirstTime()
                val userName = prefsManager.getUserName()
                delay(1000)
                val finalRoute = when {
                    isLoggedIn -> Screen.Dashboard.route
                    isFirstTime -> Screen.Register.route
                    else -> Screen.Login.route
                }
                Triple(isLoggedIn, isFirstTime, userName) to finalRoute
            }
            val (isLoggedIn, isFirstTime, userName) = data
            _isFirstTimeState.value = isFirstTime
            _userNameState.value = userName
            _nextRoute.value = NavigationRoute.Navigate(route)
        }
    }
}