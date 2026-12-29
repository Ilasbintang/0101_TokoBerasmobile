package com.example.tokoberas.uicontroller

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.tokoberas.repositori.Sesi
import com.example.tokoberas.uicontroller.route.*
import com.example.tokoberas.view.*

@Composable
fun TokoBerasApp(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController()
) {
    HostNavigasi(navController, modifier)
}

@Composable
fun HostNavigasi(navController: NavHostController, modifier: Modifier = Modifier) {
    val user = Sesi.user
    // Berpindah halaman mengikuti status login
    LaunchedEffect(user) {
        val tujuan = if (user == null) DestinasiLogin.route else DestinasiHome.route
        val sekarang = navController.currentDestination?.route
        if (user == null && sekarang != DestinasiLogin.route || user != null && sekarang == DestinasiLogin.route) {
            navController.navigate(tujuan) { popUpTo(0) }
        }
    }
    val kembali: () -> Unit = { navController.popBackStack() }
    val argumen = listOf(navArgument(DestinasiDetail.itemIdArg) { type = NavType.IntType })

    NavHost(navController, startDestination = DestinasiLogin.route, modifier = modifier) {
        composable(DestinasiLogin.route) { LoginScreen() }
        composable(DestinasiHome.route) {
            HomeScreen(
                navigateToItemEntry = { navController.navigate(DestinasiEntry.route) },
                navigateToItemUpdate = { navController.navigate("${DestinasiDetail.route}/$it") },
                navigateTo = { navController.navigate(it) }
            )
        }
        composable(DestinasiEntry.route) { EntryBerasScreen(navigateBack = kembali) }
        composable(DestinasiDetail.routeWithArgs, arguments = argumen) {
            DetailBerasScreen(
                navigateToEditItem = { navController.navigate("${DestinasiEdit.route}/$it") },
                navigateBack = kembali
            )
        }
        composable(DestinasiEdit.routeWithArgs, arguments = argumen) { EditBerasScreen(navigateBack = kembali) }
        composable(DestinasiKasir.route) { KasirScreen(navigateBack = kembali) }
        composable(DestinasiRiwayat.route) { RiwayatScreen(navigateBack = kembali) }
        composable(DestinasiLaporan.route) { LaporanScreen(navigateBack = kembali) }
    }
}
