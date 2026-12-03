package com.arthas.simpleledger.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.arthas.simpleledger.model.CurrencyCode
import com.arthas.simpleledger.ui.ChoiceChips

@Composable
fun SettingsScreen(viewModel: SettingsViewModel, modifier: Modifier = Modifier) {
    val defaultCurrency by viewModel.defaultCurrency.collectAsState()
    Column(modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("\u9ed8\u8ba4\u5e01\u79cd")
        Text("\u65b0\u589e\u8bb0\u5f55\u65f6\u4f1a\u81ea\u52a8\u4f7f\u7528\u6b64\u5e01\u79cd\uff0c\u4e5f\u53ef\u4ee5\u5355\u7b14\u4fee\u6539\u3002")
        ChoiceChips(CurrencyCode.entries, defaultCurrency, { it.name }, viewModel::setDefaultCurrency)
        Text("\u6570\u636e\u4fdd\u5b58\u5728\u672c\u673a\u3002\u66f4\u591a\u529f\u80fd\u53ef\u4ee5\u5728\u540e\u7eed\u7248\u672c\u6dfb\u52a0\u3002")
    }
}
