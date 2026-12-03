package com.arthas.simpleledger.ui.add

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.arthas.simpleledger.data.SettingsRepository
import com.arthas.simpleledger.data.TransactionEntity
import com.arthas.simpleledger.data.TransactionRepository
import com.arthas.simpleledger.model.Category
import com.arthas.simpleledger.model.CurrencyCode
import com.arthas.simpleledger.util.MoneyFormatter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId

data class AddUiState(
    val amount: String = "",
    val currency: CurrencyCode = CurrencyCode.PHP,
    val category: Category? = null,
    val note: String = "",
    val date: LocalDate = LocalDate.now(),
    val savedMessage: String? = null,
    val canSave: Boolean = false
)

class AddViewModel(
    private val repository: TransactionRepository,
    settingsRepository: SettingsRepository
) : ViewModel() {
    private val amount = MutableStateFlow("")
    private val currency = MutableStateFlow(CurrencyCode.PHP)
    private val category = MutableStateFlow<Category?>(null)
    private val note = MutableStateFlow("")
    private val date = MutableStateFlow(LocalDate.now())
    private val savedMessage = MutableStateFlow<String?>(null)

    val uiState: StateFlow<AddUiState> =
        combine(amount, currency, category, note, date, savedMessage) { amount, currency, category, note, date, message ->
            AddUiState(
                amount = amount,
                currency = currency,
                category = category,
                note = note,
                date = date,
                savedMessage = message,
                canSave = MoneyFormatter.parseToMinor(amount) != null && category != null
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AddUiState())

    init {
        viewModelScope.launch {
            settingsRepository.defaultCurrency.collect { currency.value = it }
        }
    }

    fun setAmount(value: String) {
        if (value.isEmpty() || value.matches(Regex("""\d{0,9}(\.\d{0,2})?"""))) {
            amount.value = value
            savedMessage.value = null
        }
    }

    fun setCurrency(value: CurrencyCode) {
        currency.value = value
    }

    fun setCategory(value: Category) {
        category.value = value
    }

    fun setNote(value: String) {
        note.value = value.take(80)
    }

    fun setDate(value: LocalDate) { date.value = value }

    fun applyReceipt(amountText: String?, description: String, detectedCategory: Category?) {
        amountText?.let { if (MoneyFormatter.parseToMinor(it) != null) amount.value = it }
        if (description.isNotBlank()) note.value = description.take(80)
        detectedCategory?.let { category.value = it }
        savedMessage.value = null
    }

    fun setStatusMessage(message: String?) {
        savedMessage.value = message
    }

    fun save() {
        val minor = MoneyFormatter.parseToMinor(amount.value) ?: return
        val selectedCategory = category.value ?: return
        viewModelScope.launch {
            repository.add(
                TransactionEntity(
                    amountMinor = minor,
                    currency = currency.value,
                    category = selectedCategory,
                    timestamp = date.value.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli(),
                    note = note.value.ifBlank { null }
                )
            )
            amount.value = ""
            note.value = ""
            date.value = LocalDate.now()
            savedMessage.value = "\u5df2\u4fdd\u5b58"
        }
    }
}
