package com.ivy.wallet.ui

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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.ivy.base.model.TransactionType
import com.ivy.data.model.Account
import com.ivy.data.model.Category
import com.ivy.wallet.ui.components.formatFullDate
import com.ivy.wallet.ui.i18n.LocalAppLanguage
import com.ivy.wallet.ui.i18n.LocalAppStrings
import com.ivy.wallet.ui.icons.resolveCategoryIcon
import com.ivy.wallet.ui.theme.MonefyColors
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.time.Instant
import java.time.ZoneId
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalculatorEntryDialog(
    initialDraft: TransactionDraft,
    accounts: List<Account>,
    categories: List<Category>,
    onDismiss: () -> Unit,
    onCreateCategoryQuick: () -> Unit,
    onSave: (TransactionDraft) -> Unit,
) {
    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current
    val layoutDirection = LocalLayoutDirection.current

    var type by remember { mutableStateOf(initialDraft.type) }
    var expression by remember {
        mutableStateOf(
            if (initialDraft.amount.isNotBlank()) {
                initialDraft.amount.removeSuffix(".0")
            } else {
                "0"
            }
        )
    }
    var title by remember { mutableStateOf(initialDraft.title) }
    var description by remember { mutableStateOf(initialDraft.description) }
    var accountId by remember { mutableStateOf(initialDraft.accountId ?: accounts.firstOrNull()?.id?.value) }
    var toAccountId by remember {
        mutableStateOf(
            initialDraft.toAccountId ?: accounts.firstOrNull { it.id.value != accountId }?.id?.value
        )
    }
    var categoryId by remember { mutableStateOf(initialDraft.categoryId) }
    var dateTime by remember { mutableStateOf(initialDraft.dateTime) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showCategoryGrid by remember { mutableStateOf(initialDraft.id != null && initialDraft.type != TransactionType.TRANSFER) }

    val selectedAccount = accounts.firstOrNull { it.id.value == accountId }
    val selectedCategory = categories.firstOrNull { it.id.value == categoryId }
    val currencyCode = selectedAccount?.asset?.code ?: "USD"

    val headerTitle = when {
        initialDraft.id != null -> strings.editTransaction
        type == TransactionType.EXPENSE -> strings.newExpense
        type == TransactionType.INCOME -> strings.newIncome
        else -> strings.newTransfer
    }

    fun evaluateCurrent(): Double? = evaluateArithmetic(expression)

    fun formatResult(value: Double): String {
        val df = DecimalFormat("0.######", DecimalFormatSymbols.getInstance(Locale.US))
        return df.format(value)
    }

    fun onKeyPress(key: String) {
        when (key) {
            "=" -> {
                evaluateCurrent()?.let { expression = formatResult(it) }
            }
            "+", "-", "*", "/" -> {
                if (expression.isEmpty()) return
                val last = expression.last()
                expression = if (last in listOf('+', '-', '*', '/')) {
                    expression.dropLast(1) + key
                } else {
                    expression + key
                }
            }
            "." -> {
                val lastSegment = expression.takeLastWhile { it !in listOf('+', '-', '*', '/') }
                if (!lastSegment.contains('.')) {
                    expression = if (lastSegment.isEmpty()) "${expression}0." else "$expression."
                }
            }
            else -> {
                expression = if (expression == "0") key else expression + key
            }
        }
    }

    fun onBackspace() {
        expression = if (expression.length <= 1) "0" else expression.dropLast(1)
    }

    fun submitSave(overrideCategoryId: java.util.UUID? = categoryId) {
        val numeric = evaluateCurrent()
        val amountStr = numeric?.let { formatResult(it) } ?: expression
        onSave(
            initialDraft.copy(
                type = type,
                amount = amountStr,
                title = title,
                description = description,
                accountId = accountId,
                toAccountId = toAccountId,
                categoryId = if (type == TransactionType.TRANSFER) null else overrideCategoryId,
                dateTime = dateTime,
            )
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background,
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Monefy light green header bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MonefyColors.PrimaryGreen)
                            .statusBarsPadding()
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("entry_cancel_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = strings.cancel,
                                tint = Color.White,
                            )
                        }
                        Text(
                            text = headerTitle,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    // Body scrollable area
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        // Transaction type switcher chips
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            listOf(
                                TransactionType.EXPENSE to strings.expense,
                                TransactionType.INCOME to strings.income,
                                TransactionType.TRANSFER to strings.transfer,
                            ).forEach { (txType, label) ->
                                val selected = type == txType
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        type = txType
                                        if (txType == TransactionType.TRANSFER) {
                                            showCategoryGrid = false
                                        }
                                    },
                                    label = { Text(label, maxLines = 1) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = when (txType) {
                                            TransactionType.EXPENSE -> MonefyColors.ExpenseRed.copy(alpha = 0.16f)
                                            TransactionType.INCOME -> MonefyColors.PrimaryGreen.copy(alpha = 0.24f)
                                            TransactionType.TRANSFER -> MonefyColors.TransferBlue.copy(alpha = 0.18f)
                                        },
                                        selectedLabelColor = when (txType) {
                                            TransactionType.EXPENSE -> MonefyColors.ExpenseRed
                                            TransactionType.INCOME -> MonefyColors.DarkGreen
                                            TransactionType.TRANSFER -> MonefyColors.TransferBlue
                                        },
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("tx_type_${txType.name.lowercase()}"),
                                )
                            }
                        }

                        // Clickable date header (matching Monefy screenshot)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showDatePicker = true }
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CalendarMonth,
                                contentDescription = null,
                                tint = MonefyColors.DarkGreen,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = formatFullDate(dateTime, language),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onBackground,
                                fontWeight = FontWeight.Medium,
                            )
                        }

                        // Iconic large green Monefy Amount Banner
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MonefyColors.PrimaryGreen,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("tx_amount_banner"),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(end = 10.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Payments,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(22.dp),
                                    )
                                    Text(
                                        text = currencyCode,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MonefyColors.DarkGreen,
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .width(1.dp)
                                        .height(38.dp)
                                        .background(Color.White.copy(alpha = 0.6f)),
                                )
                                Text(
                                    text = expression
                                        .replace("*", "×")
                                        .replace("/", "÷"),
                                    style = MaterialTheme.typography.displayLarge.copy(fontSize = 32.sp),
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(horizontal = 8.dp),
                                )
                                IconButton(
                                    onClick = ::onBackspace,
                                    modifier = Modifier.testTag("calc_backspace"),
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Outlined.Backspace,
                                        contentDescription = strings.delete,
                                        tint = Color.White,
                                    )
                                }
                            }
                        }

                        // Note / Title field
                        OutlinedTextField(
                            value = title,
                            onValueChange = { title = it },
                            placeholder = { Text(strings.noteOptional) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.EditNote,
                                    contentDescription = null,
                                    tint = MonefyColors.TextSecondary,
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("tx_title_input"),
                        )

                        // Account selector chips
                        if (accounts.isEmpty()) {
                            Text(
                                text = strings.createAccountFirst,
                                color = MonefyColors.ExpenseRed,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                        } else {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = if (type == TransactionType.TRANSFER) "${strings.fromAccount}:" else "${strings.account}:",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                accounts.forEach { acc ->
                                    FilterChip(
                                        selected = accountId == acc.id.value,
                                        onClick = { accountId = acc.id.value },
                                        label = { Text(acc.name.value, maxLines = 1) },
                                    )
                                }
                            }
                            if (type == TransactionType.TRANSFER) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "${strings.toAccount}:",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    accounts.forEach { acc ->
                                        FilterChip(
                                            selected = toAccountId == acc.id.value,
                                            onClick = { toAccountId = acc.id.value },
                                            label = { Text(acc.name.value, maxLines = 1) },
                                        )
                                    }
                                }
                            }
                        }

                        // Switch between Calculator Keypad & 3-column Colorful Category Icon Grid
                        if (showCategoryGrid && type != TransactionType.TRANSFER) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(276.dp),
                            ) {
                                LazyVerticalGrid(
                                    columns = GridCells.Fixed(3),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    contentPadding = PaddingValues(vertical = 4.dp),
                                ) {
                                    items(categories, key = { it.id.value }) { cat ->
                                        val isSelected = categoryId == cat.id.value
                                        val accent = if (cat.color.value != 0) Color(cat.color.value) else MonefyColors.PrimaryGreen
                                        Surface(
                                            onClick = { categoryId = if (isSelected) null else cat.id.value },
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (isSelected) MonefyColors.SoftGreenTint else MaterialTheme.colorScheme.surface,
                                            border = BorderStroke(
                                                width = if (isSelected) 2.dp else 1.dp,
                                                color = if (isSelected) MonefyColors.PrimaryGreen else MaterialTheme.colorScheme.outline,
                                            ),
                                            modifier = Modifier
                                                .height(84.dp)
                                                .testTag("pick_category_${cat.name.value}"),
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .padding(6.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.Center,
                                            ) {
                                                Icon(
                                                    imageVector = resolveCategoryIcon(cat.icon?.id),
                                                    contentDescription = cat.name.value,
                                                    tint = accent,
                                                    modifier = Modifier.size(30.dp),
                                                )
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(
                                                    text = cat.name.value,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                    color = accent,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                        }
                                    }
                                    item {
                                        Surface(
                                            onClick = onCreateCategoryQuick,
                                            shape = RoundedCornerShape(10.dp),
                                            color = MaterialTheme.colorScheme.surface,
                                            border = BorderStroke(1.dp, MonefyColors.PrimaryGreen),
                                            modifier = Modifier
                                                .height(84.dp)
                                                .testTag("quick_add_category_tile"),
                                        ) {
                                            Column(
                                                modifier = Modifier.fillMaxSize(),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.Center,
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Add,
                                                    contentDescription = strings.newCategory,
                                                    tint = MonefyColors.PrimaryGreen,
                                                    modifier = Modifier.size(28.dp),
                                                )
                                                Text(
                                                    text = strings.newCategory,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MonefyColors.PrimaryGreen,
                                                    maxLines = 1,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            // Keep calculator digits strictly LTR
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                CalculatorKeypad(
                                    onKeyPress = ::onKeyPress,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    }

                    // Bottom action bar: Toggle Category/Calculator + Save button
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shadowElevation = 6.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (type != TransactionType.TRANSFER) {
                                Surface(
                                    onClick = { showCategoryGrid = !showCategoryGrid },
                                    shape = RoundedCornerShape(10.dp),
                                    color = MonefyColors.SoftGreenTint,
                                    border = BorderStroke(1.dp, MonefyColors.PrimaryGreen),
                                    modifier = Modifier
                                        .height(50.dp)
                                        .testTag("toggle_category_picker_button"),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Icon(
                                            imageVector = if (showCategoryGrid) Icons.Outlined.Calculate else Icons.Outlined.Category,
                                            contentDescription = strings.chooseCategory,
                                            tint = MonefyColors.DarkGreen,
                                            modifier = Modifier.size(20.dp),
                                        )
                                        Text(
                                            text = if (showCategoryGrid) "123" else (selectedCategory?.name?.value ?: strings.chooseCategory),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MonefyColors.DarkGreen,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                            Button(
                                onClick = { submitSave() },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MonefyColors.PrimaryGreen,
                                    contentColor = Color.White,
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("save_tx_button"),
                            ) {
                                Text(
                                    text = if (selectedCategory != null && type != TransactionType.TRANSFER) {
                                        "${strings.save} • ${selectedCategory.name.value}"
                                    } else {
                                        strings.save
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = dateTime.toEpochMilli(),
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            val pickedLocal = Instant.ofEpochMilli(millis)
                                .atZone(ZoneId.of("UTC"))
                                .toLocalDate()
                            val currentLocalTime = dateTime.atZone(ZoneId.systemDefault()).toLocalTime()
                            dateTime = pickedLocal.atTime(currentLocalTime)
                                .atZone(ZoneId.systemDefault())
                                .toInstant()
                        }
                        showDatePicker = false
                    },
                ) {
                    Text(strings.save)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(strings.cancel)
                }
            },
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
private fun CalculatorKeypad(
    onKeyPress: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val rows = listOf(
        listOf("1" to "1", "2" to "2", "3" to "3", "+" to "+"),
        listOf("4" to "4", "5" to "5", "6" to "6", "-" to "−"),
        listOf("7" to "7", "8" to "8", "9" to "9", "*" to "×"),
        listOf("." to ".", "0" to "0", "=" to "=", "/" to "÷"),
    )

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        rows.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                row.forEach { (value, label) ->
                    val isOp = value in listOf("+", "-", "*", "/", "=")
                    Surface(
                        onClick = { onKeyPress(value) },
                        shape = RoundedCornerShape(10.dp),
                        color = if (value == "=") {
                            MonefyColors.SoftGreenTint
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (isOp) MonefyColors.PrimaryGreen.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outline,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(60.dp)
                            .testTag("calc_key_$value"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = if (isOp) FontWeight.Bold else FontWeight.Medium,
                                color = if (isOp) MonefyColors.DarkGreen else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Pure Kotlin recursive-descent arithmetic evaluator supporting +, -, *, / and decimals.
 */
private fun evaluateArithmetic(raw: String): Double? {
    var cleaned = raw.trim().replace(',', '.').replace('×', '*').replace('÷', '/').replace('−', '-')
    while (cleaned.isNotEmpty() && cleaned.last() in listOf('+', '-', '*', '/', '.')) {
        cleaned = cleaned.dropLast(1)
    }
    if (cleaned.isEmpty()) return null

    var pos = 0

    fun peek(): Char? = if (pos < cleaned.length) cleaned[pos] else null

    fun parseNumber(): Double? {
        val start = pos
        while (peek()?.let { it.isDigit() || it == '.' } == true) pos++
        if (pos == start) return null
        return cleaned.substring(start, pos).toDoubleOrNull()
    }

    fun parseFactor(): Double? {
        val ch = peek()
        if (ch == '+') {
            pos++
            return parseFactor()
        }
        if (ch == '-') {
            pos++
            return parseFactor()?.let { -it }
        }
        return parseNumber()
    }

    fun parseTerm(): Double? {
        var acc = parseFactor() ?: return null
        while (true) {
            val op = peek()
            if (op == '*' || op == '/') {
                pos++
                val rhs = parseFactor() ?: return null
                acc = if (op == '*') acc * rhs else {
                    if (rhs == 0.0) return null else acc / rhs
                }
            } else {
                break
            }
        }
        return acc
    }

    fun parseExpr(): Double? {
        var acc = parseTerm() ?: return null
        while (true) {
            val op = peek()
            if (op == '+' || op == '-') {
                pos++
                val rhs = parseTerm() ?: return null
                acc = if (op == '+') acc + rhs else acc - rhs
            } else {
                break
            }
        }
        return acc
    }

    val result = parseExpr() ?: return null
    return if (pos == cleaned.length && result.isFinite()) result else null
}
