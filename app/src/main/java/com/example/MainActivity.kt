package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Diamond
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.LedgerEntry
import com.example.data.SuvarnaRepository
import com.example.data.authStateFlow
import com.example.data.signOutSuvarna
import com.example.ui.components.GlassBottomNavigation
import com.example.ui.components.GlassNavItem
import com.example.ui.components.LiquidGlassBackground
import com.example.ui.screens.AccountsScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CustomerDetailScreen
import com.example.ui.screens.GoldCalculatorScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.InventoryScreen
import com.example.ui.screens.LedgerDetailDialog
import com.example.ui.screens.MakerDetailScreen
import com.example.ui.screens.NewSaleScreen
import com.example.ui.screens.PeopleScreen
import com.example.ui.screens.ReturnExchangeScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.MintHighlight
import com.example.ui.theme.StatusNegative
import com.example.ui.theme.SuvarnaTheme
import com.example.ui.theme.TextPrimary
import com.example.viewmodel.SuvarnaViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.delay

object SuvarnaRoutes {
    const val HOME = "home"
    const val GOLD = "gold"
    const val PEOPLE = "people"
    const val INVENTORY = "inventory"
    const val ACCOUNTS = "accounts"
    const val MAKER_DETAIL = "maker_detail/{makerId}"
    const val CUSTOMER_DETAIL = "customer_detail/{customerId}"
    const val NEW_SALE = "new_sale?customerId={customerId}"
    const val RETURNS = "returns"
    const val SETTINGS = "settings"

    fun makerDetail(id: String) = "maker_detail/$id"
    fun customerDetail(id: String) = "customer_detail/$id"
    fun newSale(customerId: String? = null) =
        if (customerId.isNullOrBlank()) "new_sale" else "new_sale?customerId=$customerId"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        setContent {
            SuvarnaTheme {
                SuvarnaRoot()
            }
        }
    }
}

@Composable
fun SuvarnaRoot() {
    val auth = Firebase.auth
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        AuthScreen(onAuthSuccess = { /* AuthStateListener drives navigation */ })
    } else {
        key(user.uid) {
            SuvarnaAuthenticatedShell(
                currentUserId = user.uid,
                userDisplayName = user.displayName ?: "Shop Owner",
                userEmail = user.email ?: "",
            )
        }
    }
}

@Composable
private fun SuvarnaAuthenticatedShell(
    currentUserId: String,
    userDisplayName: String,
    userEmail: String,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: SuvarnaViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                SuvarnaViewModel(
                    repository = SuvarnaRepository(db),
                    currentUserId = currentUserId,
                    initialOwnerName = userDisplayName,
                )
            }
        }
    )

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: SuvarnaRoutes.HOME

    var peopleInitialTab by remember { mutableIntStateOf(0) }
    var triggerAddCustomer by remember { mutableStateOf(false) }
    var triggerAddInventory by remember { mutableStateOf(false) }
    var triggerAddExpense by remember { mutableStateOf(false) }
    var inspectingLedgerEntry by remember { mutableStateOf<LedgerEntry?>(null) }

    LaunchedEffect(statusBanner) {
        if (statusBanner != null) {
            delay(3200)
            viewModel.clearBanner()
        }
    }

    val navItems = remember {
        listOf(
            GlassNavItem(SuvarnaRoutes.HOME, "Home", Icons.Outlined.Home, Icons.Filled.Home, "nav_home"),
            GlassNavItem(SuvarnaRoutes.GOLD, "Gold", Icons.Outlined.Calculate, Icons.Filled.Calculate, "nav_gold"),
            GlassNavItem(SuvarnaRoutes.PEOPLE, "People", Icons.Outlined.Groups, Icons.Filled.Groups, "nav_people"),
            GlassNavItem(SuvarnaRoutes.INVENTORY, "Inventory", Icons.Outlined.Diamond, Icons.Filled.Diamond, "nav_inventory"),
            GlassNavItem(SuvarnaRoutes.ACCOUNTS, "Accounts", Icons.Outlined.AccountBalance, Icons.Filled.AccountBalance, "nav_accounts"),
        )
    }

    val showBottomBar = currentRoute in setOf(
        SuvarnaRoutes.HOME,
        SuvarnaRoutes.GOLD,
        SuvarnaRoutes.PEOPLE,
        SuvarnaRoutes.INVENTORY,
        SuvarnaRoutes.ACCOUNTS,
    )

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(SuvarnaRoutes.HOME) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    LiquidGlassBackground {
        Box(modifier = Modifier.fillMaxSize()) {
            NavHost(
                navController = navController,
                startDestination = SuvarnaRoutes.HOME,
                modifier = Modifier.fillMaxSize(),
            ) {
                composable(SuvarnaRoutes.HOME) {
                    HomeScreen(
                        uiState = uiState,
                        onOpenCalculator = { navigateTopLevel(SuvarnaRoutes.GOLD) },
                        onOpenAddSale = { navController.navigate(SuvarnaRoutes.newSale()) },
                        onOpenAddCustomer = {
                            peopleInitialTab = 1
                            triggerAddCustomer = true
                            navigateTopLevel(SuvarnaRoutes.PEOPLE)
                        },
                        onOpenAddInventory = {
                            triggerAddInventory = true
                            navigateTopLevel(SuvarnaRoutes.INVENTORY)
                        },
                        onOpenMakerLedger = {
                            peopleInitialTab = 0
                            navigateTopLevel(SuvarnaRoutes.PEOPLE)
                        },
                        onOpenRecordExpense = {
                            triggerAddExpense = true
                            navigateTopLevel(SuvarnaRoutes.ACCOUNTS)
                        },
                        onOpenAllTransactions = { navigateTopLevel(SuvarnaRoutes.ACCOUNTS) },
                        onOpenSettings = { navController.navigate(SuvarnaRoutes.SETTINGS) },
                        onInspectLedgerEntry = { inspectingLedgerEntry = it },
                    )
                }

                composable(SuvarnaRoutes.GOLD) {
                    GoldCalculatorScreen(
                        uiState = uiState,
                        onOpenSettings = { navController.navigate(SuvarnaRoutes.SETTINGS) },
                    )
                }

                composable(SuvarnaRoutes.PEOPLE) {
                    PeopleScreen(
                        uiState = uiState,
                        initialTab = peopleInitialTab,
                        openAddCustomerSheet = triggerAddCustomer,
                        onConsumeAddCustomerTrigger = { triggerAddCustomer = false },
                        onSelectMaker = { id -> navController.navigate(SuvarnaRoutes.makerDetail(id)) },
                        onSelectCustomer = { id -> navController.navigate(SuvarnaRoutes.customerDetail(id)) },
                        onAddMaker = { name, phone, addr, sg, sc, notes, onDone ->
                            viewModel.addMaker(name, phone, addr, sg, sc, notes, onDone)
                        },
                        onAddCustomer = { fullName, phone, addr, notes, onDone ->
                            viewModel.addCustomer(fullName, phone, addr, notes) { onDone() }
                        },
                    )
                }

                composable(SuvarnaRoutes.INVENTORY) {
                    InventoryScreen(
                        uiState = uiState,
                        openAddSheetTrigger = triggerAddInventory,
                        onConsumeAddTrigger = { triggerAddInventory = false },
                        onAddInventoryItem = { code, name, cat, img, gross, net, touch, making, cost, status, ref, onDone ->
                            viewModel.addInventoryItem(
                                code, name, cat, img, gross, net, touch, making, cost, status, ref, onDone
                            )
                        },
                        onUpdateStatus = { itemId, newStatus ->
                            viewModel.updateInventoryStatus(itemId, newStatus)
                        },
                    )
                }

                composable(SuvarnaRoutes.ACCOUNTS) {
                    AccountsScreen(
                        uiState = uiState,
                        openExpenseSheetTrigger = triggerAddExpense,
                        onConsumeExpenseTrigger = { triggerAddExpense = false },
                        onOpenNewSale = { navController.navigate(SuvarnaRoutes.newSale()) },
                        onOpenReturns = { navController.navigate(SuvarnaRoutes.RETURNS) },
                        onRecordExpenseOrIncome = { isExp, title, cat, amt, method, notes, onDone ->
                            viewModel.recordExpenseOrIncome(isExp, title, cat, amt, method, notes, onDone)
                        },
                        onInspectEntry = { inspectingLedgerEntry = it },
                    )
                }

                composable(
                    route = SuvarnaRoutes.MAKER_DETAIL,
                    arguments = listOf(navArgument("makerId") { type = NavType.StringType }),
                ) { entry ->
                    val makerId = entry.arguments?.getString("makerId").orEmpty()
                    MakerDetailScreen(
                        makerId = makerId,
                        uiState = uiState,
                        onBack = { navController.popBackStack() },
                        onRecordTransaction = { maker, type, w, t, c, method, job, notes, onSaved ->
                            viewModel.recordMakerTransaction(maker, type, w, t, c, method, job, notes, onSaved)
                        },
                        onInspectEntry = { inspectingLedgerEntry = it },
                    )
                }

                composable(
                    route = SuvarnaRoutes.CUSTOMER_DETAIL,
                    arguments = listOf(navArgument("customerId") { type = NavType.StringType }),
                ) { entry ->
                    val customerId = entry.arguments?.getString("customerId").orEmpty()
                    CustomerDetailScreen(
                        customerId = customerId,
                        uiState = uiState,
                        onBack = { navController.popBackStack() },
                        onNewSaleForCustomer = { cid -> navController.navigate(SuvarnaRoutes.newSale(cid)) },
                        onOpenReturnExchange = { navController.navigate(SuvarnaRoutes.RETURNS) },
                        onRecordPayment = { cust, isAdv, amt, method, notes, onSaved ->
                            viewModel.recordCustomerPaymentOrAdvance(cust, isAdv, amt, method, notes, onSaved)
                        },
                        onFormatInvoiceShareText = { viewModel.formatInvoiceForSharing(it) },
                    )
                }

                composable(
                    route = SuvarnaRoutes.NEW_SALE,
                    arguments = listOf(
                        navArgument("customerId") {
                            type = NavType.StringType
                            nullable = true
                            defaultValue = null
                        }
                    ),
                ) { entry ->
                    val cid = entry.arguments?.getString("customerId")
                    NewSaleScreen(
                        uiState = uiState,
                        preselectedCustomerId = cid,
                        onBack = { navController.popBackStack() },
                        onCreateInlineCustomer = { fullName, phone, addr, notes, onCreated ->
                            viewModel.addCustomer(fullName, phone, addr, notes, onCreated)
                        },
                        onRecordSale = { custId, custName, rate, items, paid, method, notes, onSaved ->
                            viewModel.recordSale(custId, custName, rate, items, paid, method, notes, onSaved)
                        },
                        onFormatShareInvoice = { viewModel.formatInvoiceForSharing(it) },
                    )
                }

                composable(SuvarnaRoutes.RETURNS) {
                    ReturnExchangeScreen(
                        uiState = uiState,
                        onBack = { navController.popBackStack() },
                        onRecordReturn = { origSale, item, reason, refund, exchange, disp, onDone ->
                            viewModel.recordReturn(origSale, item, reason, refund, exchange, disp, onDone)
                        },
                    )
                }

                composable(SuvarnaRoutes.SETTINGS) {
                    SettingsScreen(
                        uiState = uiState,
                        userEmail = userEmail,
                        onBack = { navController.popBackStack() },
                        onSaveProfile = { shop, owner, phone, addr, rate, wp, cp, rm ->
                            viewModel.updateShopProfile(shop, owner, phone, addr, rate, wp, cp, rm)
                        },
                        onBuildBackupJson = { viewModel.buildBackupExportJson() },
                        onLoadDemoWorkspace = { viewModel.loadDemoWorkspace() },
                        onSignOut = {
                            signOutSuvarna(credentialManager, scope)
                        },
                    )
                }
            }

            // Floating Liquid Glass Bottom Navigation
            if (showBottomBar) {
                GlassBottomNavigation(
                    items = navItems,
                    selectedRoute = currentRoute,
                    onSelect = { navigateTopLevel(it) },
                    modifier = Modifier.align(Alignment.BottomCenter),
                )
            }

            // Non-intrusive top status toast banner
            val bannerText = statusBanner ?: uiState.errorMessage
            if (!bannerText.isNullOrBlank()) {
                val isError = uiState.errorMessage != null && statusBanner == null
                Row(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (isError) Color(0xEB3B1513) else Color(0xEB0E2E22))
                        .border(
                            1.dp,
                            if (isError) StatusNegative.copy(alpha = 0.6f) else EmeraldAccent.copy(alpha = 0.65f),
                            RoundedCornerShape(16.dp),
                        )
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = bannerText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isError) StatusNegative else MintHighlight,
                        modifier = Modifier.weight(1f),
                    )
                    if (isError) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Dismiss",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextPrimary,
                        )
                    }
                }
            }
        }
    }

    inspectingLedgerEntry?.let { entry ->
        LedgerDetailDialog(
            entry = entry,
            cfg = uiState.displayConfig,
            onDismiss = { inspectingLedgerEntry = null },
            onReverseEntry = { original, reason ->
                viewModel.reverseLedgerEntry(original, reason) {
                    inspectingLedgerEntry = null
                }
            },
        )
    }
}
