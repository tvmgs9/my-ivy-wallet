package com.ivy.wallet.ui

import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ivy.base.legacy.SharedPrefs
import com.ivy.base.legacy.Theme
import com.ivy.base.model.TransactionType
import com.ivy.data.db.dao.read.BudgetDao
import com.ivy.data.db.dao.read.LoanDao
import com.ivy.data.db.dao.read.PlannedPaymentRuleDao
import com.ivy.data.db.dao.read.SettingsDao
import com.ivy.data.db.dao.write.WriteBudgetDao
import com.ivy.data.db.dao.write.WriteLoanDao
import com.ivy.data.db.dao.write.WritePlannedPaymentRuleDao
import com.ivy.data.db.dao.write.WriteSettingsDao
import com.ivy.data.db.entity.BudgetEntity
import com.ivy.data.db.entity.LoanEntity
import com.ivy.data.db.entity.PlannedPaymentRuleEntity
import com.ivy.data.db.entity.SettingsEntity
import com.ivy.data.model.Account
import com.ivy.data.model.AccountId
import com.ivy.data.model.Category
import com.ivy.data.model.CategoryId
import com.ivy.data.model.Expense
import com.ivy.data.model.Income
import com.ivy.data.model.IntervalType
import com.ivy.data.model.LoanType
import com.ivy.data.model.PositiveValue
import com.ivy.data.model.Transaction
import com.ivy.data.model.TransactionId
import com.ivy.data.model.TransactionMetadata
import com.ivy.data.model.Transfer
import com.ivy.data.model.primitive.AssetCode
import com.ivy.data.model.primitive.ColorInt
import com.ivy.data.model.primitive.IconAsset
import com.ivy.data.model.primitive.NotBlankTrimmedString
import com.ivy.data.model.primitive.PositiveDouble
import com.ivy.data.repository.AccountRepository
import com.ivy.data.repository.CategoryRepository
import com.ivy.data.repository.CurrencyRepository
import com.ivy.data.repository.ExchangeRatesRepository
import com.ivy.data.repository.TransactionRepository
import com.ivy.domain.features.Features
import com.ivy.domain.usecase.exchange.SyncExchangeRatesUseCase
import com.ivy.wallet.ui.i18n.AppLanguage
import com.ivy.wallet.ui.i18n.stringsFor
import com.ivy.wallet.ui.theme.MonefyColors
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters
import java.util.UUID
import javax.inject.Inject

private const val PREF_APP_LANGUAGE = "app_language"

@HiltViewModel
class WalletViewModel @Inject constructor(
    private val accountRepository: AccountRepository,
    private val categoryRepository: CategoryRepository,
    private val transactionRepository: TransactionRepository,
    private val currencyRepository: CurrencyRepository,
    private val exchangeRatesRepository: ExchangeRatesRepository,
    private val syncExchangeRatesUseCase: SyncExchangeRatesUseCase,
    private val budgetDao: BudgetDao,
    private val writeBudgetDao: WriteBudgetDao,
    private val loanDao: LoanDao,
    private val writeLoanDao: WriteLoanDao,
    private val plannedPaymentRuleDao: PlannedPaymentRuleDao,
    private val writePlannedPaymentRuleDao: WritePlannedPaymentRuleDao,
    private val settingsDao: SettingsDao,
    private val writeSettingsDao: WriteSettingsDao,
    private val sharedPrefs: SharedPrefs,
    val features: Features,
) : ViewModel() {

    private val initialLanguage = AppLanguage.fromCode(
        sharedPrefs.getString(PREF_APP_LANGUAGE, AppLanguage.AR.code)
    )

    private val _uiState = MutableStateFlow(
        WalletUiState(
            language = initialLanguage,
            hideBalance = sharedPrefs.getBoolean(SharedPrefs.HIDE_CURRENT_BALANCE, false),
        )
    )
    val uiState: StateFlow<WalletUiState> = _uiState.asStateFlow()

    init {
        refresh()
    }

    fun selectTab(tab: WalletTab) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun setLanguage(language: AppLanguage) {
        sharedPrefs.putString(PREF_APP_LANGUAGE, language.code)
        _uiState.update { it.copy(language = language) }
    }

    fun setPeriodFilter(filter: PeriodFilter) {
        _uiState.update { it.copy(periodFilter = filter) }
        refresh()
    }

    fun previousPeriod() {
        _uiState.update { state ->
            val next = when (state.periodFilter) {
                PeriodFilter.DAY -> state.anchorDate.minusDays(1)
                PeriodFilter.WEEK -> state.anchorDate.minusWeeks(1)
                PeriodFilter.MONTH -> state.anchorDate.minusMonths(1)
                PeriodFilter.YEAR -> state.anchorDate.minusYears(1)
            }
            state.copy(anchorDate = next)
        }
        refresh()
    }

    fun nextPeriod() {
        _uiState.update { state ->
            val next = when (state.periodFilter) {
                PeriodFilter.DAY -> state.anchorDate.plusDays(1)
                PeriodFilter.WEEK -> state.anchorDate.plusWeeks(1)
                PeriodFilter.MONTH -> state.anchorDate.plusMonths(1)
                PeriodFilter.YEAR -> state.anchorDate.plusYears(1)
            }
            state.copy(anchorDate = next)
        }
        refresh()
    }

    fun selectAccountFilter(accountId: UUID?) {
        _uiState.update { it.copy(selectedAccountId = accountId) }
        refresh()
    }

    fun setSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun toggleHideBalance() {
        val next = !_uiState.value.hideBalance
        sharedPrefs.putBoolean(SharedPrefs.HIDE_CURRENT_BALANCE, next)
        _uiState.update { it.copy(hideBalance = next) }
    }

    fun clearMessage() {
        _uiState.update { it.copy(errorMessage = null, syncStatusMessage = null) }
    }

    fun refresh() {
        viewModelScope.launch {
            runCatching {
                val snapshot = _uiState.value
                val baseCurrency = currencyRepository.getBaseCurrency()
                val settings = settingsDao.findFirstOrNull()
                val theme = settings?.theme ?: Theme.LIGHT
                val accounts = accountRepository.findAll()
                val categories = categoryRepository.findAll()
                val allTransactions = transactionRepository.findAll()
                    .sortedByDescending { it.time }
                val rates = exchangeRatesRepository.findAll().first()
                val budgets = budgetDao.findAll()
                val loans = loanDao.findAll()
                val plannedPayments = plannedPaymentRuleDao.findAll()

                val rateMap = rates
                    .filter { it.baseCurrency == baseCurrency }
                    .associate { it.currency.code to it.rate.value }

                fun convertToBase(amount: Double, fromCode: String): Double {
                    if (fromCode.equals(baseCurrency.code, ignoreCase = true)) return amount
                    val rate = rateMap[fromCode.uppercase()] ?: return amount
                    return if (rate > 0.0) amount / rate else amount
                }

                val balancesByAccount = accounts.associate { acc ->
                    acc.id to 0.0
                }.toMutableMap()
                for (trn in allTransactions) {
                    when (trn) {
                        is Income -> balancesByAccount[trn.account] =
                            (balancesByAccount[trn.account] ?: 0.0) + trn.value.amount.value
                        is Expense -> balancesByAccount[trn.account] =
                            (balancesByAccount[trn.account] ?: 0.0) - trn.value.amount.value
                        is Transfer -> {
                            balancesByAccount[trn.fromAccount] =
                                (balancesByAccount[trn.fromAccount] ?: 0.0) - trn.fromValue.amount.value
                            balancesByAccount[trn.toAccount] =
                                (balancesByAccount[trn.toAccount] ?: 0.0) + trn.toValue.amount.value
                        }
                    }
                }

                val accountsWithBalances = accounts.map { acc ->
                    AccountWithBalance(
                        account = acc,
                        balance = balancesByAccount[acc.id] ?: 0.0,
                    )
                }

                val validSelectedAccountId = snapshot.selectedAccountId?.takeIf { selId ->
                    accounts.any { it.id.value == selId }
                }
                val selectedAccountObj = validSelectedAccountId?.let { selId ->
                    accountsWithBalances.firstOrNull { it.account.id.value == selId }
                }

                val displayCurrency = selectedAccountObj?.account?.asset?.code ?: baseCurrency.code
                val totalBalance = selectedAccountObj?.balance
                    ?: accountsWithBalances
                        .filter { it.account.includeInBalance }
                        .sumOf { convertToBase(it.balance, it.account.asset.code) }

                val (startInstant, endInstant) = periodRange(snapshot.periodFilter, snapshot.anchorDate)
                val filteredTransactions = allTransactions.filter { trn ->
                    val inPeriod = !trn.time.isBefore(startInstant) && trn.time.isBefore(endInstant)
                    val inAccount = if (validSelectedAccountId == null) {
                        true
                    } else {
                        when (trn) {
                            is Income -> trn.account.value == validSelectedAccountId
                            is Expense -> trn.account.value == validSelectedAccountId
                            is Transfer -> trn.fromAccount.value == validSelectedAccountId ||
                                trn.toAccount.value == validSelectedAccountId
                        }
                    }
                    inPeriod && inAccount
                }

                fun txAmountForDisplay(amount: Double, assetCode: String): Double {
                    return if (selectedAccountObj != null) {
                        amount
                    } else {
                        convertToBase(amount, assetCode)
                    }
                }

                val periodIncome = filteredTransactions
                    .filterIsInstance<Income>()
                    .sumOf { txAmountForDisplay(it.value.amount.value, it.value.asset.code) }
                val periodExpense = filteredTransactions
                    .filterIsInstance<Expense>()
                    .sumOf { txAmountForDisplay(it.value.amount.value, it.value.asset.code) }
                val periodBalance = periodIncome - periodExpense

                val categoryById = categories.associateBy { it.id }
                val expenseSlices = buildSlices(
                    items = filteredTransactions.filterIsInstance<Expense>().map {
                        Triple(it.category, txAmountForDisplay(it.value.amount.value, it.value.asset.code), it.id)
                    },
                    categoryById = categoryById,
                )
                val incomeSlices = buildSlices(
                    items = filteredTransactions.filterIsInstance<Income>().map {
                        Triple(it.category, txAmountForDisplay(it.value.amount.value, it.value.asset.code), it.id)
                    },
                    categoryById = categoryById,
                )

                val budgetsWithSpent = budgets.map { budget ->
                    val categoryIds = parseUuidList(budget.categoryIdsSerialized)
                    val accountIds = parseUuidList(budget.accountIdsSerialized)
                    val spent = filteredTransactions.filterIsInstance<Expense>().filter { exp ->
                        val catMatch = categoryIds.isEmpty() || (exp.category?.value in categoryIds)
                        val accMatch = accountIds.isEmpty() || (exp.account.value in accountIds)
                        catMatch && accMatch
                    }.sumOf { convertToBase(it.value.amount.value, it.value.asset.code) }
                    BudgetWithSpent(budget = budget, spent = spent)
                }

                _uiState.update {
                    it.copy(
                        isLoading = false,
                        selectedAccountId = validSelectedAccountId,
                        baseCurrency = baseCurrency.code,
                        displayCurrency = displayCurrency,
                        theme = theme,
                        totalBalance = totalBalance,
                        periodIncome = periodIncome,
                        periodExpense = periodExpense,
                        periodBalance = periodBalance,
                        accounts = accountsWithBalances,
                        categories = categories,
                        transactions = allTransactions,
                        filteredTransactions = filteredTransactions,
                        expenseSlices = expenseSlices,
                        incomeSlices = incomeSlices,
                        budgets = budgetsWithSpent,
                        loans = loans,
                        plannedPayments = plannedPayments,
                        exchangeRates = rates,
                        errorMessage = null,
                    )
                }
            }.onFailure { err ->
                val strings = stringsFor(_uiState.value.language)
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = err.message ?: strings.errLoadFailed,
                    )
                }
            }
        }
    }

    private fun buildSlices(
        items: List<Triple<CategoryId?, Double, TransactionId>>,
        categoryById: Map<CategoryId, Category>,
    ): List<CategorySlice> {
        val total = items.sumOf { it.second }
        if (total <= 0.0) return emptyList()
        val grouped = items.groupBy { it.first }
        return grouped.entries
            .mapIndexed { _, (catId, list) ->
                val sum = list.sumOf { it.second }
                val cat = catId?.let { categoryById[it] }
                Triple(cat, sum, list.size)
            }
            .sortedByDescending { it.second }
            .mapIndexed { idx, (cat, sum, count) ->
                val color = cat?.color?.value?.let {
                    if (it != 0) Color(it) else MonefyColors.CategoryPalette[idx % MonefyColors.CategoryPalette.size]
                } ?: MonefyColors.EmptyRing
                CategorySlice(
                    category = cat,
                    amount = sum,
                    percentage = ((sum / total) * 100.0).toFloat(),
                    color = color,
                    count = count,
                )
            }
    }

    private fun periodRange(filter: PeriodFilter, anchor: LocalDate): Pair<Instant, Instant> {
        val zone = ZoneId.systemDefault()
        val (startDate, endDate) = when (filter) {
            PeriodFilter.DAY -> anchor to anchor.plusDays(1)
            PeriodFilter.WEEK -> {
                val start = anchor.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                start to start.plusWeeks(1)
            }
            PeriodFilter.MONTH -> {
                val start = anchor.withDayOfMonth(1)
                start to start.plusMonths(1)
            }
            PeriodFilter.YEAR -> {
                val start = anchor.withDayOfYear(1)
                start to start.plusYears(1)
            }
        }
        return startDate.atStartOfDay(zone).toInstant() to endDate.atStartOfDay(zone).toInstant()
    }

    fun saveAccount(
        id: UUID?,
        name: String,
        currency: String,
        colorInt: Int,
        includeInBalance: Boolean,
        iconId: String? = null,
    ) {
        viewModelScope.launch {
            val strings = stringsFor(_uiState.value.language)
            val trimmed = NotBlankTrimmedString.from(name).getOrNull()
                ?: return@launch setError(strings.errBlankAccount)
            val asset = AssetCode.from(currency).getOrNull()
                ?: return@launch setError(strings.errInvalidCurrency)
            val existing = id?.let { accountRepository.findById(AccountId(it)) }
            val orderNum = existing?.orderNum ?: (accountRepository.findMaxOrderNum() + 1.0)
            val icon = iconId?.let { IconAsset.from(it).getOrNull() } ?: existing?.icon
            accountRepository.save(
                Account(
                    id = AccountId(id ?: UUID.randomUUID()),
                    name = trimmed,
                    asset = asset,
                    color = ColorInt(colorInt),
                    icon = icon,
                    includeInBalance = includeInBalance,
                    orderNum = orderNum,
                )
            )
            refresh()
        }
    }

    fun deleteAccount(id: AccountId) {
        viewModelScope.launch {
            transactionRepository.deleteAllByAccountId(id)
            accountRepository.deleteById(id)
            refresh()
        }
    }

    fun saveCategory(
        id: UUID?,
        name: String,
        colorInt: Int,
        iconId: String? = null,
    ) {
        viewModelScope.launch {
            val strings = stringsFor(_uiState.value.language)
            val trimmed = NotBlankTrimmedString.from(name).getOrNull()
                ?: return@launch setError(strings.errBlankCategory)
            val existing = id?.let { categoryRepository.findById(CategoryId(it)) }
            val orderNum = existing?.orderNum ?: (categoryRepository.findMaxOrderNum() + 1.0)
            val icon = iconId?.let { IconAsset.from(it).getOrNull() } ?: existing?.icon
            categoryRepository.save(
                Category(
                    id = CategoryId(id ?: UUID.randomUUID()),
                    name = trimmed,
                    color = ColorInt(colorInt),
                    icon = icon,
                    orderNum = orderNum,
                )
            )
            refresh()
        }
    }

    fun deleteCategory(id: CategoryId) {
        viewModelScope.launch {
            categoryRepository.deleteById(id)
            refresh()
        }
    }

    fun saveTransaction(draft: TransactionDraft) {
        viewModelScope.launch {
            val strings = stringsFor(_uiState.value.language)
            val amountVal = draft.amount.replace(',', '.').toDoubleOrNull()
                ?: return@launch setError(strings.errInvalidAmount)
            val positiveAmount = PositiveDouble.from(amountVal).getOrNull()
                ?: return@launch setError(strings.errPositiveAmount)
            val accountId = draft.accountId
                ?: return@launch setError(strings.errSelectAccount)
            val account = accountRepository.findById(AccountId(accountId))
                ?: return@launch setError(strings.errSelectAccount)
            val title = NotBlankTrimmedString.from(draft.title).getOrNull()
            val description = NotBlankTrimmedString.from(draft.description).getOrNull()
            val categoryId = draft.categoryId?.let { CategoryId(it) }
            val txId = TransactionId(draft.id ?: UUID.randomUUID())
            val existing = draft.id?.let { transactionRepository.findById(TransactionId(it)) }
            val time = draft.dateTime
            val metadata = existing?.metadata ?: TransactionMetadata(
                recurringRuleId = null,
                paidForDateTime = null,
                loanId = null,
                loanRecordId = null,
            )

            val value = PositiveValue(amount = positiveAmount, asset = account.asset)
            val transaction: Transaction = when (draft.type) {
                TransactionType.INCOME -> Income(
                    id = txId,
                    title = title,
                    description = description,
                    category = categoryId,
                    time = time,
                    settled = true,
                    metadata = metadata,
                    tags = existing?.tags ?: emptyList(),
                    value = value,
                    account = account.id,
                )
                TransactionType.EXPENSE -> Expense(
                    id = txId,
                    title = title,
                    description = description,
                    category = categoryId,
                    time = time,
                    settled = true,
                    metadata = metadata,
                    tags = existing?.tags ?: emptyList(),
                    value = value,
                    account = account.id,
                )
                TransactionType.TRANSFER -> {
                    val toAccId = draft.toAccountId
                        ?: return@launch setError(strings.errDifferentAccounts)
                    if (toAccId == accountId) {
                        return@launch setError(strings.errDifferentAccounts)
                    }
                    val toAccount = accountRepository.findById(AccountId(toAccId))
                        ?: return@launch setError(strings.errSelectAccount)
                    Transfer(
                        id = txId,
                        title = title,
                        description = description,
                        category = null,
                        time = time,
                        settled = true,
                        metadata = metadata,
                        tags = existing?.tags ?: emptyList(),
                        fromAccount = account.id,
                        fromValue = value,
                        toAccount = toAccount.id,
                        toValue = PositiveValue(amount = positiveAmount, asset = toAccount.asset),
                    )
                }
            }

            transactionRepository.save(transaction)
            refresh()
        }
    }

    fun deleteTransaction(id: TransactionId) {
        viewModelScope.launch {
            transactionRepository.deleteById(id)
            refresh()
        }
    }

    fun saveBudget(name: String, amountText: String, categoryId: UUID?) {
        viewModelScope.launch {
            val strings = stringsFor(_uiState.value.language)
            val trimmed = name.trim()
            if (trimmed.isEmpty()) return@launch setError(strings.errBlankBudget)
            val amount = amountText.replace(',', '.').toDoubleOrNull()
            if (amount == null || amount <= 0.0) return@launch setError(strings.errInvalidAmount)
            val nextOrder = (budgetDao.findMaxOrderNum() ?: 0.0) + 1.0
            writeBudgetDao.save(
                BudgetEntity(
                    name = trimmed,
                    amount = amount,
                    categoryIdsSerialized = categoryId?.toString(),
                    accountIdsSerialized = null,
                    orderId = nextOrder,
                )
            )
            refresh()
        }
    }

    fun deleteBudget(id: UUID) {
        viewModelScope.launch {
            writeBudgetDao.deleteById(id)
            refresh()
        }
    }

    fun saveLoan(name: String, amountText: String, type: LoanType, colorInt: Int, note: String) {
        viewModelScope.launch {
            val strings = stringsFor(_uiState.value.language)
            val trimmed = name.trim()
            if (trimmed.isEmpty()) return@launch setError(strings.errBlankLoan)
            val amount = amountText.replace(',', '.').toDoubleOrNull()
            if (amount == null || amount <= 0.0) return@launch setError(strings.errInvalidAmount)
            val nextOrder = (loanDao.findMaxOrderNum() ?: 0.0) + 1.0
            writeLoanDao.save(
                LoanEntity(
                    name = trimmed,
                    amount = amount,
                    type = type,
                    color = colorInt,
                    orderNum = nextOrder,
                    note = note.trim().ifBlank { null },
                    dateTime = LocalDateTime.now(),
                )
            )
            refresh()
        }
    }

    fun deleteLoan(id: UUID) {
        viewModelScope.launch {
            writeLoanDao.deleteById(id)
            refresh()
        }
    }

    fun savePlannedPayment(
        title: String,
        amountText: String,
        type: TransactionType,
        accountId: UUID?,
        categoryId: UUID?,
        intervalType: IntervalType,
        oneTime: Boolean,
    ) {
        viewModelScope.launch {
            val strings = stringsFor(_uiState.value.language)
            val amount = amountText.replace(',', '.').toDoubleOrNull()
            if (amount == null || amount <= 0.0) return@launch setError(strings.errInvalidAmount)
            val accId = accountId ?: return@launch setError(strings.errSelectAccount)
            writePlannedPaymentRuleDao.save(
                PlannedPaymentRuleEntity(
                    startDate = Instant.now(),
                    intervalN = if (oneTime) null else 1,
                    intervalType = if (oneTime) null else intervalType,
                    oneTime = oneTime,
                    type = type,
                    accountId = accId,
                    amount = amount,
                    categoryId = categoryId,
                    title = title.trim().ifBlank { null },
                )
            )
            refresh()
        }
    }

    fun payPlannedPayment(rule: PlannedPaymentRuleEntity) {
        viewModelScope.launch {
            val strings = stringsFor(_uiState.value.language)
            val account = accountRepository.findById(AccountId(rule.accountId))
                ?: return@launch setError(strings.errSelectAccount)
            val positiveAmount = PositiveDouble.from(rule.amount).getOrNull()
                ?: return@launch setError(strings.errPositiveAmount)
            val value = PositiveValue(amount = positiveAmount, asset = account.asset)
            val title = rule.title?.let { NotBlankTrimmedString.from(it).getOrNull() }
            val metadata = TransactionMetadata(
                recurringRuleId = rule.id,
                paidForDateTime = Instant.now(),
                loanId = null,
                loanRecordId = null,
            )
            val transaction: Transaction = if (rule.type == TransactionType.INCOME) {
                Income(
                    id = TransactionId(UUID.randomUUID()),
                    title = title,
                    description = null,
                    category = rule.categoryId?.let { CategoryId(it) },
                    time = Instant.now(),
                    settled = true,
                    metadata = metadata,
                    tags = emptyList(),
                    value = value,
                    account = account.id,
                )
            } else {
                Expense(
                    id = TransactionId(UUID.randomUUID()),
                    title = title,
                    description = null,
                    category = rule.categoryId?.let { CategoryId(it) },
                    time = Instant.now(),
                    settled = true,
                    metadata = metadata,
                    tags = emptyList(),
                    value = value,
                    account = account.id,
                )
            }
            transactionRepository.save(transaction)
            if (rule.oneTime) {
                writePlannedPaymentRuleDao.deleteById(rule.id)
            }
            _uiState.update { it.copy(syncStatusMessage = strings.recordedPaymentMsg) }
            refresh()
        }
    }

    fun deletePlannedPayment(id: UUID) {
        viewModelScope.launch {
            writePlannedPaymentRuleDao.deleteById(id)
            refresh()
        }
    }

    fun setBaseCurrency(code: String) {
        viewModelScope.launch {
            val asset = AssetCode.from(code).getOrNull() ?: return@launch
            currencyRepository.setBaseBaseCurrency(asset)
            refresh()
        }
    }

    fun setTheme(theme: Theme) {
        viewModelScope.launch {
            val existing = settingsDao.findFirstOrNull()
                ?: SettingsEntity(
                    theme = theme,
                    currency = _uiState.value.baseCurrency,
                    bufferAmount = 0.0,
                    name = "",
                    id = UUID.randomUUID(),
                )
            writeSettingsDao.save(existing.copy(theme = theme))
            refresh()
        }
    }

    fun syncExchangeRates() {
        viewModelScope.launch {
            val strings = stringsFor(_uiState.value.language)
            _uiState.update { it.copy(isSyncingRates = true, syncStatusMessage = null) }
            val base = currencyRepository.getBaseCurrency()
            val result = syncExchangeRatesUseCase.sync(base)
            result.fold(
                ifLeft = { err ->
                    _uiState.update {
                        it.copy(isSyncingRates = false, syncStatusMessage = "${strings.syncFailedPrefix} $err")
                    }
                },
                ifRight = {
                    _uiState.update {
                        it.copy(isSyncingRates = false, syncStatusMessage = strings.ratesUpdated)
                    }
                    refresh()
                }
            )
        }
    }

    private fun setError(message: String) {
        _uiState.update { it.copy(errorMessage = message) }
    }

    private fun parseUuidList(serialized: String?): Set<UUID> {
        if (serialized.isNullOrBlank()) return emptySet()
        return serialized.split(",")
            .mapNotNull { runCatching { UUID.fromString(it.trim()) }.getOrNull() }
            .toSet()
    }
}
