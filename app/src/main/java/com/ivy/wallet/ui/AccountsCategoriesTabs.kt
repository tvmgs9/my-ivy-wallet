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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ivy.data.model.Account
import com.ivy.data.model.AccountId
import com.ivy.data.model.Category
import com.ivy.data.model.CategoryId
import com.ivy.wallet.ui.components.formatMoney
import com.ivy.wallet.ui.i18n.LocalAppLanguage
import com.ivy.wallet.ui.i18n.LocalAppStrings
import com.ivy.wallet.ui.icons.resolveCategoryIcon
import com.ivy.wallet.ui.theme.MonefyColors
import java.util.UUID

@Composable
fun AccountsTab(
    state: WalletUiState,
    onEditAccount: (Account) -> Unit,
    onDeleteAccount: (AccountId) -> Unit,
) {
    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current
    val netWorth = state.accounts
        .filter { it.account.includeInBalance }
        .sumOf { it.balance }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = MonefyColors.PrimaryGreen,
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "${strings.netWorth} (${state.accounts.count { it.account.includeInBalance }})",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White.copy(alpha = 0.9f),
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (state.hideBalance) {
                            "•••••• ${state.baseCurrency}"
                        } else {
                            formatMoney(
                                if (state.selectedAccountId == null) state.totalBalance else netWorth,
                                state.baseCurrency,
                                language,
                            )
                        },
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                    )
                }
            }
        }

        if (state.accounts.isEmpty()) {
            item {
                EmptyStateCard(
                    title = strings.noAccountsTitle,
                    subtitle = strings.noAccountsSubtitle,
                )
            }
        } else {
            items(state.accounts, key = { it.account.id.value }) { item ->
                val accent = if (item.account.color.value != 0) Color(item.account.color.value) else MonefyColors.PrimaryGreen
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onEditAccount(item.account) }
                        .testTag("account_item_card"),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(accent.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = item.account.icon?.id?.let { resolveCategoryIcon(it) }
                                    ?: Icons.Outlined.AccountBalanceWallet,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.account.name.value,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = if (item.account.includeInBalance) {
                                    strings.includedInBalance
                                } else {
                                    strings.excludedFromBalance
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            text = if (state.hideBalance) {
                                "••••"
                            } else {
                                formatMoney(item.balance, item.account.asset.code, language)
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (item.balance < 0) MonefyColors.ExpenseRed else MonefyColors.DarkGreen,
                        )
                        IconButton(
                            onClick = { onDeleteAccount(item.account.id) },
                            modifier = Modifier.testTag("delete_account_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = strings.delete,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CategoriesAndBudgetsTab(
    state: WalletUiState,
    selectedSubTab: Int,
    onSelectSubTab: (Int) -> Unit,
    onEditCategory: (Category) -> Unit,
    onDeleteCategory: (CategoryId) -> Unit,
    onDeleteBudget: (UUID) -> Unit,
) {
    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current
    val categoryById = state.categories.associateBy { it.id.value }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val chipColors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MonefyColors.PrimaryGreen.copy(alpha = 0.22f),
                    selectedLabelColor = MonefyColors.DarkGreen,
                )
                FilterChip(
                    selected = selectedSubTab == 0,
                    onClick = { onSelectSubTab(0) },
                    label = { Text("${strings.categories} (${state.categories.size})") },
                    colors = chipColors,
                    modifier = Modifier.testTag("chip_categories"),
                )
                FilterChip(
                    selected = selectedSubTab == 1,
                    onClick = { onSelectSubTab(1) },
                    label = { Text("${strings.budgets} (${state.budgets.size})") },
                    colors = chipColors,
                    modifier = Modifier.testTag("chip_budgets"),
                )
            }
        }

        if (selectedSubTab == 0) {
            if (state.categories.isEmpty()) {
                item {
                    EmptyStateCard(
                        title = strings.noCategoriesTitle,
                        subtitle = strings.noCategoriesSubtitle,
                    )
                }
            } else {
                items(state.categories, key = { it.id.value }) { category ->
                    val accent = if (category.color.value != 0) Color(category.color.value) else MonefyColors.PrimaryGreen
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onEditCategory(category) }
                            .testTag("category_item_card"),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 14.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(accent.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = resolveCategoryIcon(category.icon?.id),
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(24.dp),
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = category.name.value,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            IconButton(
                                onClick = { onDeleteCategory(category.id) },
                                modifier = Modifier.testTag("delete_category_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = strings.delete,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        } else {
            if (state.budgets.isEmpty()) {
                item {
                    EmptyStateCard(
                        title = strings.noBudgetsTitle,
                        subtitle = strings.noBudgetsSubtitle,
                    )
                }
            } else {
                items(state.budgets, key = { it.budget.id }) { item ->
                    val progress = if (item.budget.amount > 0) {
                        (item.spent / item.budget.amount).toFloat().coerceIn(0f, 1f)
                    } else 0f
                    val exceeded = item.spent > item.budget.amount
                    val catName = item.budget.categoryIdsSerialized
                        ?.split(",")
                        ?.mapNotNull { runCatching { UUID.fromString(it.trim()) }.getOrNull() }
                        ?.mapNotNull { categoryById[it]?.name?.value }
                        ?.joinToString(", ")
                        ?.ifBlank { null } ?: strings.allCategories

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("budget_item_card"),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.budget.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = catName,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteBudget(item.budget.id) },
                                    modifier = Modifier.testTag("delete_budget_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = strings.delete,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = if (exceeded) MonefyColors.ExpenseRed else MonefyColors.PrimaryGreen,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                            )
                            Text(
                                text = "${formatMoney(item.spent, state.baseCurrency, language)} / ${formatMoney(item.budget.amount, state.baseCurrency, language)}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (exceeded) MonefyColors.ExpenseRed else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EmptyStateCard(
    title: String,
    subtitle: String,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
