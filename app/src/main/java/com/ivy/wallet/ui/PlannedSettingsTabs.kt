package com.ivy.wallet.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.EventRepeat
import androidx.compose.material.icons.outlined.Handshake
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ivy.base.legacy.Theme
import com.ivy.base.model.TransactionType
import com.ivy.data.db.entity.PlannedPaymentRuleEntity
import com.ivy.data.model.LoanType
import com.ivy.domain.features.Features
import com.ivy.ui.component.OpenSourceCard
import com.ivy.wallet.ui.components.formatMoney
import com.ivy.wallet.ui.i18n.AppLanguage
import com.ivy.wallet.ui.i18n.LocalAppLanguage
import com.ivy.wallet.ui.i18n.LocalAppStrings
import com.ivy.wallet.ui.theme.MonefyColors
import kotlinx.coroutines.launch
import java.util.UUID

@Composable
fun PlannedAndLoansTab(
    state: WalletUiState,
    selectedSubTab: Int,
    onSelectSubTab: (Int) -> Unit,
    onPayPlannedPayment: (PlannedPaymentRuleEntity) -> Unit,
    onDeletePlannedPayment: (UUID) -> Unit,
    onDeleteLoan: (UUID) -> Unit,
) {
    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current
    val accountById = state.accounts.associate { it.account.id.value to it.account }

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
                    label = { Text("${strings.plannedPayments} (${state.plannedPayments.size})") },
                    colors = chipColors,
                    modifier = Modifier.testTag("chip_planned"),
                )
                FilterChip(
                    selected = selectedSubTab == 1,
                    onClick = { onSelectSubTab(1) },
                    label = { Text("${strings.loans} (${state.loans.size})") },
                    colors = chipColors,
                    modifier = Modifier.testTag("chip_loans"),
                )
            }
        }

        if (selectedSubTab == 0) {
            if (state.plannedPayments.isEmpty()) {
                item {
                    EmptyStateCard(
                        title = strings.noPlannedTitle,
                        subtitle = strings.noPlannedSubtitle,
                    )
                }
            } else {
                items(state.plannedPayments, key = { it.id }) { rule ->
                    val acc = accountById[rule.accountId]
                    val isIncome = rule.type == TransactionType.INCOME
                    val accent = if (isIncome) MonefyColors.IncomeGreen else MonefyColors.ExpenseRed
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("planned_item_card"),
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
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(accent.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.EventRepeat,
                                    contentDescription = null,
                                    tint = accent,
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = rule.title ?: if (isIncome) strings.income else strings.expense,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                val schedule = if (rule.oneTime) {
                                    strings.oneTime
                                } else {
                                    val unit = when (rule.intervalType?.name?.uppercase()) {
                                        "DAY" -> strings.day
                                        "WEEK" -> strings.week
                                        "YEAR" -> strings.year
                                        else -> strings.month
                                    }
                                    "${strings.everyPrefix} $unit"
                                }
                                Text(
                                    text = listOfNotNull(acc?.name?.value, schedule).joinToString(" • "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = "${if (isIncome) "+" else "-"}${formatMoney(rule.amount, acc?.asset?.code ?: state.baseCurrency, language)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = accent,
                                )
                            }
                            IconButton(
                                onClick = { onPayPlannedPayment(rule) },
                                modifier = Modifier.testTag("pay_planned_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Check,
                                    contentDescription = strings.save,
                                    tint = MonefyColors.IncomeGreen,
                                )
                            }
                            IconButton(
                                onClick = { onDeletePlannedPayment(rule.id) },
                                modifier = Modifier.testTag("delete_planned_button"),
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
            if (state.loans.isEmpty()) {
                item {
                    EmptyStateCard(
                        title = strings.noLoansTitle,
                        subtitle = strings.noLoansSubtitle,
                    )
                }
            } else {
                items(state.loans, key = { it.id }) { loan ->
                    val isLend = loan.type == LoanType.LEND
                    val accent = if (isLend) MonefyColors.IncomeGreen else MonefyColors.Yellow
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("loan_item_card"),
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
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(accent.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Handshake,
                                    contentDescription = null,
                                    tint = if (isLend) MonefyColors.DarkGreen else MonefyColors.TextPrimary,
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = loan.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = buildString {
                                        append(if (isLend) strings.lent else strings.borrowed)
                                        loan.note?.let { append(" • $it") }
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Text(
                                text = formatMoney(loan.amount, state.baseCurrency, language),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (isLend) MonefyColors.IncomeGreen else MonefyColors.ExpenseRed,
                            )
                            IconButton(
                                onClick = { onDeleteLoan(loan.id) },
                                modifier = Modifier.testTag("delete_loan_button"),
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
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsTab(
    state: WalletUiState,
    features: Features,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSelectCurrency: (String) -> Unit,
    onSelectTheme: (Theme) -> Unit,
    onSyncExchangeRates: () -> Unit,
    onOpenGitHub: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val chipColors = FilterChipDefaults.filterChipColors(
        selectedContainerColor = MonefyColors.PrimaryGreen.copy(alpha = 0.24f),
        selectedLabelColor = MonefyColors.DarkGreen,
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Language selector (Arabic primary RTL, French, English)
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Language,
                            contentDescription = null,
                            tint = MonefyColors.DarkGreen,
                        )
                        Text(
                            text = strings.language,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppLanguage.entries.forEach { lang ->
                            FilterChip(
                                selected = state.language == lang,
                                onClick = { onSelectLanguage(lang) },
                                label = { Text(lang.nativeName, fontWeight = FontWeight.SemiBold) },
                                colors = chipColors,
                                modifier = Modifier.testTag("language_chip_${lang.code}"),
                            )
                        }
                    }
                }
            }
        }

        // Base Currency
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = strings.baseCurrency,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        commonCurrencies.forEach { code ->
                            FilterChip(
                                selected = state.baseCurrency == code,
                                onClick = { onSelectCurrency(code) },
                                label = { Text(code) },
                                colors = chipColors,
                                modifier = Modifier.testTag("currency_chip_$code"),
                            )
                        }
                    }
                }
            }
        }

        // Theme selector
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = strings.theme,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            Theme.LIGHT to strings.themeLight,
                            Theme.AUTO to strings.themeSystem,
                            Theme.DARK to strings.themeDark,
                            Theme.AMOLED_DARK to strings.themeAmoled,
                        ).forEach { (theme, label) ->
                            FilterChip(
                                selected = state.theme == theme,
                                onClick = { onSelectTheme(theme) },
                                label = { Text(label) },
                                colors = chipColors,
                                modifier = Modifier.testTag("theme_chip_${theme.name.lowercase()}"),
                            )
                        }
                    }
                }
            }
        }

        // Exchange Rates Sync
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "${strings.exchangeRates} (${state.exchangeRates.size} ${strings.cachedSuffix})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Button(
                        onClick = onSyncExchangeRates,
                        enabled = !state.isSyncingRates,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MonefyColors.PrimaryGreen,
                            contentColor = Color.White,
                        ),
                        modifier = Modifier.testTag("sync_rates_button"),
                    ) {
                        if (state.isSyncingRates) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = Color.White,
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        } else {
                            Icon(
                                imageVector = Icons.Outlined.Sync,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Text("${strings.syncRatesFor} ${state.baseCurrency}")
                    }
                    state.syncStatusMessage?.let { msg ->
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        // Existing Ivy Wallet Feature Flags
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = strings.featureFlags,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    features.allFeatures.forEach { feature ->
                        val enabled = feature.asEnabledState()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = feature.name ?: feature.key,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                feature.description?.let { desc ->
                                    Text(
                                        text = desc,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            Switch(
                                checked = enabled,
                                onCheckedChange = { checked ->
                                    scope.launch {
                                        feature.set(context, checked)
                                    }
                                },
                                modifier = Modifier.testTag("feature_toggle_${feature.key}"),
                            )
                        }
                    }
                }
            }
        }

        item {
            OpenSourceCard()
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}
