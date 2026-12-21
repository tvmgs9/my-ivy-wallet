package com.ivy

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.EventRepeat
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ivy.base.model.TransactionType
import com.ivy.data.model.Account
import com.ivy.data.model.Category
import com.ivy.data.model.Expense
import com.ivy.data.model.Income
import com.ivy.data.model.Transfer
import com.ivy.wallet.ui.AccountEditorDialog
import com.ivy.wallet.ui.AccountsTab
import com.ivy.wallet.ui.BudgetEditorDialog
import com.ivy.wallet.ui.CalculatorEntryDialog
import com.ivy.wallet.ui.CategoriesAndBudgetsTab
import com.ivy.wallet.ui.CategoryEditorDialog
import com.ivy.wallet.ui.HomeTab
import com.ivy.wallet.ui.LoanEditorDialog
import com.ivy.wallet.ui.PeriodFilter
import com.ivy.wallet.ui.PlannedAndLoansTab
import com.ivy.wallet.ui.PlannedPaymentEditorDialog
import com.ivy.wallet.ui.SettingsTab
import com.ivy.wallet.ui.StatisticsTab
import com.ivy.wallet.ui.TransactionDraft
import com.ivy.wallet.ui.TransactionsTab
import com.ivy.wallet.ui.WalletTab
import com.ivy.wallet.ui.WalletViewModel
import com.ivy.wallet.ui.components.formatMoney
import com.ivy.wallet.ui.components.formatPeriodLabel
import com.ivy.wallet.ui.i18n.LocalAppLanguage
import com.ivy.wallet.ui.i18n.LocalAppStrings
import com.ivy.wallet.ui.theme.MonefyColors
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IvyWalletShell(
    viewModel: WalletViewModel,
    initialTransactionType: TransactionType?,
    onConsumeInitialTransactionType: () -> Unit,
    onOpenUrl: (String) -> Unit,
) {
    val state by viewModel.uiState.collectAsState()
    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current
    val snackbarHostState = remember { SnackbarHostState() }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    var categoriesSubTab by remember { mutableIntStateOf(0) }
    var plannedSubTab by remember { mutableIntStateOf(0) }
    var showAccountMenu by remember { mutableStateOf(false) }

    var txDraft by remember { mutableStateOf<TransactionDraft?>(null) }
    var editingAccount by remember { mutableStateOf<Account?>(null) }
    var showAccountDialog by remember { mutableStateOf(false) }
    var editingCategory by remember { mutableStateOf<Category?>(null) }
    var showCategoryDialog by remember { mutableStateOf(false) }
    var showBudgetDialog by remember { mutableStateOf(false) }
    var showLoanDialog by remember { mutableStateOf(false) }
    var showPlannedDialog by remember { mutableStateOf(false) }

    LaunchedEffect(initialTransactionType, state.accounts) {
        if (initialTransactionType != null && !state.isLoading) {
            txDraft = TransactionDraft(
                type = initialTransactionType,
                accountId = state.selectedAccountId ?: state.accounts.firstOrNull()?.account?.id?.value,
            )
            onConsumeInitialTransactionType()
        }
    }

    LaunchedEffect(state.errorMessage, state.syncStatusMessage) {
        val msg = state.errorMessage ?: state.syncStatusMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearMessage()
        }
    }

    BackHandler(enabled = drawerState.isOpen || state.selectedTab != WalletTab.HOME) {
        if (drawerState.isOpen) {
            scope.launch { drawerState.close() }
        } else {
            viewModel.selectTab(WalletTab.HOME)
        }
    }

    val selectedAccountName = state.selectedAccountId?.let { id ->
        state.accounts.firstOrNull { it.account.id.value == id }?.account?.name?.value
    } ?: strings.allAccounts

    val topBarTitle = when (state.selectedTab) {
        WalletTab.HOME -> strings.appName
        WalletTab.TRANSACTIONS -> strings.navTransactions
        WalletTab.ACCOUNTS -> strings.navAccounts
        WalletTab.CATEGORIES -> if (categoriesSubTab == 0) strings.navCategories else strings.budgets
        WalletTab.STATISTICS -> strings.navStatistics
        WalletTab.PLANNED -> if (plannedSubTab == 0) strings.plannedPayments else strings.loans
        WalletTab.SETTINGS -> strings.navSettings
    }

    fun openTab(tab: WalletTab) {
        viewModel.selectTab(tab)
        scope.launch { drawerState.close() }
    }

    fun openTxEditorFor(trn: com.ivy.data.model.Transaction) {
        txDraft = when (trn) {
            is Income -> TransactionDraft(
                id = trn.id.value,
                type = TransactionType.INCOME,
                amount = trn.value.amount.value.toString(),
                title = trn.title?.value.orEmpty(),
                description = trn.description?.value.orEmpty(),
                accountId = trn.account.value,
                categoryId = trn.category?.value,
                dateTime = trn.time,
            )
            is Expense -> TransactionDraft(
                id = trn.id.value,
                type = TransactionType.EXPENSE,
                amount = trn.value.amount.value.toString(),
                title = trn.title?.value.orEmpty(),
                description = trn.description?.value.orEmpty(),
                accountId = trn.account.value,
                categoryId = trn.category?.value,
                dateTime = trn.time,
            )
            is Transfer -> TransactionDraft(
                id = trn.id.value,
                type = TransactionType.TRANSFER,
                amount = trn.fromValue.amount.value.toString(),
                title = trn.title?.value.orEmpty(),
                description = trn.description?.value.orEmpty(),
                accountId = trn.fromAccount.value,
                toAccountId = trn.toAccount.value,
                dateTime = trn.time,
            )
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = MaterialTheme.colorScheme.surface,
            ) {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    // Monefy-themed green drawer header
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(MonefyColors.PrimaryGreen, MonefyColors.DarkGreen)
                                )
                            )
                            .statusBarsPadding()
                            .padding(horizontal = 20.dp, vertical = 22.dp),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = strings.appName,
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                            )
                            Text(
                                text = if (state.hideBalance) {
                                    "${strings.totalBalance}: ••••••"
                                } else {
                                    "${strings.totalBalance}: ${formatMoney(state.totalBalance, state.displayCurrency, language)}"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White.copy(alpha = 0.92f),
                            )
                            Text(
                                text = formatPeriodLabel(state.periodFilter, state.anchorDate, language),
                                style = MaterialTheme.typography.labelMedium,
                                color = MonefyColors.Yellow,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }

                    // Period filter chips directly inside the side drawer (matching Monefy!)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        listOf(
                            PeriodFilter.DAY to strings.periodDay,
                            PeriodFilter.WEEK to strings.periodWeek,
                            PeriodFilter.MONTH to strings.periodMonth,
                            PeriodFilter.YEAR to strings.periodYear,
                        ).forEach { (filter, label) ->
                            FilterChip(
                                selected = state.periodFilter == filter,
                                onClick = { viewModel.setPeriodFilter(filter) },
                                label = { Text(label, maxLines = 1) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MonefyColors.PrimaryGreen.copy(alpha = 0.25f),
                                    selectedLabelColor = MonefyColors.DarkGreen,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("period_chip_${filter.name.lowercase()}"),
                            )
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                    Spacer(modifier = Modifier.height(6.dp))

                    val navItems: List<Triple<WalletTab, String, ImageVector>> = listOf(
                        Triple(WalletTab.HOME, strings.navHome, Icons.Outlined.Home),
                        Triple(WalletTab.TRANSACTIONS, strings.navTransactions, Icons.Outlined.ReceiptLong),
                        Triple(WalletTab.ACCOUNTS, strings.navAccounts, Icons.Outlined.AccountBalanceWallet),
                        Triple(WalletTab.CATEGORIES, strings.navCategories, Icons.Outlined.Category),
                        Triple(WalletTab.STATISTICS, strings.navStatistics, Icons.Outlined.BarChart),
                        Triple(WalletTab.PLANNED, "${strings.navPlanned} / ${strings.navLoans}", Icons.Outlined.EventRepeat),
                        Triple(WalletTab.SETTINGS, strings.navSettings, Icons.Outlined.Settings),
                    )

                    navItems.forEach { (tab, label, icon) ->
                        NavigationDrawerItem(
                            label = { Text(label, fontWeight = FontWeight.SemiBold) },
                            icon = { Icon(icon, contentDescription = null) },
                            selected = state.selectedTab == tab,
                            onClick = { openTab(tab) },
                            colors = NavigationDrawerItemDefaults.colors(
                                selectedContainerColor = MonefyColors.SoftGreenTint,
                                selectedIconColor = MonefyColors.DarkGreen,
                                selectedTextColor = MonefyColors.DarkGreen,
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .padding(horizontal = 12.dp, vertical = 2.dp)
                                .testTag("drawer_nav_${tab.name.lowercase()}"),
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        },
    ) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MonefyColors.PrimaryGreen,
                        titleContentColor = Color.White,
                        navigationIconContentColor = Color.White,
                        actionIconContentColor = Color.White,
                    ),
                    navigationIcon = {
                        IconButton(
                            onClick = { scope.launch { drawerState.open() } },
                            modifier = Modifier.testTag("drawer_menu_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Menu,
                                contentDescription = strings.menu,
                            )
                        }
                    },
                    title = {
                        Box {
                            Column(
                                modifier = Modifier
                                    .clickable { showAccountMenu = true }
                                    .padding(vertical = 2.dp)
                                    .testTag("account_filter_dropdown_trigger"),
                            ) {
                                Text(
                                    text = topBarTitle,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = selectedAccountName,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White.copy(alpha = 0.92f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Icon(
                                        imageVector = Icons.Outlined.ArrowDropDown,
                                        contentDescription = strings.filterByAccount,
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                            DropdownMenu(
                                expanded = showAccountMenu,
                                onDismissRequest = { showAccountMenu = false },
                            ) {
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = strings.allAccounts,
                                            fontWeight = if (state.selectedAccountId == null) FontWeight.Bold else FontWeight.Normal,
                                        )
                                    },
                                    onClick = {
                                        viewModel.selectAccountFilter(null)
                                        showAccountMenu = false
                                    },
                                )
                                state.accounts.forEach { acc ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = "${acc.account.name.value} (${acc.account.asset.code})",
                                                fontWeight = if (state.selectedAccountId == acc.account.id.value) FontWeight.Bold else FontWeight.Normal,
                                            )
                                        },
                                        onClick = {
                                            viewModel.selectAccountFilter(acc.account.id.value)
                                            showAccountMenu = false
                                        },
                                    )
                                }
                            }
                        }
                    },
                    actions = {
                        // Quick Transfer shortcut (matching Monefy ⇄ icon)
                        IconButton(
                            onClick = {
                                txDraft = TransactionDraft(
                                    type = TransactionType.TRANSFER,
                                    accountId = state.selectedAccountId ?: state.accounts.firstOrNull()?.account?.id?.value,
                                )
                            },
                            modifier = Modifier.testTag("top_bar_transfer_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.SwapHoriz,
                                contentDescription = strings.transfer,
                            )
                        }
                        // Search shortcut (opens Transactions tab)
                        IconButton(
                            onClick = { viewModel.selectTab(WalletTab.TRANSACTIONS) },
                            modifier = Modifier.testTag("top_bar_search_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Search,
                                contentDescription = strings.searchHint,
                            )
                        }
                        // Settings shortcut
                        IconButton(
                            onClick = { viewModel.selectTab(WalletTab.SETTINGS) },
                            modifier = Modifier.testTag("open_settings_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Settings,
                                contentDescription = strings.settings,
                            )
                        }
                    },
                )
            },
            floatingActionButton = {
                when (state.selectedTab) {
                    WalletTab.ACCOUNTS, WalletTab.CATEGORIES, WalletTab.PLANNED, WalletTab.TRANSACTIONS -> {
                        FloatingActionButton(
                            onClick = {
                                when (state.selectedTab) {
                                    WalletTab.ACCOUNTS -> {
                                        editingAccount = null
                                        showAccountDialog = true
                                    }
                                    WalletTab.CATEGORIES -> {
                                        if (categoriesSubTab == 0) {
                                            editingCategory = null
                                            showCategoryDialog = true
                                        } else {
                                            showBudgetDialog = true
                                        }
                                    }
                                    WalletTab.PLANNED -> {
                                        if (plannedSubTab == 0) {
                                            showPlannedDialog = true
                                        } else {
                                            showLoanDialog = true
                                        }
                                    }
                                    WalletTab.TRANSACTIONS -> {
                                        txDraft = TransactionDraft(
                                            type = TransactionType.EXPENSE,
                                            accountId = state.selectedAccountId ?: state.accounts.firstOrNull()?.account?.id?.value,
                                        )
                                    }
                                    else -> Unit
                                }
                            },
                            containerColor = MonefyColors.PrimaryGreen,
                            contentColor = Color.White,
                            modifier = Modifier.testTag("primary_fab"),
                        ) {
                            Icon(imageVector = Icons.Outlined.Add, contentDescription = strings.add)
                        }
                    }
                    else -> Unit
                }
            },
        ) { padding ->
            Box(
                modifier = Modifier
                    .padding(padding),
            ) {
                if (state.isLoading) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 80.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(color = MonefyColors.PrimaryGreen)
                    }
                } else {
                    when (state.selectedTab) {
                        WalletTab.HOME -> HomeTab(
                            state = state,
                            onPreviousPeriod = viewModel::previousPeriod,
                            onNextPeriod = viewModel::nextPeriod,
                            onToggleHideBalance = viewModel::toggleHideBalance,
                            onQuickAdd = { type ->
                                txDraft = TransactionDraft(
                                    type = type,
                                    accountId = state.selectedAccountId ?: state.accounts.firstOrNull()?.account?.id?.value,
                                )
                            },
                            onEditTransaction = ::openTxEditorFor,
                            onDeleteTransaction = viewModel::deleteTransaction,
                            onGoToAccounts = { viewModel.selectTab(WalletTab.ACCOUNTS) },
                            onOpenTransactions = { viewModel.selectTab(WalletTab.TRANSACTIONS) },
                            onOpenStatistics = { viewModel.selectTab(WalletTab.STATISTICS) },
                        )
                        WalletTab.TRANSACTIONS -> TransactionsTab(
                            state = state,
                            onPreviousPeriod = viewModel::previousPeriod,
                            onNextPeriod = viewModel::nextPeriod,
                            onSearchChange = viewModel::setSearchQuery,
                            onEditTransaction = ::openTxEditorFor,
                            onDeleteTransaction = viewModel::deleteTransaction,
                        )
                        WalletTab.ACCOUNTS -> AccountsTab(
                            state = state,
                            onEditAccount = { acc ->
                                editingAccount = acc
                                showAccountDialog = true
                            },
                            onDeleteAccount = viewModel::deleteAccount,
                        )
                        WalletTab.CATEGORIES -> CategoriesAndBudgetsTab(
                            state = state,
                            selectedSubTab = categoriesSubTab,
                            onSelectSubTab = { categoriesSubTab = it },
                            onEditCategory = { cat ->
                                editingCategory = cat
                                showCategoryDialog = true
                            },
                            onDeleteCategory = viewModel::deleteCategory,
                            onDeleteBudget = viewModel::deleteBudget,
                        )
                        WalletTab.STATISTICS -> StatisticsTab(
                            state = state,
                            onPreviousPeriod = viewModel::previousPeriod,
                            onNextPeriod = viewModel::nextPeriod,
                        )
                        WalletTab.PLANNED -> PlannedAndLoansTab(
                            state = state,
                            selectedSubTab = plannedSubTab,
                            onSelectSubTab = { plannedSubTab = it },
                            onPayPlannedPayment = viewModel::payPlannedPayment,
                            onDeletePlannedPayment = viewModel::deletePlannedPayment,
                            onDeleteLoan = viewModel::deleteLoan,
                        )
                        WalletTab.SETTINGS -> SettingsTab(
                            state = state,
                            features = viewModel.features,
                            onSelectLanguage = viewModel::setLanguage,
                            onSelectCurrency = viewModel::setBaseCurrency,
                            onSelectTheme = viewModel::setTheme,
                            onSyncExchangeRates = viewModel::syncExchangeRates,
                            onOpenGitHub = { onOpenUrl("https://github.com/Ivy-Apps/ivy-wallet") },
                        )
                    }
                }
            }
        }
    }

    txDraft?.let { draft ->
        CalculatorEntryDialog(
            initialDraft = draft,
            accounts = state.accounts.map { it.account },
            categories = state.categories,
            onDismiss = { txDraft = null },
            onCreateCategoryQuick = {
                editingCategory = null
                showCategoryDialog = true
            },
            onSave = {
                viewModel.saveTransaction(it)
                txDraft = null
            },
        )
    }

    if (showAccountDialog) {
        AccountEditorDialog(
            initial = editingAccount,
            defaultCurrency = state.baseCurrency,
            onDismiss = { showAccountDialog = false },
            onSave = { id, name, currency, color, includeInBalance, iconId ->
                viewModel.saveAccount(id, name, currency, color, includeInBalance, iconId)
                showAccountDialog = false
            },
        )
    }

    if (showCategoryDialog) {
        CategoryEditorDialog(
            initial = editingCategory,
            onDismiss = { showCategoryDialog = false },
            onSave = { id, name, color, iconId ->
                viewModel.saveCategory(id, name, color, iconId)
                showCategoryDialog = false
            },
        )
    }

    if (showBudgetDialog) {
        BudgetEditorDialog(
            categories = state.categories,
            onDismiss = { showBudgetDialog = false },
            onSave = { name, amount, catId ->
                viewModel.saveBudget(name, amount, catId)
                showBudgetDialog = false
            },
        )
    }

    if (showLoanDialog) {
        LoanEditorDialog(
            onDismiss = { showLoanDialog = false },
            onSave = { name, amount, type, color, note ->
                viewModel.saveLoan(name, amount, type, color, note)
                showLoanDialog = false
            },
        )
    }

    if (showPlannedDialog) {
        PlannedPaymentEditorDialog(
            accounts = state.accounts.map { it.account },
            categories = state.categories,
            onDismiss = { showPlannedDialog = false },
            onSave = { title, amount, type, accId, catId, interval, oneTime ->
                viewModel.savePlannedPayment(title, amount, type, accId, catId, interval, oneTime)
                showPlannedDialog = false
            },
        )
    }
}
