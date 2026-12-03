package com.arthas.simpleledger.ui.statistics

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.arthas.simpleledger.model.CurrencyCode
import com.arthas.simpleledger.util.MoneyFormatter
import com.arthas.simpleledger.util.StatsPeriod

@Composable
fun StatisticsScreen(viewModel: StatisticsViewModel, modifier: Modifier = Modifier) {
    val state by viewModel.uiState.collectAsState()
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("\u7edf\u8ba1\u62a5\u8868")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatsPeriod.entries.forEach { period -> FilterChip(state.period == period,
                { viewModel.setPeriod(period) }, label = { Text(period.label) }) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CurrencyCode.entries.forEach { currency -> FilterChip(state.currency == currency,
                { viewModel.setCurrency(currency) }, label = { Text(currency.name) }) }
        }
        Text("${state.range.label} · ${state.currency.name}")
        Text("\u603b\u652f\u51fa\uff1a${MoneyFormatter.formatMinor(state.totalMinor, state.currency, false)}")
        MonthlyComparisonChart(state.currentMonthLabel, state.currentMonthMinor,
            state.previousMonthLabel, state.previousMonthMinor, state.currency)
        HorizontalDivider()
        CategoryPieChart(state.categoryTotals, state.totalMinor, state.currency)
        HorizontalDivider()
        ExpenseLineChart(state.trendPoints, state.currency,
            if (state.period == StatsPeriod.YEAR) "\u6bcf\u6708\u652f\u51fa\u8d8b\u52bf" else "\u6bcf\u65e5\u652f\u51fa\u8d8b\u52bf")
        HorizontalDivider()
        if (state.totalMinor <= 0L) {
            Text("${state.range.label}\u6682\u65e0${state.currency.name}\u652f\u51fa")
        } else {
            Text("\u5206\u7c7b\u660e\u7ec6")
            state.categoryTotals.forEach { row ->
                val percent = row.amountMinor.toDouble() * 100.0 / state.totalMinor.toDouble()
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(row.category.label)
                    Text("${MoneyFormatter.formatMinor(row.amountMinor, state.currency, false)} · ${"%.1f".format(percent)}%")
                }
            }
        }
    }
}
