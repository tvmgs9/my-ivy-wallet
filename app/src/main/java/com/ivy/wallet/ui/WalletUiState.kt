package com.ivy.wallet.ui

import androidx.compose.ui.graphics.Color
import com.ivy.base.legacy.Theme
import com.ivy.base.model.TransactionType
import com.ivy.data.db.entity.BudgetEntity
import com.ivy.data.db.entity.LoanEntity
import com.ivy.data.db.entity.PlannedPaymentRuleEntity
import com.ivy.data.model.Account
import com.ivy.data.model.Category
import com.ivy.data.model.ExchangeRate
import com.ivy.data.model.Transaction
import com.ivy.wallet.ui.i18n.AppLanguage
import com.ivy.wallet.ui.theme.MonefyColors
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

enum class WalletTab {
    HOME,
    TRANSACTIONS,
    ACCOUNTS,
    CATEGORIES,
    STATISTICS,
    PLANNED,
    SETTINGS,
}

enum class PeriodFilter {
    DAY,
    WEEK,
    MONTH,
    YEAR,
}

data class AccountWithBalance(
    val account: Account,
    val balance: Double,
)

data class BudgetWithSpent(
    val budget: BudgetEntity,
    val spent: Double,
)

data class CategorySlice(
    val category: Category?,
    val amount: Double,
    val percentage: Float,
    val color: Color,
    val count: Int,
)

data class WalletUiState(
    val isLoading: Boolean = true,
    val language: AppLanguage = AppLanguage.AR,
    val selectedTab: WalletTab = WalletTab.HOME,
    val periodFilter: PeriodFilter = PeriodFilter.MONTH,
    val anchorDate: LocalDate = LocalDate.now(),
    val selectedAccountId: UUID? = null,
    val searchQuery: String = "",
    val baseCurrency: String = "USD",
    val displayCurrency: String = "USD",
    val theme: Theme = Theme.LIGHT,
    val hideBalance: Boolean = false,
    val totalBalance: Double = 0.0,
    val periodIncome: Double = 0.0,
    val periodExpense: Double = 0.0,
    val periodBalance: Double = 0.0,
    val accounts: List<AccountWithBalance> = emptyList(),
    val categories: List<Category> = emptyList(),
    val transactions: List<Transaction> = emptyList(),
    val filteredTransactions: List<Transaction> = emptyList(),
    val expenseSlices: List<CategorySlice> = emptyList(),
    val incomeSlices: List<CategorySlice> = emptyList(),
    val budgets: List<BudgetWithSpent> = emptyList(),
    val loans: List<LoanEntity> = emptyList(),
    val plannedPayments: List<PlannedPaymentRuleEntity> = emptyList(),
    val exchangeRates: List<ExchangeRate> = emptyList(),
    val syncStatusMessage: String? = null,
    val isSyncingRates: Boolean = false,
    val errorMessage: String? = null,
)

data class TransactionDraft(
    val id: UUID? = null,
    val type: TransactionType = TransactionType.EXPENSE,
    val amount: String = "",
    val title: String = "",
    val description: String = "",
    val accountId: UUID? = null,
    val toAccountId: UUID? = null,
    val categoryId: UUID? = null,
    val dateTime: Instant = Instant.now(),
)

val ivyPaletteColors: List<Color> = MonefyColors.CategoryPalette

val commonCurrencies: List<String> = listOf(
    "USD", "EUR", "GBP", "MAD", "SAR", "AED", "EGP", "DZD", "TND", "CAD", "CHF", "JPY", "CNY", "BRL", "SEK"
)
