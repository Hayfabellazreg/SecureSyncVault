package com.securesyncvault.navigation

import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.*
import androidx.navigation.compose.*
import com.securesyncvault.domain.model.AuthState
import com.securesyncvault.ui.screens.*
import com.securesyncvault.viewmodel.AuthViewModel
import com.securesyncvault.viewmodel.OnboardingViewModel

sealed class Screen(val route: String) {
    object Onboarding : Screen("onboarding")
    object Splash : Screen("splash")
    object Login : Screen("login")
    object Register : Screen("register")
    object BiometricLock : Screen("biometric_lock")
    object VaultList : Screen("vault_list")
    object AddItem : Screen("add_item/{type}") {
        fun createRoute(type: String) = "add_item/$type"
    }
    object ItemDetail : Screen("item_detail/{id}") {
        fun createRoute(id: String) = "item_detail/$id"
    }
    object EditItem : Screen("edit_item/{id}") {
        fun createRoute(id: String) = "edit_item/$id"
    }
    object SecurityDashboard : Screen("security_dashboard")
    object ActivityLog : Screen("activity_log")
    object Settings : Screen("settings")
    object PasswordGenerator : Screen("password_generator")
    object ConflictResolution : Screen("conflict_resolution")
    object ExportImport : Screen("export_import")
    object Profile : Screen("profile")
    object Search : Screen("search")
    object TotpSetup : Screen("totp_setup")
}

@Composable
fun VaultNavGraph(
    modifier: Modifier = Modifier,
    startDestination: String = Screen.Splash.route
) {
    val navController = rememberNavController()
    val authViewModel: AuthViewModel = hiltViewModel()
    val onboardingViewModel: OnboardingViewModel = hiltViewModel()
    val authState by authViewModel.authState.collectAsState()
    val hasSeenOnboarding by onboardingViewModel.hasSeenOnboarding.collectAsState()

    LaunchedEffect(authState, hasSeenOnboarding) {
        android.util.Log.d("Vault_Debug", "NavGraph Launch: authState=$authState, onboarded=$hasSeenOnboarding")
        if (hasSeenOnboarding == null) return@LaunchedEffect

        when (authState) {
            is AuthState.Unauthenticated -> {
                val dest = if (hasSeenOnboarding == false) Screen.Onboarding.route
                           else Screen.Login.route
                android.util.Log.d("Vault_Debug", "Navigating to $dest")
                if (navController.currentDestination?.route != dest) {
                    navController.navigate(dest) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            }
            is AuthState.BiometricRequired -> {
                android.util.Log.d("Vault_Debug", "Navigating to BiometricLock")
                if (navController.currentDestination?.route != Screen.BiometricLock.route) {
                    navController.navigate(Screen.BiometricLock.route) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            }
            is AuthState.Authenticated -> {
                android.util.Log.d("Vault_Debug", "Navigating to VaultList")
                if (navController.currentDestination?.route != Screen.VaultList.route) {
                    navController.navigate(Screen.VaultList.route) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            }
            is AuthState.Error -> {
                android.util.Log.e("Vault_Debug", "AuthState.Error: ${(authState as AuthState.Error).message}")
            }
        }
    }

    NavHost(
        navController = navController,
        startDestination = startDestination,
        modifier = modifier
    ) {
        composable(Screen.Onboarding.route) {
            OnboardingScreen(
                onFinished = {
                    onboardingViewModel.markOnboardingSeen()
                    navController.navigate(Screen.Login.route) {
                        popUpTo(Screen.Onboarding.route) { inclusive = true }
                    }
                }
            )
        }

        composable(Screen.Splash.route) {
            SplashScreen()
        }

        composable(Screen.Login.route) {
            LoginScreen(
                viewModel = authViewModel,
                onNavigateToRegister = { navController.navigate(Screen.Register.route) }
            )
        }

        composable(Screen.Register.route) {
            RegisterScreen(
                viewModel = authViewModel,
                onNavigateToLogin = { navController.popBackStack() }
            )
        }

        composable(Screen.BiometricLock.route) {
            BiometricLockScreen(
                viewModel = authViewModel,
                onUnlocked = {
                    navController.navigate(Screen.VaultList.route) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }

        composable(Screen.VaultList.route) {
            VaultListScreen(
                onNavigateToAdd = { type ->
                    navController.navigate(Screen.AddItem.createRoute(type))
                },
                onNavigateToDetail = { id ->
                    navController.navigate(Screen.ItemDetail.createRoute(id))
                },
                onNavigateToDashboard = { navController.navigate(Screen.SecurityDashboard.route) },
                onNavigateToLogs = { navController.navigate(Screen.ActivityLog.route) },
                onNavigateToSettings = { navController.navigate(Screen.Settings.route) },
                onNavigateToGenerator = { navController.navigate(Screen.PasswordGenerator.route) },
                onNavigateToConflicts = { navController.navigate(Screen.ConflictResolution.route) },
                onNavigateToSearch = { navController.navigate(Screen.Search.route) },
                authViewModel = authViewModel
            )
        }

        composable(Screen.Search.route) {
            SearchScreen(
                onNavigateBack = { navController.popBackStack() },
                onNavigateToDetail = { id ->
                    navController.navigate(Screen.ItemDetail.createRoute(id))
                }
            )
        }

        composable(
            route = Screen.AddItem.route,
            arguments = listOf(navArgument("type") { type = NavType.StringType })
        ) { backStack ->
            val type = backStack.arguments?.getString("type") ?: "PASSWORD"
            AddEditItemScreen(
                itemType = type,
                itemId = null,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(
            route = Screen.ItemDetail.route,
            arguments = listOf(navArgument("id") { type = NavType.StringType })
        ) { backStack ->
            val id = backStack.arguments?.getString("id") ?: return@composable
            ItemDetailScreen(
                itemId = id,
                onNavigateBack = { navController.popBackStack() },
                onNavigateToEdit = { navController.navigate(Screen.EditItem.createRoute(id)) }
            )
        }

        composable(
            route = Screen.EditItem.route,
            arguments = listOf(navArgument("id") { type = NavType.StringType })
        ) { backStack ->
            val id = backStack.arguments?.getString("id") ?: return@composable
            AddEditItemScreen(
                itemType = null,
                itemId = id,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(Screen.SecurityDashboard.route) {
            SecurityDashboardScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(Screen.ActivityLog.route) {
            ActivityLogScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(Screen.Settings.route) {
            SettingsScreen(
                onNavigateBack = { navController.popBackStack() },
                onNavigateToExportImport = { navController.navigate(Screen.ExportImport.route) },
                onNavigateToTotpSetup = { navController.navigate(Screen.TotpSetup.route) },
                authViewModel = authViewModel
            )
        }

        composable(Screen.PasswordGenerator.route) {
            PasswordGeneratorScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(Screen.ConflictResolution.route) {
            ConflictResolutionScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(Screen.ExportImport.route) {
            ExportImportScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(Screen.TotpSetup.route) {
            TotpSetupScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }
    }
}
