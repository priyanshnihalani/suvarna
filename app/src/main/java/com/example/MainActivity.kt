package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import com.example.ui.components.EditorialBackground
import com.example.ui.components.EditorialBottomNavigation
import com.example.ui.components.EditorialNavItem
import com.example.ui.screens.AccountsScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CustomerDetailScreen
import com.example.ui.screens.GoldCalculatorScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.InventoryScreen
import com.example.ui.screens.LedgerDetailDialog
import com.example.ui.screens.MakerDetailScreen
import com.example.ui.screens.NewSaleScreen
import com.example.ui.screens.OrdersScreen
import com.example.ui.screens.PeopleScreen
import com.example.ui.screens.PurchaseHistoryScreen
import com.example.ui.screens.RepairsScreen
import com.example.ui.screens.ReturnExchangeScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.LavenderInk
import com.example.ui.theme.LavenderSurface
import com.example.ui.theme.SoftLilac
import com.example.ui.theme.StatusNegative
import com.example.ui.theme.StatusNegativeContainer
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
    const val REPAIRS = "repairs"
    const val ORDERS = "orders"
    const val PURCHASES = "purchases"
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
            statusBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT,
            ),
            navigationBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT,
            ),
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

    var peopleInitialTab by remember { mutableIntStateOf(1) }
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
            EditorialNavItem(SuvarnaRoutes.HOME, "Home", Icons.Outlined.Home, Icons.Filled.Home, "nav_home"),
            EditorialNavItem(SuvarnaRoutes.GOLD, "Calc", Icons.Outlined.Calculate, Icons.Filled.Calculate, "nav_gold"),
            EditorialNavItem(SuvarnaRoutes.PEOPLE, "Khata", Icons.Outlined.Groups, Icons.Filled.Groups, "nav_people"),
            EditorialNavItem(SuvarnaRoutes.INVENTORY, "Vault", Icons.Outlined.Diamond, Icons.Filled.Diamond, "nav_inventory"),
            EditorialNavItem(SuvarnaRoutes.ACCOUNTS, "Ledger", Icons.Outlined.AccountBalance, Icons.Filled.AccountBalance, "nav_accounts"),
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

    EditorialBackground {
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
                        onOpenRepairs = { navController.navigate(SuvarnaRoutes.REPAIRS) },
                        onOpenOrders = { navController.navigate(SuvarnaRoutes.ORDERS) },
                        onOpenPurchases = { navController.navigate(SuvarnaRoutes.PURCHASES) },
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
                        onAddInventoryItem = { code, name, cat, metal, img, gross, net, touch, making, cost, status, ref, onDone ->
                            viewModel.addInventoryItem(
                                code, name, cat, metal, img, gross, net, touch, making, cost, status, ref, onDone
                            )
                        },
                        onUpdateInventoryItem = { itemId, name, cat, metal, img, gross, net, touch, making, cost, status, ref, onDone ->
                            viewModel.updateInventoryItem(
                                itemId, name, cat, metal, img, gross, net, touch, making, cost, status, ref, onDone
                            )
                        },
                        onDeleteInventoryItem = { itemId, onDone ->
                            viewModel.deleteInventoryItem(itemId, onDone)
                        },
                        onUpdateStatus = { itemId, newStatus ->
                            viewModel.updateInventoryStatus(itemId, newStatus)
                        },
                        onOpenRepairs = { navController.navigate(SuvarnaRoutes.REPAIRS) },
                    )
                }

                composable(SuvarnaRoutes.ACCOUNTS) {
                    AccountsScreen(
                        uiState = uiState,
                        openExpenseSheetTrigger = triggerAddExpense,
                        onConsumeExpenseTrigger = { triggerAddExpense = false },
                        onOpenNewSale = { navController.navigate(SuvarnaRoutes.newSale()) },
                        onOpenReturns = { navController.navigate(SuvarnaRoutes.RETURNS) },
                        onOpenOrders = { navController.navigate(SuvarnaRoutes.ORDERS) },
                        onOpenPurchases = { navController.navigate(SuvarnaRoutes.PURCHASES) },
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
                        onUpdateMaker = { id, name, phone, addr, sg, sc, notes, onUpdated ->
                            viewModel.updateMaker(id, name, phone, addr, sg, sc, notes, onUpdated)
                        },
                        onDeleteMaker = { id, onDeleted ->
                            viewModel.deleteMaker(id, onDeleted)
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
                        onUpdateCustomer = { id, fullName, phone, addr, notes, onUpdated ->
                            viewModel.updateCustomer(id, fullName, phone, addr, notes, onUpdated)
                        },
                        onDeleteCustomer = { id, onDeleted ->
                            viewModel.deleteCustomer(id, onDeleted)
                        },
                        onUpdateInvoice = { inv, paid, method, notes, onUpdated ->
                            viewModel.updateSaleInvoice(inv, paid, method, notes, onUpdated)
                        },
                        onDeleteInvoice = { saleId, onDeleted ->
                            viewModel.deleteSaleInvoice(saleId, onDeleted)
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
                        onRecordSale = { custId, custName, goldRate, silverRate, items, paid, method, notes, exMetal, exDesc, exWt, exTouch, exRate, exVal, exItems, onSaved ->
                            viewModel.recordSale(
                                customerId = custId,
                                customerName = custName,
                                goldRatePerGram = goldRate,
                                silverRatePerGram = silverRate,
                                items = items,
                                amountPaidInr = paid,
                                paymentMethod = method,
                                notes = notes,
                                exchangeMetalType = exMetal,
                                exchangeDescription = exDesc,
                                exchangeWeightGrams = exWt,
                                exchangePurityTouch = exTouch,
                                exchangeRatePerGram = exRate,
                                exchangeValueInr = exVal,
                                exchangeItems = exItems,
                                onSaved = onSaved,
                            )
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

                composable(SuvarnaRoutes.REPAIRS) {
                    RepairsScreen(
                        uiState = uiState,
                        showBackArrow = true,
                        onBack = { navController.popBackStack() },
                        onAddRepair = { itemName, cat, custId, custName, custPhone, makerId, makerName, recW, retW, purity, custCharge, custPaid, makerCharge, makerPaid, status, issue, notes, img, onDone ->
                            viewModel.addRepairItem(
                                itemName, cat, custId, custName, custPhone, makerId, makerName,
                                recW, retW, purity, custCharge, custPaid, makerCharge, makerPaid,
                                status, issue, notes, img, onDone,
                            )
                        },
                        onUpdateRepair = { existing, itemName, cat, custId, custName, custPhone, makerId, makerName, recW, retW, purity, custCharge, custPaid, makerCharge, makerPaid, status, issue, notes, img, onDone ->
                            viewModel.updateRepairItem(
                                existing.id, itemName, cat, custId, custName, custPhone, makerId, makerName,
                                recW, retW, purity, custCharge, custPaid, makerCharge, makerPaid,
                                status, issue, notes, img, existing, onDone,
                            )
                        },
                        onTransitionStatus = { repair, newStatus, makerId, makerName, retW, custPaid, makerPaid, onDone ->
                            viewModel.transitionRepairStatus(
                                repair, newStatus, makerId, makerName, retW, custPaid, makerPaid, onDone,
                            )
                        },
                        onDeleteRepair = { id, onDone ->
                            viewModel.deleteRepairItem(id, onDone)
                        },
                    )
                }

                composable(SuvarnaRoutes.ORDERS) {
                    OrdersScreen(
                        uiState = uiState,
                        onBack = { navController.popBackStack() },
                        onAddOrder = { custId, custName, custPhone, deliveryMs, goldRate, silverRate, items, advPaid, advMethod, exMetal, exDesc, exWt, exTouch, exRate, exVal, exItems, makerName, notes, onSaved ->
                            viewModel.addCustomerOrder(
                                customerId = custId,
                                customerName = custName,
                                customerPhone = custPhone,
                                expectedDeliveryMillis = deliveryMs,
                                goldRatePerGram = goldRate,
                                silverRatePerGram = silverRate,
                                items = items,
                                advancePaidInr = advPaid,
                                advancePaymentMethod = advMethod,
                                exchangeMetalType = exMetal,
                                exchangeDescription = exDesc,
                                exchangeWeightGrams = exWt,
                                exchangePurityTouch = exTouch,
                                exchangeRatePerGram = exRate,
                                exchangeValueInr = exVal,
                                assignedMakerName = makerName,
                                notes = notes,
                                exchangeItems = exItems,
                                onSaved = onSaved,
                            )
                        },
                        onUpdateOrder = { orderId, custId, custName, custPhone, deliveryMs, goldRate, silverRate, items, advPaid, advMethod, exMetal, exDesc, exWt, exTouch, exRate, exVal, exItems, makerName, notes, status, onUpdated ->
                            viewModel.updateCustomerOrder(
                                orderId = orderId,
                                customerId = custId,
                                customerName = custName,
                                customerPhone = custPhone,
                                expectedDeliveryMillis = deliveryMs,
                                goldRatePerGram = goldRate,
                                silverRatePerGram = silverRate,
                                items = items,
                                advancePaidInr = advPaid,
                                advancePaymentMethod = advMethod,
                                exchangeMetalType = exMetal,
                                exchangeDescription = exDesc,
                                exchangeWeightGrams = exWt,
                                exchangePurityTouch = exTouch,
                                exchangeRatePerGram = exRate,
                                exchangeValueInr = exVal,
                                assignedMakerName = makerName,
                                notes = notes,
                                status = status,
                                exchangeItems = exItems,
                                onUpdated = onUpdated,
                            )
                        },
                        onTransitionStatus = { orderId, newStatus ->
                            viewModel.transitionOrderStatus(orderId, newStatus)
                        },
                        onDeleteOrder = { orderId ->
                            viewModel.deleteCustomerOrder(orderId)
                        },
                    )
                }

                composable(SuvarnaRoutes.PURCHASES) {
                    PurchaseHistoryScreen(
                        uiState = uiState,
                        onBack = { navController.popBackStack() },
                        onNewSale = { navController.navigate(SuvarnaRoutes.newSale()) },
                        onUpdateSale = { sale, paid, method, notes ->
                            viewModel.updateSaleInvoice(sale, paid, method, notes)
                        },
                        onDeleteSale = { saleId ->
                            viewModel.deleteSaleInvoice(saleId)
                        },
                    )
                }

                composable(SuvarnaRoutes.SETTINGS) {
                    SettingsScreen(
                        uiState = uiState,
                        userEmail = userEmail,
                        onBack = { navController.popBackStack() },
                        onSaveProfile = { shop, owner, phone, addr, goldRate, silverRate, wp, cp, rm ->
                            viewModel.updateShopProfile(shop, owner, phone, addr, goldRate, silverRate, wp, cp, rm)
                        },
                        onUpdateLogo = { logoUri ->
                            viewModel.updateShopLogo(logoUri)
                        },
                        onBuildBackupJson = { viewModel.buildBackupExportJson() },
                        onLoadDemoWorkspace = { viewModel.loadDemoWorkspace() },
                        onSignOut = {
                            signOutSuvarna(credentialManager, scope)
                        },
                    )
                }
            }

            // Minimal Light Editorial Bottom Navigation
            if (showBottomBar) {
                EditorialBottomNavigation(
                    items = navItems,
                    selectedRoute = currentRoute,
                    onSelect = { navigateTopLevel(it) },
                    modifier = Modifier.align(Alignment.BottomCenter),
                )
            }

            // Crisp top status banner
            val bannerText = statusBanner ?: uiState.errorMessage
            if (!bannerText.isNullOrBlank()) {
                val isError = uiState.errorMessage != null && statusBanner == null
                Row(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(horizontal = 22.dp, vertical = 12.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(com.example.ui.theme.PureSurface)
                        .border(
                            1.dp,
                            if (isError) StatusNegative else SoftLilac,
                            RoundedCornerShape(12.dp),
                        )
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = bannerText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isError) StatusNegative else TextPrimary,
                        modifier = Modifier.weight(1f),
                    )
                    if (isError) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Dismiss",
                            style = MaterialTheme.typography.labelMedium,
                            color = LavenderInk,
                            modifier = Modifier.clickable { viewModel.clearBanner() },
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
            onUpdateEntry = { orig, personName, jobRef, goldW, purity, cash, method, category, notes, onDone ->
                viewModel.updateLedgerEntry(
                    orig, personName, jobRef, goldW, purity, cash, method, category, notes, onDone,
                )
            },
            onDeleteEntry = { entryId, onDone ->
                viewModel.deleteLedgerEntry(entryId, onDone)
            },
        )
    }
}
