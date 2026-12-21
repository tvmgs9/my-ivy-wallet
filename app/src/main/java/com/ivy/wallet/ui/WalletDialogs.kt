package com.ivy.wallet.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.ivy.base.model.TransactionType
import com.ivy.data.model.Account
import com.ivy.data.model.Category
import com.ivy.data.model.IntervalType
import com.ivy.data.model.LoanType
import com.ivy.wallet.ui.i18n.LocalAppStrings
import com.ivy.wallet.ui.icons.monefyIconOptions
import com.ivy.wallet.ui.theme.MonefyColors
import java.util.UUID

@Composable
fun AccountEditorDialog(
    initial: Account?,
    defaultCurrency: String,
    onDismiss: () -> Unit,
    onSave: (id: UUID?, name: String, currency: String, colorInt: Int, includeInBalance: Boolean, iconId: String?) -> Unit,
) {
    val strings = LocalAppStrings.current
    var name by remember { mutableStateOf(initial?.name?.value.orEmpty()) }
    var currency by remember { mutableStateOf(initial?.asset?.code ?: defaultCurrency) }
    var selectedColor by remember {
        mutableIntStateOf(initial?.color?.value ?: MonefyColors.CategoryPalette.first().toArgb())
    }
    var selectedIcon by remember { mutableStateOf(initial?.icon?.id ?: "cash") }
    var includeInBalance by remember { mutableStateOf(initial?.includeInBalance ?: true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) strings.newAccount else strings.editAccount) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(strings.accountName) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("account_name_input"),
                )
                Text(strings.currency, style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    commonCurrencies.forEach { code ->
                        FilterChip(
                            selected = currency == code,
                            onClick = { currency = code },
                            label = { Text(code) },
                        )
                    }
                }
                Text(strings.chooseColor, style = MaterialTheme.typography.labelLarge)
                ColorPickerRow(selectedColor = selectedColor, onSelect = { selectedColor = it })
                Text(strings.chooseIcon, style = MaterialTheme.typography.labelLarge)
                IconPickerGrid(
                    selectedIconId = selectedIcon,
                    accentColor = Color(selectedColor),
                    onSelect = { selectedIcon = it },
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(strings.includeInTotalBalance)
                    Switch(checked = includeInBalance, onCheckedChange = { includeInBalance = it })
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onSave(initial?.id?.value, name, currency, selectedColor, includeInBalance, selectedIcon)
                },
                modifier = Modifier.testTag("save_account_button"),
            ) {
                Text(strings.save)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancel) } },
    )
}

@Composable
fun CategoryEditorDialog(
    initial: Category?,
    onDismiss: () -> Unit,
    onSave: (id: UUID?, name: String, colorInt: Int, iconId: String?) -> Unit,
) {
    val strings = LocalAppStrings.current
    var name by remember { mutableStateOf(initial?.name?.value.orEmpty()) }
    var selectedColor by remember {
        mutableIntStateOf(initial?.color?.value ?: MonefyColors.CategoryPalette[1].toArgb())
    }
    var selectedIcon by remember { mutableStateOf(initial?.icon?.id ?: "groceries") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) strings.newCategory else strings.editCategory) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(strings.categoryName) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("category_name_input"),
                )
                Text(strings.chooseColor, style = MaterialTheme.typography.labelLarge)
                ColorPickerRow(selectedColor = selectedColor, onSelect = { selectedColor = it })
                Text(strings.chooseIcon, style = MaterialTheme.typography.labelLarge)
                IconPickerGrid(
                    selectedIconId = selectedIcon,
                    accentColor = Color(selectedColor),
                    onSelect = { selectedIcon = it },
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(initial?.id?.value, name, selectedColor, selectedIcon) },
                modifier = Modifier.testTag("save_category_button"),
            ) {
                Text(strings.save)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancel) } },
    )
}

@Composable
fun BudgetEditorDialog(
    categories: List<Category>,
    onDismiss: () -> Unit,
    onSave: (name: String, amount: String, categoryId: UUID?) -> Unit,
) {
    val strings = LocalAppStrings.current
    var name by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var categoryId by remember { mutableStateOf<UUID?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.newBudget) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(strings.budgetName) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it },
                    label = { Text(strings.limitAmount) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (categories.isNotEmpty()) {
                    Text(strings.category, style = MaterialTheme.typography.labelLarge)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        FilterChip(
                            selected = categoryId == null,
                            onClick = { categoryId = null },
                            label = { Text(strings.allCategories) },
                        )
                        categories.forEach { cat ->
                            FilterChip(
                                selected = categoryId == cat.id.value,
                                onClick = { categoryId = cat.id.value },
                                label = { Text(cat.name.value) },
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(name, amount, categoryId) }) { Text(strings.save) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancel) } },
    )
}

@Composable
fun LoanEditorDialog(
    onDismiss: () -> Unit,
    onSave: (name: String, amount: String, type: LoanType, colorInt: Int, note: String) -> Unit,
) {
    val strings = LocalAppStrings.current
    var name by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(LoanType.LEND) }
    var note by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.newLoan) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = type == LoanType.LEND,
                        onClick = { type = LoanType.LEND },
                        label = { Text(strings.lent) },
                    )
                    FilterChip(
                        selected = type == LoanType.BORROW,
                        onClick = { type = LoanType.BORROW },
                        label = { Text(strings.borrowed) },
                    )
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(strings.personOrLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it },
                    label = { Text(strings.amount) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text(strings.noteOptional) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val color = if (type == LoanType.LEND) MonefyColors.IncomeGreen else MonefyColors.Yellow
                    onSave(name, amount, type, color.toArgb(), note)
                },
            ) { Text(strings.save) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancel) } },
    )
}

@Composable
fun PlannedPaymentEditorDialog(
    accounts: List<Account>,
    categories: List<Category>,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        amount: String,
        type: TransactionType,
        accountId: UUID?,
        categoryId: UUID?,
        intervalType: IntervalType,
        oneTime: Boolean,
    ) -> Unit,
) {
    val strings = LocalAppStrings.current
    var title by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(TransactionType.EXPENSE) }
    var accountId by remember { mutableStateOf(accounts.firstOrNull()?.id?.value) }
    var categoryId by remember { mutableStateOf<UUID?>(null) }
    var interval by remember { mutableStateOf(IntervalType.MONTH) }
    var oneTime by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.newPlannedPayment) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = type == TransactionType.EXPENSE,
                        onClick = { type = TransactionType.EXPENSE },
                        label = { Text(strings.expense) },
                    )
                    FilterChip(
                        selected = type == TransactionType.INCOME,
                        onClick = { type = TransactionType.INCOME },
                        label = { Text(strings.income) },
                    )
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(strings.titleOptional) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it },
                    label = { Text(strings.amount) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (accounts.isNotEmpty()) {
                    Text(strings.account, style = MaterialTheme.typography.labelLarge)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        accounts.forEach { acc ->
                            FilterChip(
                                selected = accountId == acc.id.value,
                                onClick = { accountId = acc.id.value },
                                label = { Text(acc.name.value) },
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(strings.oneTimePayment)
                    Switch(checked = oneTime, onCheckedChange = { oneTime = it })
                }
                if (!oneTime) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        listOf(
                            IntervalType.DAY to strings.day,
                            IntervalType.WEEK to strings.week,
                            IntervalType.MONTH to strings.month,
                            IntervalType.YEAR to strings.year,
                        ).forEach { (itv, label) ->
                            FilterChip(
                                selected = interval == itv,
                                onClick = { interval = itv },
                                label = { Text(label) },
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(title, amount, type, accountId, categoryId, interval, oneTime) },
            ) { Text(strings.save) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancel) } },
    )
}

@Composable
private fun ColorPickerRow(
    selectedColor: Int,
    onSelect: (Int) -> Unit,
) {
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        MonefyColors.CategoryPalette.forEachIndexed { idx, color ->
            val argb = color.toArgb()
            val selected = selectedColor == argb
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(color)
                    .then(
                        if (selected) {
                            Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                        } else {
                            Modifier
                        }
                    )
                    .semantics { contentDescription = "Color option ${idx + 1}" }
                    .clickable { onSelect(argb) },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun IconPickerGrid(
    selectedIconId: String,
    accentColor: Color,
    onSelect: (String) -> Unit,
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        monefyIconOptions.forEach { option ->
            val selected = selectedIconId.equals(option.id, ignoreCase = true)
            Surface(
                onClick = { onSelect(option.id) },
                shape = RoundedCornerShape(10.dp),
                color = if (selected) MonefyColors.PrimaryGreen else MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (selected) MonefyColors.DarkGreen else MaterialTheme.colorScheme.outline,
                ),
                modifier = Modifier
                    .size(48.dp)
                    .testTag("icon_option_${option.id}"),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = option.icon,
                        contentDescription = option.id,
                        tint = if (selected) Color.White else accentColor,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
        }
    }
}
