package com.ivy.wallet.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FormatListBulleted
import androidx.compose.material.icons.outlined.PieChartOutline
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ivy.base.model.TransactionType
import com.ivy.data.model.Account
import com.ivy.data.model.AccountId
import com.ivy.data.model.Category
import com.ivy.data.model.CategoryId
import com.ivy.data.model.Expense
import com.ivy.data.model.Income
import com.ivy.data.model.Transaction
import com.ivy.data.model.TransactionId
import com.ivy.data.model.Transfer
import com.ivy.wallet.ui.components.MonefyDonutChart
import com.ivy.wallet.ui.components.formatMoney
import com.ivy.wallet.ui.components.formatPeriodLabel
import com.ivy.wallet.ui.components.formatTxDate
import com.ivy.wallet.ui.i18n.LocalAppLanguage
import com.ivy.wallet.ui.i18n.LocalAppStrings
import com.ivy.wallet.ui.icons.resolveCategoryIcon
import com.ivy.wallet.ui.theme.MonefyColors

@Composable
fun HomeTab(
    state: WalletUiState,
    onPreviousPeriod: () -> Unit,
    onNextPeriod: () -> Unit,
    onToggleHideBalance: () -> Unit,
    onQuickAdd: (TransactionType) -> Unit,
    onEditTransaction: (Transaction) -> Unit,
    onDeleteTransaction: (TransactionId) -> Unit,
    onGoToAccounts: () -> Unit,
    onOpenTransactions: () -> Unit,
    onOpenStatistics: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current
    val accountById = remember(state.accounts) { state.accounts.associateBy({ it.account.id }, { it.account }) }
    val categoryById = remember(state.categories) { state.categories.associateBy { it.id } }
    var showCategoryBreakdown by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 128.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Period switcher bar (Month / Week / Day / Year)
            item {
                PeriodSwitcherRow(
                    label = formatPeriodLabel(state.periodFilter, state.anchorDate, language),
                    onPrevious = onPreviousPeriod,
                    onNext = onNextPeriod,
                )
            }

            // Center hero: Monefy Donut Chart OR Category-grouped balance list
            item {
                if (!showCategoryBreakdown) {
                    MonefyDonutChart(
                        slices = state.expenseSlices,
                        centerIncome = state.periodIncome,
                        centerExpense = state.periodExpense,
                        currencyCode = state.displayCurrency,
                        hideBalance = state.hideBalance,
                        onSliceClick = { onOpenTransactions() },
                    )
                } else {
                    CompactCategorySummaryList(
                        expenseSlices = state.expenseSlices,
                        incomeSlices = state.incomeSlices,
                        currencyCode = state.displayCurrency,
                        hideBalance = state.hideBalance,
                        onClick = onOpenTransactions,
                    )
                }
            }

            // Prominent green Balance Pill flanked by inline list toggle & stats shortcut
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    IconButton(
                        onClick = { showCategoryBreakdown = !showCategoryBreakdown },
                        modifier = Modifier.testTag("toggle_home_list_mode"),
                    ) {
                        Icon(
                            imageVector = if (showCategoryBreakdown) {
                                Icons.Outlined.PieChartOutline
                            } else {
                                Icons.Outlined.FormatListBulleted
                            },
                            contentDescription = strings.showList,
                            tint = MonefyColors.PrimaryGreen,
                            modifier = Modifier.size(26.dp),
                        )
                    }

                    Surface(
                        onClick = onToggleHideBalance,
                        shape = RoundedCornerShape(8.dp),
                        color = MonefyColors.PrimaryGreen,
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 8.dp)
                            .testTag("balance_pill_button"),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = if (state.hideBalance) {
                                    "${strings.balance}  ••••••"
                                } else {
                                    "${strings.balance}  ${formatMoney(state.totalBalance, state.displayCurrency, language)}"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    IconButton(
                        onClick = onOpenStatistics,
                        modifier = Modifier.testTag("open_stats_shortcut"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.BarChart,
                            contentDescription = strings.statistics,
                            tint = MonefyColors.PrimaryGreen,
                            modifier = Modifier.size(26.dp),
                        )
                    }
                }
            }

            // Empty DB account prompt (zero fake data!)
            if (state.accounts.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MonefyColors.OutlineSoft),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = strings.noAccountsTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = strings.noAccountsSubtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            FilledTonalButton(
                                onClick = onGoToAccounts,
                                modifier = Modifier.testTag("cta_create_account"),
                            ) {
                                Text(strings.goToAccounts)
                            }
                        }
                    }
                }
            }

            // Recent transactions header
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = strings.recentTransactions,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    if (state.filteredTransactions.isNotEmpty()) {
                        Text(
                            text = "${state.filteredTransactions.size}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MonefyColors.DarkGreen,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(MonefyColors.SoftGreenTint)
                                .padding(horizontal = 10.dp, vertical = 2.dp),
                        )
                    }
                }
            }

            if (state.filteredTransactions.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = strings.noTransactionsTitle,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = strings.noTransactionsSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            } else {
                items(
                    items = state.filteredTransactions.take(15),
                    key = { it.id.value },
                ) { trn ->
                    MonefyTransactionRow(
                        transaction = trn,
                        accountById = accountById,
                        categoryById = categoryById,
                        hideBalance = state.hideBalance,
                        onClick = { onEditTransaction(trn) },
                        onDelete = { onDeleteTransaction(trn.id) },
                    )
                }
            }
        }

        // Iconic Monefy circular (-) Expense and (+) Income action buttons anchored at bottom
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 28.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MonefyActionCircle(
                color = MonefyColors.ExpenseRed,
                isAdd = false,
                contentDescription = strings.newExpense,
                testTag = "quick_add_expense",
                onClick = { onQuickAdd(TransactionType.EXPENSE) },
            )
            MonefyActionCircle(
                color = MonefyColors.PrimaryGreen,
                isAdd = true,
                contentDescription = strings.newIncome,
                testTag = "quick_add_income",
                onClick = { onQuickAdd(TransactionType.INCOME) },
            )
        }
    }
}

@Composable
fun PeriodSwitcherRow(
    label: String,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(
            onClick = onPrevious,
            modifier = Modifier.testTag("prev_period_button"),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                contentDescription = strings.back,
                tint = MonefyColors.DarkGreen,
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        IconButton(
            onClick = onNext,
            modifier = Modifier.testTag("next_period_button"),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = strings.add,
                tint = MonefyColors.DarkGreen,
            )
        }
    }
}

@Composable
private fun MonefyActionCircle(
    color: Color,
    isAdd: Boolean,
    contentDescription: String,
    testTag: String,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(5.dp, color),
        shadowElevation = 4.dp,
        modifier = Modifier
            .size(78.dp)
            .testTag(testTag),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = if (isAdd) Icons.Outlined.Add else Icons.Outlined.Remove,
                contentDescription = contentDescription,
                tint = color,
                modifier = Modifier.size(38.dp),
            )
        }
    }
}

@Composable
private fun CompactCategorySummaryList(
    expenseSlices: List<CategorySlice>,
    incomeSlices: List<CategorySlice>,
    currencyCode: String,
    hideBalance: Boolean,
    onClick: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current
    val combined = remember(expenseSlices, incomeSlices) {
        buildList {
            incomeSlices.forEach { add(Triple(it, true, MonefyColors.IncomeGreen)) }
            expenseSlices.forEach { add(Triple(it, false, MonefyColors.ExpenseRed)) }
        }
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        if (combined.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 48.dp, horizontal = 20.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = strings.noTransactionsTitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                combined.forEach { (slice, isIncome, amountColor) ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = resolveCategoryIcon(slice.category?.icon?.id),
                            contentDescription = null,
                            tint = slice.color,
                            modifier = Modifier.size(26.dp),
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = slice.category?.name?.value ?: strings.uncategorized,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(MonefyColors.PrimaryGreen)
                                .padding(horizontal = 7.dp, vertical = 1.dp),
                        ) {
                            Text(
                                text = "${slice.count}",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = if (hideBalance) "••••" else {
                                (if (isIncome) "+" else "-") + formatMoney(slice.amount, currencyCode, language)
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = amountColor,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MonefyTransactionRow(
    transaction: Transaction,
    accountById: Map<AccountId, Account>,
    categoryById: Map<CategoryId, Category>,
    hideBalance: Boolean,
    onClick: () -> Unit,
    onDelete: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current
    val category = transaction.category?.let { categoryById[it] }
    val (accentColor, amountText, subtitle) = when (transaction) {
        is Income -> Triple(
            MonefyColors.IncomeGreen,
            "+${formatMoney(transaction.value.amount.value, transaction.value.asset.code, language)}",
            listOfNotNull(
                accountById[transaction.account]?.name?.value,
                category?.name?.value,
            ).joinToString(" • "),
        )
        is Expense -> Triple(
            MonefyColors.ExpenseRed,
            "-${formatMoney(transaction.value.amount.value, transaction.value.asset.code, language)}",
            listOfNotNull(
                accountById[transaction.account]?.name?.value,
                category?.name?.value,
            ).joinToString(" • "),
        )
        is Transfer -> Triple(
            MonefyColors.TransferBlue,
            formatMoney(transaction.fromValue.amount.value, transaction.fromValue.asset.code, language),
            "${accountById[transaction.fromAccount]?.name?.value ?: "?"} ⇄ ${accountById[transaction.toAccount]?.name?.value ?: "?"}",
        )
    }

    val iconColor = category?.color?.value?.let { if (it != 0) Color(it) else accentColor } ?: accentColor
    val title = transaction.title?.value ?: when (transaction) {
        is Income -> category?.name?.value ?: strings.income
        is Expense -> category?.name?.value ?: strings.expense
        is Transfer -> strings.transfer
    }
    val dateLabel = formatTxDate(transaction.time, language)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("transaction_item_card"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, top = 10.dp, bottom = 10.dp, end = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(iconColor.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (transaction is Transfer) {
                        Icons.Outlined.SwapHoriz
                    } else {
                        resolveCategoryIcon(category?.icon?.id)
                    },
                    contentDescription = null,
                    tint = iconColor,
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = listOfNotNull(subtitle.ifBlank { null }, dateLabel).joinToString(" • "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = if (hideBalance) "••••" else amountText,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = accentColor,
                maxLines = 1,
            )
            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("delete_transaction_button"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = strings.delete,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

fun formatAmount(amount: Double, currencyCode: String): String {
    return formatMoney(amount, currencyCode)
}
