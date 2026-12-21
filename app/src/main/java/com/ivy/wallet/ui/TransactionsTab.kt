package com.ivy.wallet.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.FormatListBulleted
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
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
import com.ivy.data.model.Category
import com.ivy.data.model.Expense
import com.ivy.data.model.Income
import com.ivy.data.model.Transaction
import com.ivy.data.model.TransactionId
import com.ivy.data.model.Transfer
import com.ivy.wallet.ui.components.formatMoney
import com.ivy.wallet.ui.components.formatPeriodLabel
import com.ivy.wallet.ui.i18n.LocalAppLanguage
import com.ivy.wallet.ui.i18n.LocalAppStrings
import com.ivy.wallet.ui.icons.resolveCategoryIcon
import com.ivy.wallet.ui.theme.MonefyColors

private data class TxGroup(
    val key: String,
    val label: String,
    val category: Category?,
    val isIncome: Boolean,
    val isTransfer: Boolean,
    val color: Color,
    val total: Double,
    val currency: String,
    val transactions: List<Transaction>,
)

@Composable
fun TransactionsTab(
    state: WalletUiState,
    onPreviousPeriod: () -> Unit,
    onNextPeriod: () -> Unit,
    onSearchChange: (String) -> Unit,
    onEditTransaction: (Transaction) -> Unit,
    onDeleteTransaction: (TransactionId) -> Unit,
) {
    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current
    val accountById = remember(state.accounts) { state.accounts.associateBy({ it.account.id }, { it.account }) }
    val categoryById = remember(state.categories) { state.categories.associateBy { it.id } }

    var typeFilter by remember { mutableStateOf<TransactionType?>(null) }
    var groupedMode by remember { mutableStateOf(true) }
    val expandedKeys = remember { mutableStateMapOf<String, Boolean>() }

    val visibleTransactions = remember(state.filteredTransactions, typeFilter, state.searchQuery, categoryById, accountById) {
        val q = state.searchQuery.trim().lowercase()
        state.filteredTransactions.filter { trn ->
            val matchType = when (typeFilter) {
                null -> true
                TransactionType.INCOME -> trn is Income
                TransactionType.EXPENSE -> trn is Expense
                TransactionType.TRANSFER -> trn is Transfer
            }
            if (!matchType) return@filter false
            if (q.isEmpty()) return@filter true
            val title = trn.title?.value?.lowercase().orEmpty()
            val desc = trn.description?.value?.lowercase().orEmpty()
            val catName = trn.category?.let { categoryById[it]?.name?.value?.lowercase() }.orEmpty()
            val accNames = when (trn) {
                is Income -> accountById[trn.account]?.name?.value?.lowercase().orEmpty()
                is Expense -> accountById[trn.account]?.name?.value?.lowercase().orEmpty()
                is Transfer -> "${accountById[trn.fromAccount]?.name?.value.orEmpty()} ${accountById[trn.toAccount]?.name?.value.orEmpty()}".lowercase()
            }
            title.contains(q) || desc.contains(q) || catName.contains(q) || accNames.contains(q)
        }
    }

    val groups = remember(visibleTransactions, categoryById, state.displayCurrency, strings) {
        visibleTransactions
            .groupBy { trn ->
                when (trn) {
                    is Income -> "INC_${trn.category?.value ?: "NONE"}"
                    is Expense -> "EXP_${trn.category?.value ?: "NONE"}"
                    is Transfer -> "TRF"
                }
            }
            .map { (key, list) ->
                val sample = list.first()
                val cat = sample.category?.let { categoryById[it] }
                val isIncome = sample is Income
                val isTransfer = sample is Transfer
                val sum = list.sumOf { tx ->
                    when (tx) {
                        is Income -> tx.value.amount.value
                        is Expense -> tx.value.amount.value
                        is Transfer -> tx.fromValue.amount.value
                    }
                }
                val accent = when {
                    isTransfer -> MonefyColors.TransferBlue
                    cat != null && cat.color.value != 0 -> Color(cat.color.value)
                    isIncome -> MonefyColors.IncomeGreen
                    else -> MonefyColors.ExpenseRed
                }
                val label = when {
                    isTransfer -> strings.transfer
                    cat != null -> cat.name.value
                    else -> strings.uncategorized
                }
                TxGroup(
                    key = key,
                    label = label,
                    category = cat,
                    isIncome = isIncome,
                    isTransfer = isTransfer,
                    color = accent,
                    total = sum,
                    currency = state.displayCurrency,
                    transactions = list,
                )
            }
            .sortedByDescending { it.total }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            PeriodSwitcherRow(
                label = formatPeriodLabel(state.periodFilter, state.anchorDate, language),
                onPrevious = onPreviousPeriod,
                onNext = onNextPeriod,
            )
        }

        // Search input
        item {
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text(strings.searchHint) },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                trailingIcon = {
                    if (state.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(Icons.Outlined.Clear, contentDescription = strings.cancel)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("transactions_search_input"),
            )
        }

        // Type chips + Grouped/List toggle
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    val chipColors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MonefyColors.PrimaryGreen.copy(alpha = 0.22f),
                        selectedLabelColor = MonefyColors.DarkGreen,
                    )
                    FilterChip(
                        selected = typeFilter == null,
                        onClick = { typeFilter = null },
                        label = { Text(strings.allTypes, maxLines = 1) },
                        colors = chipColors,
                    )
                    FilterChip(
                        selected = typeFilter == TransactionType.EXPENSE,
                        onClick = { typeFilter = TransactionType.EXPENSE },
                        label = { Text(strings.expense, maxLines = 1) },
                        colors = chipColors,
                    )
                    FilterChip(
                        selected = typeFilter == TransactionType.INCOME,
                        onClick = { typeFilter = TransactionType.INCOME },
                        label = { Text(strings.income, maxLines = 1) },
                        colors = chipColors,
                    )
                    FilterChip(
                        selected = typeFilter == TransactionType.TRANSFER,
                        onClick = { typeFilter = TransactionType.TRANSFER },
                        label = { Text(strings.transfer, maxLines = 1) },
                        colors = chipColors,
                    )
                }
                IconButton(
                    onClick = { groupedMode = !groupedMode },
                    modifier = Modifier.testTag("toggle_tx_grouping"),
                ) {
                    Icon(
                        imageVector = if (groupedMode) Icons.Outlined.FormatListBulleted else Icons.Outlined.FolderOpen,
                        contentDescription = strings.showList,
                        tint = MonefyColors.DarkGreen,
                    )
                }
            }
        }

        // Balance pill summary
        item {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MonefyColors.PrimaryGreen,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = strings.balance,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                    )
                    Text(
                        text = if (state.hideBalance) {
                            "••••••"
                        } else {
                            formatMoney(state.periodBalance, state.displayCurrency, language)
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                    )
                }
            }
        }

        if (visibleTransactions.isEmpty()) {
            item {
                EmptyStateCard(
                    title = strings.noTransactionsTitle,
                    subtitle = strings.noTransactionsSubtitle,
                )
            }
        } else if (groupedMode) {
            items(groups, key = { it.key }) { group ->
                val expanded = expandedKeys[group.key] == true
                val amountColor = when {
                    group.isTransfer -> MonefyColors.TransferBlue
                    group.isIncome -> MonefyColors.IncomeGreen
                    else -> MonefyColors.ExpenseRed
                }
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { expandedKeys[group.key] = !expanded }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = if (group.isTransfer) {
                                    Icons.Outlined.SwapHoriz
                                } else {
                                    resolveCategoryIcon(group.category?.icon?.id)
                                },
                                contentDescription = null,
                                tint = group.color,
                                modifier = Modifier.size(26.dp),
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = group.label,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(MonefyColors.PrimaryGreen)
                                    .padding(horizontal = 8.dp, vertical = 2.dp),
                            ) {
                                Text(
                                    text = "${group.transactions.size}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = if (state.hideBalance) {
                                    "••••"
                                } else {
                                    formatMoney(group.total, group.currency, language)
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = amountColor,
                            )
                        }
                        AnimatedVisibility(visible = expanded) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 10.dp, end = 10.dp, bottom = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                group.transactions.forEach { trn ->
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
                    }
                }
            }
        } else {
            items(visibleTransactions, key = { it.id.value }) { trn ->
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
}
