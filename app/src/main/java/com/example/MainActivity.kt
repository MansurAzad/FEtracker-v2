package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.ui.navigation.AppRoute
import com.example.ui.screens.AddEditClaimScreen
import com.example.ui.screens.AddEditLiftingScreen
import com.example.ui.screens.AddEditOfferActionScreen
import com.example.ui.screens.AddEditSaleScreen
import com.example.ui.screens.AddIncentiveScreen
import com.example.ui.screens.AddInstallmentSaleScreen
import com.example.ui.screens.BarcodeScannerScreen
import com.example.ui.screens.BrandDetailScreen
import com.example.ui.screens.BrandsScreen
import com.example.ui.screens.ClaimsScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.EditTargetScreen
import com.example.ui.screens.GlobalSearchScreen
import com.example.ui.screens.HelpGuideScreen
import com.example.ui.screens.IncentiveCalculatorScreen
import com.example.ui.screens.IncentivesScreen
import com.example.ui.screens.InstallmentDetailScreen
import com.example.ui.screens.InstallmentsScreen
import com.example.ui.screens.MoreScreen
import com.example.ui.screens.PartnersScreen
import com.example.ui.screens.ProfitLossScreen
import com.example.ui.screens.RecordReceiptScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SalesLedgerScreen
import com.example.ui.screens.ScanHistoryAndGeneratorScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.ShopProfileScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.TargetsScreen
import com.example.ui.theme.AppColors
import com.example.ui.theme.FirozaTheme
import com.example.ui.viewmodel.TrackerViewModel
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FirozaTheme {
                FirozaTrackerApp()
            }
        }
    }
}

private data class TopLevelTab(
    val route: AppRoute,
    val labelRes: Int,
    val icon: ImageVector,
    val selectedIcon: ImageVector,
    val tag: String
)

@Composable
fun FirozaTrackerApp(vm: TrackerViewModel = viewModel()) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    var showSplash by rememberSaveable { mutableStateOf(true) }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDest = backStackEntry?.destination
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    fun showMessage(msg: String) {
        scope.launch {
            snackbarHostState.showSnackbar(msg)
        }
    }

    val topTabs = remember {
        listOf(
            TopLevelTab(
                route = AppRoute.Dashboard,
                labelRes = R.string.nav_dashboard,
                icon = Icons.Outlined.Dashboard,
                selectedIcon = Icons.Rounded.Dashboard,
                tag = "tab_dashboard"
            ),
            TopLevelTab(
                route = AppRoute.Brands,
                labelRes = R.string.nav_brands,
                icon = Icons.Outlined.Smartphone,
                selectedIcon = Icons.Rounded.Smartphone,
                tag = "tab_brands"
            ),
            TopLevelTab(
                route = AppRoute.Targets,
                labelRes = R.string.nav_targets,
                icon = Icons.Outlined.Flag,
                selectedIcon = Icons.Rounded.Flag,
                tag = "tab_targets"
            ),
            TopLevelTab(
                route = AppRoute.Installments,
                labelRes = R.string.nav_installments,
                icon = Icons.Outlined.CreditCard,
                selectedIcon = Icons.Rounded.CreditCard,
                tag = "tab_installments"
            ),
            TopLevelTab(
                route = AppRoute.More,
                labelRes = R.string.nav_more,
                icon = Icons.Outlined.MoreHoriz,
                selectedIcon = Icons.Rounded.MoreHoriz,
                tag = "tab_more"
            )
        )
    }

    val showTopNavigation = topTabs.any { tab ->
        when (tab.route) {
            AppRoute.Dashboard -> currentDest?.hasRoute<AppRoute.Dashboard>() == true
            AppRoute.Brands -> currentDest?.hasRoute<AppRoute.Brands>() == true
            AppRoute.Targets -> currentDest?.hasRoute<AppRoute.Targets>() == true
            AppRoute.Installments -> currentDest?.hasRoute<AppRoute.Installments>() == true
            AppRoute.More -> currentDest?.hasRoute<AppRoute.More>() == true
            else -> false
        }
    }

    fun selectTab(route: AppRoute) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun isTabSelected(route: AppRoute): Boolean = when (route) {
        AppRoute.Dashboard -> currentDest?.hasRoute<AppRoute.Dashboard>() == true
        AppRoute.Brands -> currentDest?.hasRoute<AppRoute.Brands>() == true
        AppRoute.Targets -> currentDest?.hasRoute<AppRoute.Targets>() == true
        AppRoute.Installments -> currentDest?.hasRoute<AppRoute.Installments>() == true
        AppRoute.More -> currentDest?.hasRoute<AppRoute.More>() == true
        else -> false
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (!state.isLoading) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useRail = maxWidth >= 600.dp

                Scaffold(
                    containerColor = AppColors.Background,
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    bottomBar = {
                        if (showTopNavigation && !useRail) {
                            NavigationBar(
                                containerColor = AppColors.Surface,
                                tonalElevation = 0.dp,
                                modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                            ) {
                                topTabs.forEach { tab ->
                                    val selected = isTabSelected(tab.route)
                                    val label = stringResource(tab.labelRes)
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { selectTab(tab.route) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.icon,
                                                contentDescription = label
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = label,
                                                fontSize = 12.sp,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                maxLines = 1
                                            )
                                        },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = AppColors.PrimaryDark,
                                            selectedTextColor = AppColors.PrimaryDark,
                                            indicatorColor = AppColors.PrimarySoft,
                                            unselectedIconColor = AppColors.TextSecondary,
                                            unselectedTextColor = AppColors.TextSecondary
                                        ),
                                        modifier = Modifier.testTag(tab.tag)
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        if (showTopNavigation && useRail) {
                            NavigationRail(
                                containerColor = AppColors.Surface
                            ) {
                                Spacer(modifier = Modifier.height(12.dp))
                                topTabs.forEach { tab ->
                                    val selected = isTabSelected(tab.route)
                                    val label = stringResource(tab.labelRes)
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { selectTab(tab.route) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.icon,
                                                contentDescription = label
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = label,
                                                fontSize = 11.sp,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                            )
                                        },
                                        colors = NavigationRailItemDefaults.colors(
                                            selectedIconColor = AppColors.PrimaryDark,
                                            selectedTextColor = AppColors.PrimaryDark,
                                            indicatorColor = AppColors.PrimarySoft,
                                            unselectedIconColor = AppColors.TextSecondary,
                                            unselectedTextColor = AppColors.TextSecondary
                                        ),
                                        modifier = Modifier.testTag(tab.tag)
                                    )
                                }
                            }
                        }

                        NavHost(
                            navController = navController,
                            startDestination = AppRoute.Dashboard,
                            modifier = Modifier.weight(1f)
                        ) {
                            composable<AppRoute.Dashboard> {
                                DashboardScreen(
                                    state = state,
                                    onOpenSettings = { navController.navigate(AppRoute.Settings) },
                                    onOpenSearch = { navController.navigate(AppRoute.GlobalSearch()) },
                                    onOpenBrand = { brandId -> navController.navigate(AppRoute.BrandDetail(brandId)) },
                                    onOpenTargets = { selectTab(AppRoute.Targets) },
                                    onOpenDailySales = { navController.navigate(AppRoute.DailySales) },
                                    onAddDailySale = { navController.navigate(AppRoute.AddEditSale()) },
                                    onOpenIncentives = { navController.navigate(AppRoute.Incentives) },
                                    onOpenCalculator = { navController.navigate(AppRoute.IncentiveCalculator()) },
                                    onOpenClaims = { status -> navController.navigate(AppRoute.Claims(initialStatus = status)) },
                                    onOpenInstallments = { selectTab(AppRoute.Installments) },
                                    onAddSale = { navController.navigate(AppRoute.AddEditInstallmentSale()) },
                                    onAddClaim = { navController.navigate(AppRoute.AddEditClaim()) },
                                    onOpenReports = { navController.navigate(AppRoute.Reports) },
                                    onOpenProfitLoss = { navController.navigate(AppRoute.ProfitLoss(initialTab = 0)) },
                                    onOpenLiftings = { navController.navigate(AppRoute.ProfitLoss(initialTab = 2)) },
                                    onOpenOfferActions = { navController.navigate(AppRoute.ProfitLoss(initialTab = 3)) },
                                    onOpenScanner = { navController.navigate(AppRoute.BarcodeScanner()) },
                                    onOpenScanHistory = { navController.navigate(AppRoute.ScanHistory()) }
                                )
                            }

                            composable<AppRoute.Brands> {
                                BrandsScreen(
                                    state = state,
                                    onOpenBrand = { brandId -> navController.navigate(AppRoute.BrandDetail(brandId)) }
                                )
                            }

                            composable<AppRoute.Targets> {
                                TargetsScreen(
                                    state = state,
                                    onEditTarget = { brandId -> navController.navigate(AppRoute.EditTarget(brandId)) },
                                    onQuickIncrement = { brandId ->
                                        vm.incrementTargetAchieved(brandId, delta = 1)
                                    }
                                )
                            }

                            composable<AppRoute.Installments> { entry ->
                                val scannedQuery by entry.savedStateHandle
                                    .getStateFlow<String?>("scanned_installment_query", null)
                                    .collectAsStateWithLifecycle()
                                InstallmentsScreen(
                                    state = state,
                                    scannedQuery = scannedQuery,
                                    onConsumeScannedQuery = {
                                        entry.savedStateHandle.remove<String>("scanned_installment_query")
                                    },
                                    onScanSearch = {
                                        navController.navigate(
                                            AppRoute.BarcodeScanner(
                                                mode = "ALL",
                                                returnKey = "scanned_installment_query"
                                            )
                                        )
                                    },
                                    onOpenPartners = { navController.navigate(AppRoute.Partners) },
                                    onAddSale = { navController.navigate(AppRoute.AddEditInstallmentSale()) },
                                    onOpenSale = { saleId -> navController.navigate(AppRoute.InstallmentDetail(saleId)) },
                                    onDownloadCsv = {
                                        vm.exportCsv { res ->
                                            res.onFailure { showMessage("কাজটি হয়নি: ${it.message}") }
                                        }
                                    },
                                    onShowMessage = ::showMessage
                                )
                            }

                            composable<AppRoute.More> {
                                MoreScreen(
                                    shopProfile = state.shopProfile,
                                    onOpenScanner = { navController.navigate(AppRoute.BarcodeScanner()) },
                                    onOpenScanHistory = { navController.navigate(AppRoute.ScanHistory()) },
                                    onOpenDailySales = { navController.navigate(AppRoute.DailySales) },
                                    onOpenSearch = { navController.navigate(AppRoute.GlobalSearch()) },
                                    onOpenIncentives = { navController.navigate(AppRoute.Incentives) },
                                    onOpenCalculator = { navController.navigate(AppRoute.IncentiveCalculator()) },
                                    onOpenClaims = { navController.navigate(AppRoute.Claims()) },
                                    onOpenReports = { navController.navigate(AppRoute.Reports) },
                                    onOpenProfitLoss = { navController.navigate(AppRoute.ProfitLoss(initialTab = 0)) },
                                    onOpenLiftings = { navController.navigate(AppRoute.ProfitLoss(initialTab = 2)) },
                                    onOpenOfferActions = { navController.navigate(AppRoute.ProfitLoss(initialTab = 3)) },
                                    onOpenPartners = { navController.navigate(AppRoute.Partners) },
                                    onOpenSettings = { navController.navigate(AppRoute.Settings) },
                                    onOpenShopProfile = { navController.navigate(AppRoute.ShopProfile) },
                                    onOpenHelpGuide = { navController.navigate(AppRoute.HelpGuide) }
                                )
                            }

                            composable<AppRoute.BrandDetail> { entry ->
                                val route = entry.toRoute<AppRoute.BrandDetail>()
                                BrandDetailScreen(
                                    brandId = route.brandId,
                                    state = state,
                                    onBack = { navController.popBackStack() },
                                    onEditTarget = { brandId -> navController.navigate(AppRoute.EditTarget(brandId)) },
                                    onQuickIncrement = { brandId -> vm.incrementTargetAchieved(brandId, delta = 1) },
                                    onSavePolicyNote = { brandId, note ->
                                        vm.saveBrandPolicyNote(brandId, note)
                                        showMessage("পলিসি নোট সংরক্ষণ হয়েছে")
                                    },
                                    onAddDailySale = { brandId ->
                                        navController.navigate(AppRoute.AddEditSale(initialBrandId = brandId))
                                    },
                                    onOpenDailySales = { navController.navigate(AppRoute.DailySales) },
                                    onAddIncentive = { brandId ->
                                        navController.navigate(AppRoute.AddEditIncentive(initialBrandId = brandId))
                                    },
                                    onCreateClaim = { brandId ->
                                        navController.navigate(AppRoute.AddEditClaim(initialBrandId = brandId))
                                    },
                                    onOpenClaims = { navController.navigate(AppRoute.Claims()) },
                                    onAddSale = { brandId ->
                                        navController.navigate(AppRoute.AddEditInstallmentSale(initialBrandId = brandId))
                                    },
                                    onOpenPartners = { navController.navigate(AppRoute.Partners) },
                                    onOpenSale = { saleId -> navController.navigate(AppRoute.InstallmentDetail(saleId)) },
                                    onOpenBrandPnL = { brandId ->
                                        navController.navigate(AppRoute.ProfitLoss(initialTab = 0, brandId = brandId))
                                    },
                                    onAddLiftingForBrand = { brandId ->
                                        navController.navigate(AppRoute.AddEditLifting(initialBrandId = brandId))
                                    },
                                    onAddActionForBrand = { brandId ->
                                        navController.navigate(AppRoute.AddEditOfferAction(initialBrandId = brandId))
                                    }
                                )
                            }

                            composable<AppRoute.EditTarget> { entry ->
                                val route = entry.toRoute<AppRoute.EditTarget>()
                                EditTargetScreen(
                                    brandId = route.brandId,
                                    currentTarget = state.targetForBrand(route.brandId),
                                    onBack = { navController.popBackStack() },
                                    onSave = { updated -> vm.updateTarget(route.brandId, updated) }
                                )
                            }

                            composable<AppRoute.DailySales> { entry ->
                                val scannedQuery by entry.savedStateHandle
                                    .getStateFlow<String?>("scanned_daily_query", null)
                                    .collectAsStateWithLifecycle()
                                SalesLedgerScreen(
                                    state = state,
                                    scannedQuery = scannedQuery,
                                    onConsumeScannedQuery = {
                                        entry.savedStateHandle.remove<String>("scanned_daily_query")
                                    },
                                    onScanSearch = {
                                        navController.navigate(
                                            AppRoute.BarcodeScanner(
                                                mode = "ALL",
                                                returnKey = "scanned_daily_query"
                                            )
                                        )
                                    },
                                    onBack = { navController.popBackStack() },
                                    onAddSale = { navController.navigate(AppRoute.AddEditSale()) },
                                    onEditSale = { saleId -> navController.navigate(AppRoute.AddEditSale(saleId = saleId)) },
                                    onDeleteSale = { saleId ->
                                        vm.removeDailySale(saleId)
                                        showMessage("বিক্রি মুছে ফেলা হয়েছে")
                                    },
                                    onExportCsv = {
                                        vm.exportDailySalesCsv { res ->
                                            res.onFailure { showMessage("কাজটি হয়নি: ${it.message}") }
                                        }
                                    }
                                )
                            }

                            composable<AppRoute.AddEditSale> { entry ->
                                val route = entry.toRoute<AppRoute.AddEditSale>()
                                val scannedImei by entry.savedStateHandle
                                    .getStateFlow<String?>("scanned_daily_imei", null)
                                    .collectAsStateWithLifecycle()
                                AddEditSaleScreen(
                                    state = state,
                                    saleId = route.saleId,
                                    initialBrandId = route.initialBrandId,
                                    initialImei = route.initialImei,
                                    initialLiftingId = route.initialLiftingId,
                                    scannedImei = scannedImei,
                                    onConsumeScannedImei = {
                                        entry.savedStateHandle.remove<String>("scanned_daily_imei")
                                    },
                                    onScanImei = {
                                        navController.navigate(
                                            AppRoute.BarcodeScanner(
                                                mode = "IMEI",
                                                returnKey = "scanned_daily_imei"
                                            )
                                        )
                                    },
                                    onBack = { navController.popBackStack() },
                                    onSave = { sale, syncTarget ->
                                        vm.saveDailySale(sale, syncTarget)
                                        showMessage("দৈনিক বিক্রি সংরক্ষণ হয়েছে")
                                    }
                                )
                            }

                            composable<AppRoute.Incentives> {
                                IncentivesScreen(
                                    state = state,
                                    onBack = { navController.popBackStack() },
                                    onOpenCalculator = { navController.navigate(AppRoute.IncentiveCalculator()) },
                                    onAddIncentive = { navController.navigate(AppRoute.AddEditIncentive()) },
                                    onEditIncentive = { ruleId ->
                                        navController.navigate(AppRoute.AddEditIncentive(ruleId = ruleId))
                                    },
                                    onDeleteIncentive = { ruleId -> vm.removeIncentive(ruleId) },
                                    onCreateClaimFromRule = { rule ->
                                        val qty = state.targetForBrand(rule.brandId).achievedQty.coerceAtLeast(1)
                                        val calcAmount = (rule.amountPerUnit * qty).takeIf { it > 0.0 }
                                        navController.navigate(
                                            AppRoute.AddEditClaim(
                                                initialBrandId = rule.brandId,
                                                prefillTitle = "${rule.title} ($qty পিস)",
                                                prefillAmount = calcAmount
                                            )
                                        )
                                    }
                                )
                            }

                            composable<AppRoute.IncentiveCalculator> { entry ->
                                val route = entry.toRoute<AppRoute.IncentiveCalculator>()
                                IncentiveCalculatorScreen(
                                    state = state,
                                    initialBrandId = route.initialBrandId,
                                    onBack = { navController.popBackStack() },
                                    onCreateClaim = { brandId, title, amount ->
                                        navController.navigate(
                                            AppRoute.AddEditClaim(
                                                initialBrandId = brandId,
                                                prefillTitle = title,
                                                prefillAmount = amount
                                            )
                                        )
                                    }
                                )
                            }

                            composable<AppRoute.AddEditIncentive> { entry ->
                                val route = entry.toRoute<AppRoute.AddEditIncentive>()
                                AddIncentiveScreen(
                                    state = state,
                                    ruleId = route.ruleId,
                                    initialBrandId = route.initialBrandId,
                                    onBack = { navController.popBackStack() },
                                    onSave = { rule -> vm.saveIncentive(rule) }
                                )
                            }

                            composable<AppRoute.Claims> { entry ->
                                val route = entry.toRoute<AppRoute.Claims>()
                                ClaimsScreen(
                                    state = state,
                                    initialStatusFilter = route.initialStatus,
                                    onBack = { navController.popBackStack() },
                                    onAddClaim = { navController.navigate(AppRoute.AddEditClaim()) },
                                    onEditClaim = { claimId ->
                                        navController.navigate(AppRoute.AddEditClaim(claimId = claimId))
                                    },
                                    onChangeStatus = { claimId, status -> vm.setClaimStatus(claimId, status) },
                                    onDeleteClaim = { claimId -> vm.removeClaim(claimId) }
                                )
                            }

                            composable<AppRoute.AddEditClaim> { entry ->
                                val route = entry.toRoute<AppRoute.AddEditClaim>()
                                AddEditClaimScreen(
                                    state = state,
                                    claimId = route.claimId,
                                    initialBrandId = route.initialBrandId,
                                    prefillTitle = route.prefillTitle,
                                    prefillAmount = route.prefillAmount,
                                    onBack = { navController.popBackStack() },
                                    onSave = { claim -> vm.saveClaim(claim) }
                                )
                            }

                            composable<AppRoute.InstallmentDetail> { entry ->
                                val route = entry.toRoute<AppRoute.InstallmentDetail>()
                                InstallmentDetailScreen(
                                    saleId = route.saleId,
                                    state = state,
                                    onBack = { navController.popBackStack() },
                                    onEditSale = { id ->
                                        navController.navigate(AppRoute.AddEditInstallmentSale(saleId = id))
                                    },
                                    onDeleteSale = { id -> vm.removeInstallmentSale(id) },
                                    onRecordReceipt = { saleId -> navController.navigate(AppRoute.RecordReceipt(saleId)) },
                                    onDeleteReceipt = { saleId, receiptId -> vm.removeSettlementReceipt(saleId, receiptId) },
                                    onOpenPartners = { navController.navigate(AppRoute.Partners) }
                                )
                            }

                            composable<AppRoute.AddEditInstallmentSale> { entry ->
                                val route = entry.toRoute<AppRoute.AddEditInstallmentSale>()
                                val scannedImei by entry.savedStateHandle
                                    .getStateFlow<String?>("scanned_emi_imei", null)
                                    .collectAsStateWithLifecycle()
                                AddInstallmentSaleScreen(
                                    state = state,
                                    saleId = route.saleId,
                                    initialBrandId = route.initialBrandId,
                                    initialPartnerId = route.initialPartnerId,
                                    initialImei = route.initialImei,
                                    initialLiftingId = route.initialLiftingId,
                                    scannedImei = scannedImei,
                                    onConsumeScannedImei = {
                                        entry.savedStateHandle.remove<String>("scanned_emi_imei")
                                    },
                                    onScanImei = {
                                        navController.navigate(
                                            AppRoute.BarcodeScanner(
                                                mode = "IMEI",
                                                returnKey = "scanned_emi_imei"
                                            )
                                        )
                                    },
                                    onBack = { navController.popBackStack() },
                                    onSave = { sale, syncTarget ->
                                        vm.saveInstallmentSale(sale, syncTarget)
                                    }
                                )
                            }

                            composable<AppRoute.RecordReceipt> { entry ->
                                val route = entry.toRoute<AppRoute.RecordReceipt>()
                                RecordReceiptScreen(
                                    saleId = route.saleId,
                                    state = state,
                                    onBack = { navController.popBackStack() },
                                    onSaveReceipt = { saleId, receipt -> vm.recordSettlementReceipt(saleId, receipt) }
                                )
                            }

                            composable<AppRoute.Partners> {
                                PartnersScreen(
                                    onBack = { navController.popBackStack() },
                                    onCreateSaleForPartner = { brandId, partnerId ->
                                        navController.navigate(
                                            AppRoute.AddEditInstallmentSale(
                                                initialBrandId = brandId,
                                                initialPartnerId = partnerId
                                            )
                                        )
                                    }
                                )
                            }

                            composable<AppRoute.Reports> {
                                ReportsScreen(
                                    state = state,
                                    onBack = { navController.popBackStack() },
                                    onOpenProfitLoss = { navController.navigate(AppRoute.ProfitLoss(initialTab = 0)) }
                                )
                            }

                            composable<AppRoute.Settings> {
                                SettingsScreen(
                                    state = state,
                                    onBack = { navController.popBackStack() },
                                    onBackupJson = {
                                        vm.backupJson { res ->
                                            res.onSuccess { name -> showMessage("ব্যাকআপ তৈরি হয়েছে: $name") }
                                                .onFailure { showMessage("কাজটি হয়নি: ${it.message}") }
                                        }
                                    },
                                    onBackupDatabase = {
                                        vm.backupDatabase { res ->
                                            res.onSuccess { showMessage("ডাটাবেজ কপি তৈরি হয়েছে") }
                                                .onFailure { showMessage("কাজটি হয়নি: ${it.message}") }
                                        }
                                    },
                                    onExportCsv = {
                                        vm.exportCsv { res ->
                                            res.onFailure { showMessage("কাজটি হয়নি: ${it.message}") }
                                        }
                                    },
                                    onExportProfitLossCsv = {
                                        vm.exportProfitLossCsv { res ->
                                            res.onFailure { showMessage("কাজটি হয়নি: ${it.message}") }
                                        }
                                    },
                                    onPickRestoreUri = { uri, onParsed ->
                                        vm.readBackupFromUri(uri, onParsed)
                                    },
                                    onConfirmRestore = { parsed ->
                                        vm.restoreParsedBackup(parsed) { res ->
                                            res.onSuccess { showMessage("রিস্টোর সম্পন্ন হয়েছে — সব ডেটা ব্যাকআপ থেকে এসেছে") }
                                                .onFailure { showMessage("কাজটি হয়নি: ${it.message}") }
                                        }
                                    },
                                    onClearAllData = {
                                        vm.clearAllData {
                                            showMessage("সব ডেটা রিসেট হয়েছে")
                                        }
                                    },
                                    onShowMessage = ::showMessage
                                )
                            }

                            composable<AppRoute.ShopProfile> {
                                ShopProfileScreen(
                                    currentProfile = state.shopProfile,
                                    onBack = { navController.popBackStack() },
                                    onSave = { profile ->
                                        vm.saveShopProfile(profile)
                                        showMessage("দোকানের প্রোফাইল সংরক্ষণ হয়েছে")
                                    }
                                )
                            }

                            composable<AppRoute.HelpGuide> {
                                HelpGuideScreen(
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable<AppRoute.GlobalSearch> { entry ->
                                val route = entry.toRoute<AppRoute.GlobalSearch>()
                                val scannedQuery by entry.savedStateHandle
                                    .getStateFlow<String?>("scanned_global_query", null)
                                    .collectAsStateWithLifecycle()
                                GlobalSearchScreen(
                                    state = state,
                                    initialQuery = route.initialQuery,
                                    scannedQuery = scannedQuery,
                                    onConsumeScannedQuery = {
                                        entry.savedStateHandle.remove<String>("scanned_global_query")
                                    },
                                    onScanSearch = {
                                        navController.navigate(
                                            AppRoute.BarcodeScanner(
                                                mode = "ALL",
                                                returnKey = "scanned_global_query"
                                            )
                                        )
                                    },
                                    onBack = { navController.popBackStack() },
                                    onOpenBrand = { brandId -> navController.navigate(AppRoute.BrandDetail(brandId)) },
                                    onOpenDailySales = { navController.navigate(AppRoute.DailySales) },
                                    onOpenInstallment = { saleId -> navController.navigate(AppRoute.InstallmentDetail(saleId)) },
                                    onOpenIncentives = { navController.navigate(AppRoute.Incentives) },
                                    onOpenClaims = { navController.navigate(AppRoute.Claims()) }
                                )
                            }

                            composable<AppRoute.BarcodeScanner> { entry ->
                                val route = entry.toRoute<AppRoute.BarcodeScanner>()
                                BarcodeScannerScreen(
                                    state = state,
                                    initialMode = route.mode,
                                    isReturnMode = !route.returnKey.isNullOrBlank(),
                                    onBack = { navController.popBackStack() },
                                    onReturnScannedCode = route.returnKey?.let { key ->
                                        { code ->
                                            navController.previousBackStackEntry?.savedStateHandle?.set(key, code)
                                            navController.popBackStack()
                                        }
                                    },
                                    onSaveScanRecord = { record -> vm.saveScanRecord(record) },
                                    onOpenHistory = { navController.navigate(AppRoute.ScanHistory(initialTab = 0)) },
                                    onAddDailySaleWithImei = { imei ->
                                        navController.navigate(AppRoute.AddEditSale(initialImei = imei))
                                    },
                                    onAddInstallmentWithImei = { imei ->
                                        navController.navigate(AppRoute.AddEditInstallmentSale(initialImei = imei))
                                    },
                                    onOpenSearchWithQuery = { q ->
                                        navController.navigate(AppRoute.GlobalSearch(initialQuery = q))
                                    },
                                    onOpenDuplicateSale = { saleId, isInstallment ->
                                        if (isInstallment) {
                                            navController.navigate(AppRoute.InstallmentDetail(saleId))
                                        } else {
                                            navController.navigate(AppRoute.AddEditSale(saleId = saleId))
                                        }
                                    },
                                    onShowMessage = ::showMessage
                                )
                            }

                            composable<AppRoute.ScanHistory> { entry ->
                                val route = entry.toRoute<AppRoute.ScanHistory>()
                                ScanHistoryAndGeneratorScreen(
                                    state = state,
                                    initialTab = route.initialTab,
                                    onBack = { navController.popBackStack() },
                                    onOpenScanner = { navController.navigate(AppRoute.BarcodeScanner()) },
                                    onAddDailySale = { imei ->
                                        navController.navigate(AppRoute.AddEditSale(initialImei = imei))
                                    },
                                    onAddInstallment = { imei ->
                                        navController.navigate(AppRoute.AddEditInstallmentSale(initialImei = imei))
                                    },
                                    onSearchCode = { q ->
                                        navController.navigate(AppRoute.GlobalSearch(initialQuery = q))
                                    },
                                    onDeleteRecord = { id ->
                                        vm.removeScanRecord(id)
                                        showMessage("স্ক্যান রেকর্ড মুছে ফেলা হয়েছে")
                                    },
                                    onClearHistory = {
                                        vm.clearScanHistory()
                                        showMessage("স্ক্যান হিস্ট্রি পরিষ্কার করা হয়েছে")
                                    },
                                    onExportCsv = {
                                        vm.exportScanHistoryCsv { res ->
                                            res.onFailure { showMessage("কাজটি হয়নি: ${it.message}") }
                                        }
                                    },
                                    onShowMessage = ::showMessage
                                )
                            }

                            composable<AppRoute.ProfitLoss> { entry ->
                                val route = entry.toRoute<AppRoute.ProfitLoss>()
                                ProfitLossScreen(
                                    state = state,
                                    initialTab = route.initialTab,
                                    initialBrandFilter = route.brandId,
                                    onBack = { navController.popBackStack() },
                                    onEditDailySale = { saleId ->
                                        navController.navigate(AppRoute.AddEditSale(saleId = saleId))
                                    },
                                    onEditInstallmentSale = { saleId ->
                                        navController.navigate(AppRoute.AddEditInstallmentSale(saleId = saleId))
                                    },
                                    onAddLifting = { brandId ->
                                        navController.navigate(AppRoute.AddEditLifting(initialBrandId = brandId))
                                    },
                                    onEditLifting = { liftingId ->
                                        navController.navigate(AppRoute.AddEditLifting(liftingId = liftingId))
                                    },
                                    onDeleteLifting = { liftingId ->
                                        vm.removeLiftingBatch(liftingId)
                                    },
                                    onAddSaleFromLifting = { liftingId, isInstallment ->
                                        if (isInstallment) {
                                            navController.navigate(AppRoute.AddEditInstallmentSale(initialLiftingId = liftingId))
                                        } else {
                                            navController.navigate(AppRoute.AddEditSale(initialLiftingId = liftingId))
                                        }
                                    },
                                    onAddOfferAction = { brandId ->
                                        navController.navigate(AppRoute.AddEditOfferAction(initialBrandId = brandId))
                                    },
                                    onEditOfferAction = { actionId ->
                                        navController.navigate(AppRoute.AddEditOfferAction(actionId = actionId))
                                    },
                                    onDeleteOfferAction = { actionId ->
                                        vm.removeOfferAction(actionId)
                                    },
                                    onUpdateOfferActionStatus = { action, newStatus ->
                                        vm.saveOfferAction(action.copy(status = newStatus))
                                    },
                                    onOpenBrand = { brandId ->
                                        navController.navigate(AppRoute.BrandDetail(brandId))
                                    },
                                    onExportCsv = {
                                        vm.exportProfitLossCsv { res ->
                                            res.onFailure { showMessage("কাজটি হয়নি: ${it.message}") }
                                        }
                                    },
                                    onShowMessage = ::showMessage
                                )
                            }

                            composable<AppRoute.AddEditLifting> { entry ->
                                val route = entry.toRoute<AppRoute.AddEditLifting>()
                                AddEditLiftingScreen(
                                    state = state,
                                    liftingId = route.liftingId,
                                    initialBrandId = route.initialBrandId,
                                    onBack = { navController.popBackStack() },
                                    onSave = { batch ->
                                        vm.saveLiftingBatch(batch)
                                        showMessage("লিফটিং ব্যাচ সংরক্ষণ হয়েছে")
                                    }
                                )
                            }

                            composable<AppRoute.AddEditOfferAction> { entry ->
                                val route = entry.toRoute<AppRoute.AddEditOfferAction>()
                                AddEditOfferActionScreen(
                                    state = state,
                                    actionId = route.actionId,
                                    initialBrandId = route.initialBrandId,
                                    onBack = { navController.popBackStack() },
                                    onSave = { action ->
                                        vm.saveOfferAction(action)
                                        showMessage("অফার অ্যাকশন সংরক্ষণ হয়েছে")
                                    }
                                )
                            }
                        }
                    }
                }
            }
        } else if (!showSplash) {
            Scaffold(
                containerColor = AppColors.Background,
                contentWindowInsets = WindowInsets.navigationBars
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        CircularProgressIndicator(color = AppColors.Primary)
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = stringResource(R.string.loading_data),
                            color = AppColors.TextSecondary
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = showSplash,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            SplashScreen(
                shopName = state.shopProfile.shopName.ifBlank { stringResource(R.string.brand_title) },
                isDataReady = !state.isLoading,
                onSplashFinished = { showSplash = false }
            )
        }
    }
}
