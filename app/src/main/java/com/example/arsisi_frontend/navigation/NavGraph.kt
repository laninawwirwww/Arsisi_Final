package com.example.arsisi_frontend.ui.navigation
import android.app.Application
import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.example.arsisi_frontend.data.local.AppDatabase
import com.example.arsisi_frontend.data.remote.ApiClient
import com.example.arsisi_frontend.data.remote.ApiService
import com.example.arsisi_frontend.data.repository.MataKuliahRepository
import com.example.arsisi_frontend.data.repository.TugasRepository
import com.example.arsisi_frontend.ui.auth.AuthViewModel
import com.example.arsisi_frontend.ui.auth.AuthViewModelFactory
import com.example.arsisi_frontend.ui.auth.LoginScreen
import com.example.arsisi_frontend.ui.auth.RegisterScreen
import com.example.arsisi_frontend.ui.dashboard.DashboardScreen
import com.example.arsisi_frontend.ui.dashboard.DashboardViewModel
import com.example.arsisi_frontend.ui.prestasi.PrestasiScreen
import com.example.arsisi_frontend.ui.prestasi.PrestasiFormScreen
import com.example.arsisi_frontend.ui.prestasi.PrestasiDetailScreen
import com.example.arsisi_frontend.ui.prestasi.PrestasiViewModel
import com.example.arsisi_frontend.ui.prestasi.PrestasiViewModelFactory
import com.example.arsisi_frontend.ui.profile.ProfileScreen
import com.example.arsisi_frontend.ui.profile.ProfileViewModelFactory
import com.example.arsisi_frontend.ui.splash.NavigationRoute
import com.example.arsisi_frontend.ui.splash.SplashScreen
import com.example.arsisi_frontend.ui.splash.SplashViewModel
import com.example.arsisi_frontend.ui.tugas.TugasViewModel
import com.example.arsisi_frontend.ui.tugas.TugasListScreen
import com.example.arsisi_frontend.ui.tugas.TugasFormScreen
import com.example.arsisi_frontend.ui.tugas.TugasDetailScreen
import com.example.arsisi_frontend.ui.tugas.PublikTugasMatkulScreen
import com.example.arsisi_frontend.utils.PreferencesManager
import com.example.arsisi_frontend.data.repository.AkademikRepository
import com.example.arsisi_frontend.ui.agenda.AgendaListScreen
import com.example.arsisi_frontend.ui.agenda.AgendaFormScreen
import com.example.arsisi_frontend.ui.agenda.AgendaViewModel
import com.example.arsisi_frontend.ui.akademik.AkademikListScreen
import com.example.arsisi_frontend.ui.akademik.AkademikFormScreen
import com.example.arsisi_frontend.ui.akademik.AkademikDetailScreen
import com.example.arsisi_frontend.ui.akademik.AkademikViewModel
import com.example.arsisi_frontend.ui.akademik.AkademikViewModelFactory
object Route {
    const val LIST_TUGAS = "list_tugas"
    const val FORM_TUGAS = "form_tugas"
    const val DETAIL_TUGAS = "detail_tugas/{tugasId}"
    const val EDIT_TUGAS = "edit_tugas/{tugasId}"
    const val PUBLIK_TUGAS_MATKUL = "eksplorasi_list_tugas/{matkulId}"
    const val KEY_SHOULD_REFRESH_LIST = "should_refresh_tugas_list"
}
sealed class Screen(val route: String) {
    object Splash : Screen("splash")
    object Login : Screen("login")
    object Register : Screen("register")
    object Dashboard : Screen("dashboard")
    object PrestasiList : Screen("prestasi_list")
    object MataKuliahList : Screen("mata_kuliah_list")
    object AgendaList : Screen("agenda_list")
    object AgendaForm : Screen("agenda_form")
    object AkademikList : Screen("akademik_list")
    object Profile : Screen("profile")
    object Search : Screen("search")
}
@Composable
fun AppNavGraph(
    navController: NavHostController,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val appDependencies = remember {
        val preferencesManager = PreferencesManager(context.applicationContext)
        val apiService = ApiClient.apiService
        val database = AppDatabase.getDatabase(context.applicationContext)
        val tugasDao = database.tugasDao()
        val mataKuliahDao = database.mataKuliahDao()
        val tugasRepo = TugasRepository(apiService, tugasDao)
        val matkulRepo = MataKuliahRepository(apiService, mataKuliahDao)
        object {
            val tugasViewModelFactory = TugasViewModel.provideFactory(
                application = context.applicationContext as Application,
                tugasRepository = tugasRepo,
                matakuliahRepository = matkulRepo
            )
        }
    }
    val authViewModelFactory = remember {
        AuthViewModelFactory(context.applicationContext as Application)
    }
    val prestasiViewModelFactory = remember {
        PrestasiViewModelFactory(context.applicationContext as Application)
    }
    val profileViewModelFactory = remember {
        ProfileViewModelFactory(context.applicationContext as Application)
    }
    val agendaRepository = remember {
        com.example.arsisi_frontend.data.repository.RemoteAgendaRepositoryImpl(context.applicationContext)
    }
    val agendaViewModelFactory = remember {
        com.example.arsisi_frontend.ui.agenda.AgendaViewModelFactory(agendaRepository, context.applicationContext)
    }
    val sharedAgendaViewModel: AgendaViewModel = viewModel(factory = agendaViewModelFactory)
    val akademikRepository = remember {
        val database = AppDatabase.getDatabase(context.applicationContext)
        val prefsManager = PreferencesManager(context.applicationContext)
        AkademikRepository(database, prefsManager, context.applicationContext)
    }
    val akademikViewModelFactory = remember {
        AkademikViewModelFactory(akademikRepository)
    }
    val sharedAkademikViewModel: AkademikViewModel = viewModel(factory = akademikViewModelFactory)
    val sharedAuthViewModel: AuthViewModel = viewModel(factory = authViewModelFactory)
    val splashViewModel: SplashViewModel = viewModel()
    val dashboardViewModel: DashboardViewModel = viewModel(
        factory = object : androidx.lifecycle.ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
                return DashboardViewModel(context.applicationContext as Application, agendaRepository, akademikRepository) as T
            }
        }
    )
    val routeState by splashViewModel.nextRoute.collectAsState()
    val initialRoute = Screen.Splash.route
    NavHost(
        navController = navController,
        startDestination = initialRoute,
        modifier = modifier
    ) {
        composable(Screen.Splash.route) {
            val isFirstTime by splashViewModel.isFirstTimeState.collectAsState()
            val userName by splashViewModel.userNameState.collectAsState()
            SplashScreen(
                isFirstTime = isFirstTime,
                userName = userName,
                onNavigateToLogin = {
                    navController.navigate(Screen.Login.route) {
                        popUpTo(Screen.Splash.route) { inclusive = true }
                    }
                },
                onNavigateToRegister = {
                    navController.navigate(Screen.Register.route) {
                        popUpTo(Screen.Splash.route) { inclusive = true }
                    }
                },
                onNavigateToDashboard = {
                    navController.navigate(Screen.Dashboard.route) {
                        popUpTo(Screen.Splash.route) { inclusive = true }
                    }
                }
            )
        }
        composable(Screen.Login.route) {
            LoginScreen(
                onNavigateToRegister = {
                    navController.navigate(Screen.Register.route) {
                        popUpTo(Screen.Login.route) { inclusive = true }
                    }
                },
                onNavigateToDashboard = {
                    Log.d("NavGraph", "🚀 NAV TO DASHBOARD FROM LOGIN")
                    navController.navigate(Screen.Dashboard.route) {
                        popUpTo(Screen.Login.route) { inclusive = true }
                        launchSingleTop = true
                    }
                },
                viewModel = sharedAuthViewModel
            )
        }
        composable(Screen.Register.route) {
            RegisterScreen(
                onNavigateToLogin = {
                    navController.navigate(Screen.Login.route) {
                        popUpTo(Screen.Register.route) { inclusive = true }
                    }
                },
                onNavigateToDashboard = {
                    navController.navigate(Screen.Dashboard.route) {
                        popUpTo(Screen.Register.route) { inclusive = true }
                    }
                },
                viewModel = sharedAuthViewModel
            )
        }
        composable(Screen.Dashboard.route) {
            val authState by sharedAuthViewModel.authState.collectAsState()
            val userName = authState.user?.nama ?: "Pengguna"
            DashboardScreen(
                userName = userName,
                isLogoutLoading = authState.isLoading,
                onLogout = {
                    sharedAuthViewModel.logout()
                    navController.navigate(Screen.Login.route) {
                        popUpTo(Screen.Dashboard.route) { inclusive = true }
                    }
                },
                onNavigateToAkademik = { navController.navigate(Screen.AkademikList.route) },
                onNavigateToPrestasi = { navController.navigate(Screen.PrestasiList.route) },
                onNavigateToAgenda = { navController.navigate(Screen.AgendaList.route) },
                onNavigateToMataKuliah = { navController.navigate(Route.LIST_TUGAS) },
                onNavigateToProfile = { navController.navigate(Screen.Profile.route) },
                onNavigateToSearch = { navController.navigate(Screen.Search.route) },
                viewModel = dashboardViewModel
            )
        }
        composable(Screen.PrestasiList.route) {
            val prestasiViewModel: PrestasiViewModel = viewModel(factory = prestasiViewModelFactory)
            PrestasiScreen(
                viewModel = prestasiViewModel,
                onAddClick = { navController.navigate("prestasi_form/-1") },
                onArsipClick = { id: Int -> navController.navigate("prestasi_detail/$id") },
                onBackClick = { navController.navigate(Screen.Dashboard.route) },
                onNavigateToLogin = {
                    sharedAuthViewModel.logout()
                    navController.navigate(Screen.Login.route) {
                        popUpTo(Screen.PrestasiList.route) { inclusive = true }
                    }
                }
            )
        }
        composable(
            "prestasi_form/{prestasiId}",
            arguments = listOf(
                navArgument("prestasiId") {
                    type = NavType.IntType
                    defaultValue = -1
                }
            )
        ) { backStackEntry ->
            val prestasiViewModel: PrestasiViewModel = viewModel(factory = prestasiViewModelFactory)
            val prestasiId = backStackEntry.arguments?.getInt("prestasiId")
            PrestasiFormScreen(
                viewModel = prestasiViewModel,
                prestasiId = if (prestasiId != -1) prestasiId else null,
                onNavigateBack = { navController.popBackStack() }
            )
        }
        composable(
            "prestasi_detail/{prestasiId}",
            arguments = listOf(
                navArgument("prestasiId") {
                    type = NavType.IntType
                }
            )
        ) { backStackEntry ->
            val prestasiViewModel: PrestasiViewModel = viewModel(factory = prestasiViewModelFactory)
            val prestasiId = backStackEntry.arguments?.getInt("prestasiId") ?: 0
            Box(modifier = Modifier.fillMaxSize()) {
                PrestasiScreen(
                    viewModel = prestasiViewModel,
                    onAddClick = { navController.navigate("prestasi_form/-1") },
                    onArsipClick = { id: Int -> navController.navigate("prestasi_detail/$id") },
                    onBackClick = { navController.navigate(Screen.Dashboard.route) }
                )
                PrestasiDetailScreen(
                    prestasiId = prestasiId,
                    onNavigateBack = { navController.popBackStack() },
                    onNavigateToEdit = { id: Int ->
                        navController.popBackStack()
                        navController.navigate("prestasi_form/$id")
                    },
                    viewModel = prestasiViewModel
                )
            }
        }
        composable(Screen.Profile.route) {
            val profileViewModel: com.example.arsisi_frontend.ui.profile.ProfileViewModel =
                viewModel(factory = profileViewModelFactory)
            ProfileScreen(
                onNavigateToDashboard = { navController.navigate(Screen.Dashboard.route) },
                onNavigateToSearch = { navController.navigate(Screen.Search.route) },
                onNavigateToProfile = { },
                viewModel = profileViewModel
            )
        }
        composable(Route.LIST_TUGAS) { entry ->
            val tugasViewModel: TugasViewModel = viewModel(
                factory = appDependencies.tugasViewModelFactory
            )
            val shouldRefresh by entry.savedStateHandle
                .getStateFlow(Route.KEY_SHOULD_REFRESH_LIST, false)
                .collectAsStateWithLifecycle()
            LaunchedEffect(shouldRefresh) {
                if (shouldRefresh) {
                    tugasViewModel.refreshTugasList()
                    entry.savedStateHandle[Route.KEY_SHOULD_REFRESH_LIST] = false
                }
            }
            TugasListScreen(
                viewModel = tugasViewModel,
                onNavigateToForm = {
                    navController.navigate(Route.FORM_TUGAS)
                },
                onViewDetails = { tugasId: Int ->
                    navController.navigate("detail_tugas/$tugasId")
                },
                onEditTask = { tugasId: Int ->
                    navController.navigate("edit_tugas/$tugasId")
                },
                onOpenEksplorasiMatkul = { matkulId: Int ->
                    navController.navigate("eksplorasi_list_tugas/$matkulId")
                }
            )
        }
        composable(Route.FORM_TUGAS) {
            val tugasViewModel: TugasViewModel = viewModel(
                factory = appDependencies.tugasViewModelFactory
            )
            TugasFormScreen(
                tugasId = null,
                viewModel = tugasViewModel,
                onNavigateBack = { navController.popBackStack() },
                onSuccessSubmit = {
                    val listEntry = navController.getBackStackEntry(Route.LIST_TUGAS)
                    listEntry.savedStateHandle[Route.KEY_SHOULD_REFRESH_LIST] = true
                    navController.popBackStack()
                }
            )
        }
        composable(
            route = Route.DETAIL_TUGAS,
            arguments = listOf(navArgument("tugasId") { type = NavType.IntType })
        ) { backStackEntry ->
            val tugasId = backStackEntry.arguments?.getInt("tugasId") ?: 0
            val tugasViewModel: TugasViewModel = viewModel(
                factory = appDependencies.tugasViewModelFactory
            )
            LaunchedEffect(tugasId) {
                tugasViewModel.loadTugasDetail(tugasId)
            }
            TugasDetailScreen(
                tugasId = tugasId,
                onNavigateBack = { navController.popBackStack() },
                viewModel = tugasViewModel
            )
        }
        composable(
            route = Route.EDIT_TUGAS,
            arguments = listOf(navArgument("tugasId") { type = NavType.IntType })
        ) { backStackEntry ->
            val tugasId = backStackEntry.arguments?.getInt("tugasId") ?: 0
            val tugasViewModel: TugasViewModel = viewModel(
                factory = appDependencies.tugasViewModelFactory
            )
            TugasFormScreen(
                tugasId = tugasId,
                viewModel = tugasViewModel,
                onNavigateBack = { navController.popBackStack() },
                onSuccessSubmit = {
                    val listEntry = navController.getBackStackEntry(Route.LIST_TUGAS)
                    listEntry.savedStateHandle[Route.KEY_SHOULD_REFRESH_LIST] = true
                    navController.popBackStack()
                }
            )
        }
        composable(
            route = Route.PUBLIK_TUGAS_MATKUL,
            arguments = listOf(navArgument("matkulId") { type = NavType.IntType })
        ) { backStackEntry ->
            val matkulId = backStackEntry.arguments?.getInt("matkulId") ?: -1
            val tugasViewModel: TugasViewModel = viewModel(
                factory = appDependencies.tugasViewModelFactory
            )
            PublikTugasMatkulScreen(
                matkulId = matkulId,
                onNavigateBack = { navController.popBackStack() },
                onViewDetails = { tugasId: Int ->
                    navController.navigate("detail_tugas/$tugasId")
                },
                viewModel = tugasViewModel
            )
        }
        composable(Screen.MataKuliahList.route) { entry ->
            val tugasViewModel: TugasViewModel = viewModel(
                factory = appDependencies.tugasViewModelFactory
            )
            val shouldRefresh by entry.savedStateHandle
                .getStateFlow(Route.KEY_SHOULD_REFRESH_LIST, false)
                .collectAsStateWithLifecycle()
            LaunchedEffect(shouldRefresh) {
                if (shouldRefresh) {
                    tugasViewModel.refreshTugasList()
                    entry.savedStateHandle[Route.KEY_SHOULD_REFRESH_LIST] = false
                }
            }
            TugasListScreen(
                viewModel = tugasViewModel,
                onNavigateToForm = {
                    navController.navigate(Route.FORM_TUGAS)
                },
                onViewDetails = { tugasId: Int ->
                    navController.navigate("detail_tugas/$tugasId")
                },
                onEditTask = { tugasId: Int ->
                    navController.navigate("edit_tugas/$tugasId")
                },
                onOpenEksplorasiMatkul = { matkulId: Int ->
                    navController.navigate("eksplorasi_list_tugas/$matkulId")
                }
            )
        }
        composable(Screen.AgendaList.route) {
            LaunchedEffect(Unit) {
                sharedAgendaViewModel.loadAgendas()
            }
            AgendaListScreen(
                navController = navController,
                viewModel = sharedAgendaViewModel
            )
        }
        composable(
            route = "agenda_form?agendaId={agendaId}",
            arguments = listOf(
                navArgument("agendaId") {
                    type = NavType.StringType
                    defaultValue = null
                    nullable = true
                }
            )
        ) { backStackEntry ->
            val agendaId = backStackEntry.arguments?.getString("agendaId")
            AgendaFormScreen(
                navController = navController,
                viewModel = sharedAgendaViewModel,
                agendaId = agendaId
            )
        }
        composable(Screen.AkademikList.route) {
            AkademikListScreen(
                viewModel = sharedAkademikViewModel,
                onAddClick = { navController.navigate("akademik_form") },
                onItemClick = { docId -> navController.navigate("akademik_detail/$docId") }
            )
        }
        composable(
            route = "akademik_form?docId={docId}",
            arguments = listOf(navArgument("docId") {
                type = NavType.IntType
                defaultValue = 0
            })
        ) { backStackEntry ->
            val docId = backStackEntry.arguments?.getInt("docId") ?: 0
            AkademikFormScreen(
                documentId = if (docId == 0) null else docId,
                viewModel = sharedAkademikViewModel,
                onBackClick = { navController.popBackStack() },
                onSuccess = { navController.popBackStack() }
            )
        }
        composable(
            route = "akademik_detail/{docId}",
            arguments = listOf(navArgument("docId") { type = NavType.IntType })
        ) { backStackEntry ->
            val docId = backStackEntry.arguments?.getInt("docId") ?: 0
            AkademikDetailScreen(
                documentId = docId,
                viewModel = sharedAkademikViewModel,
                onBackClick = { navController.popBackStack() },
                onEditClick = { navController.navigate("akademik_form?docId=$docId") },
                onDeleteSuccess = { navController.popBackStack() }
            )
        }
        composable(Screen.Search.route) {  }
    }
}