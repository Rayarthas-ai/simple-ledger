package com.arthas.simpleledger.ui.history

import android.app.DatePickerDialog
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.arthas.simpleledger.data.TransactionEntity
import com.arthas.simpleledger.model.Category
import com.arthas.simpleledger.model.CurrencyCode
import com.arthas.simpleledger.ui.ChoiceChips
import com.arthas.simpleledger.ui.TextChip
import com.arthas.simpleledger.util.MoneyFormatter
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun HistoryScreen(viewModel: HistoryViewModel, modifier: Modifier = Modifier) {
    val state by viewModel.uiState.collectAsState()
    var selected by remember { mutableStateOf<TransactionEntity?>(null) }
    Column(modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("\u5386\u53f2\u8bb0\u5f55")
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextChip("\u5168\u90e8\u5e01\u79cd") { viewModel.setCurrency(null) }
            CurrencyCode.entries.forEach { currency -> TextChip(currency.name) { viewModel.setCurrency(currency) } }
        }
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextChip("\u5168\u90e8\u7c7b\u522b") { viewModel.setCategory(null) }
            Category.entries.forEach { category -> TextChip(category.label) { viewModel.setCategory(category) } }
        }
        if (state.transactions.isEmpty()) Text("\u8fd8\u6ca1\u6709\u8bb0\u5f55\uff0c\u6dfb\u52a0\u4e00\u7b14\u652f\u51fa\u5f00\u59cb\u8bb0\u8d26\u5427\u3002")
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(state.transactions, key = { it.id }) { item -> TransactionRow(item) { selected = item } }
        }
    }
    selected?.let { item ->
        val context = LocalContext.current
        var amount by remember(item.id) { mutableStateOf(MoneyFormatter.formatMinor(item.amountMinor, item.currency, false).replace(",", "")) }
        var currency by remember(item.id) { mutableStateOf(item.currency) }
        var category by remember(item.id) { mutableStateOf(item.category) }
        var note by remember(item.id) { mutableStateOf(item.note.orEmpty()) }
        var date by remember(item.id) { mutableStateOf(Instant.ofEpochMilli(item.timestamp).atZone(ZoneId.systemDefault()).toLocalDate()) }
        AlertDialog(onDismissRequest = { selected = null }, title = { Text("\u7f16\u8f91\u8bb0\u5f55") }, text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(amount, { if (it.isEmpty() || it.matches(Regex("""\d{0,9}(\.\d{0,2})?"""))) amount = it },
                    label = { Text("\u91d1\u989d") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                ChoiceChips(CurrencyCode.entries, currency, { it.name }, { currency = it })
                ChoiceChips(Category.entries, category, { it.label }, { category = it })
                OutlinedTextField(note, { note = it.take(80) }, label = { Text("\u5546\u54c1\u540d\u79f0\u6216\u5907\u6ce8") })
                TextButton(onClick = {
                    DatePickerDialog(context, { _, year, month, day -> date = LocalDate.of(year, month + 1, day) },
                        date.year, date.monthValue - 1, date.dayOfMonth).show()
                }) { Text("\u65e5\u671f\uff1a$date") }
            }
        }, confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = { viewModel.delete(item); selected = null }) { Text("\u5220\u9664") }
                Button(onClick = {
                    val minor = MoneyFormatter.parseToMinor(amount) ?: return@Button
                    val timestamp = date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
                    viewModel.update(item.copy(amountMinor = minor, currency = currency, category = category,
                        note = note.ifBlank { null }, timestamp = timestamp))
                    selected = null
                }) { Text("\u4fdd\u5b58") }
            }
        }, dismissButton = { TextButton(onClick = { selected = null }) { Text("\u5173\u95ed") } })
    }
}

@Composable
private fun TransactionRow(item: TransactionEntity, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween) {
        Column {
            Text(item.note?.takeIf { it.isNotBlank() } ?: item.category.label)
            Text("${item.category.label} \u00b7 ${formatDate(item.timestamp)}")
        }
        Text(MoneyFormatter.formatMinor(item.amountMinor, item.currency))
    }
}

private fun formatDate(timestamp: Long): String = Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault())
    .toLocalDate().format(DateTimeFormatter.ISO_LOCAL_DATE)
