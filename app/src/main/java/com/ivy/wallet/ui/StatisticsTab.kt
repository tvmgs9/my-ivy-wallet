package com.ivy.wallet.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.ivy.wallet.ui.components.MonefyDonutChart
import com.ivy.wallet.ui.components.formatMoney
import com.ivy.wallet.ui.components.formatPercent
import com.ivy.wallet.ui.components.formatPeriodLabel
import com.ivy.wallet.ui.i18n.LocalAppLanguage
import com.ivy.wallet.ui.i18n.LocalAppStrings
import com.ivy.wallet.ui.icons.resolveCategoryIcon
import com.ivy.wallet.ui.theme.MonefyColors
import kotlin.math.max

@Composable
fun StatisticsTab(
    state: WalletUiState,
    onPreviousPeriod: () -> Unit,
    onNextPeriod: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current
    var mode by remember { mutableIntStateOf(0) } // 0 = Expenses, 1 = Income

    val activeSlices = if (mode == 0) state.expenseSlices else state.incomeSlices
    val activeTotal = if (mode == 0) state.periodExpense else state.periodIncome
    val activeLabel = if (mode == 0) strings.expenses else strings.income
    val savingsRate = if (state.periodIncome > 0.0) {
        (((state.periodIncome - state.periodExpense) / state.periodIncome) * 100.0).coerceIn(-999.0, 100.0)
    } else 0.0
    val comparisonMax = max(state.periodIncome, state.periodExpense).coerceAtLeast(1.0)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 40.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            PeriodSwitcherRow(
                label = formatPeriodLabel(state.periodFilter, state.anchorDate, language),
                onPrevious = onPreviousPeriod,
                onNext = onNextPeriod,
            )
        }

        // Expense / Income toggle
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                FilterChip(
                    selected = mode == 0,
                    onClick = { mode = 0 },
                    label = {
                        Text(
                            text = strings.expenses,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(vertical = 4.dp),
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MonefyColors.ExpenseRed.copy(alpha = 0.16f),
                        selectedLabelColor = MonefyColors.ExpenseRed,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("stats_mode_expense"),
                )
                FilterChip(
                    selected = mode == 1,
                    onClick = { mode = 1 },
                    label = {
                        Text(
                            text = strings.income,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(vertical = 4.dp),
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MonefyColors.PrimaryGreen.copy(alpha = 0.22f),
                        selectedLabelColor = MonefyColors.DarkGreen,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("stats_mode_income"),
                )
            }
        }

        // Donut chart for selected type
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                MonefyDonutChart(
                    slices = activeSlices,
                    centerIncome = state.periodIncome,
                    centerExpense = state.periodExpense,
                    currencyCode = state.displayCurrency,
                    hideBalance = state.hideBalance,
                    showOnlyTotal = true,
                    centerLabel = activeLabel,
                    centerTotal = activeTotal,
                    modifier = Modifier.padding(vertical = 8.dp),
                )
            }
        }

        // Income vs Expense comparison card
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    ComparisonBar(
                        label = strings.income,
                        amountText = if (state.hideBalance) "••••" else formatMoney(state.periodIncome, state.displayCurrency, language),
                        fraction = (state.periodIncome / comparisonMax).toFloat().coerceIn(0f, 1f),
                        color = MonefyColors.IncomeGreen,
                    )
                    ComparisonBar(
                        label = strings.expenses,
                        amountText = if (state.hideBalance) "••••" else formatMoney(state.periodExpense, state.displayCurrency, language),
                        fraction = (state.periodExpense / comparisonMax).toFloat().coerceIn(0f, 1f),
                        color = MonefyColors.ExpenseRed,
                    )
                }
            }
        }

        // Net result + Savings Rate cards (Yellow accent #F2C94C)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MonefyColors.SoftGreenTint,
                    modifier = Modifier.weight(1f),
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = strings.netResult,
                            style = MaterialTheme.typography.labelMedium,
                            color = MonefyColors.DarkGreen,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (state.hideBalance) {
                                "••••"
                            } else {
                                formatMoney(state.periodBalance, state.displayCurrency, language)
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MonefyColors.DarkGreen,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MonefyColors.Yellow.copy(alpha = 0.25f),
                    modifier = Modifier.weight(1f),
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = strings.savingsRate,
                            style = MaterialTheme.typography.labelMedium,
                            color = MonefyColors.TextPrimary,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (state.hideBalance) "••••" else "${savingsRate.toInt()}%",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MonefyColors.TextPrimary,
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        // Ranked category breakdown
        item {
            Text(
                text = strings.topCategories,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 4.dp),
            )
        }

        if (activeSlices.isEmpty()) {
            item {
                EmptyStateCard(
                    title = strings.noTransactionsTitle,
                    subtitle = strings.noTransactionsSubtitle,
                )
            }
        } else {
            items(activeSlices, key = { "${mode}_${it.category?.id?.value ?: "NONE"}" }) { slice ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(slice.color.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = resolveCategoryIcon(slice.category?.icon?.id),
                                    contentDescription = null,
                                    tint = slice.color,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = slice.category?.name?.value ?: strings.uncategorized,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = formatPercent(slice.percentage),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = slice.color,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            Text(
                                text = if (state.hideBalance) {
                                    "••••"
                                } else {
                                    formatMoney(slice.amount, state.displayCurrency, language)
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (mode == 0) MonefyColors.ExpenseRed else MonefyColors.IncomeGreen,
                            )
                        }
                        LinearProgressIndicator(
                            progress = { (slice.percentage / 100f).coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = slice.color,
                            trackColor = slice.color.copy(alpha = 0.16f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ComparisonBar(
    label: String,
    amountText: String,
    fraction: Float,
    color: Color,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = amountText,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = color,
            )
        }
        LinearProgressIndicator(
            progress = { fraction },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp)),
            color = color,
            trackColor = color.copy(alpha = 0.15f),
        )
    }
}
