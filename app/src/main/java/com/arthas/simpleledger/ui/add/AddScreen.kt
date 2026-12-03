package com.arthas.simpleledger.ui.add

import android.app.DatePickerDialog
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.arthas.simpleledger.model.Category
import com.arthas.simpleledger.model.CurrencyCode
import com.arthas.simpleledger.ui.ChoiceChips
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.chinese.ChineseTextRecognizerOptions
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.TranslatorOptions
import java.io.File
import java.time.LocalDate

@Composable
fun AddScreen(viewModel: AddViewModel, modifier: Modifier = Modifier) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    var pendingPhoto by remember { mutableStateOf<Uri?>(null) }

    fun recognizeReceipt(uri: Uri) {
        runCatching { InputImage.fromFilePath(context, uri) }.onSuccess { image ->
            TextRecognition.getClient(ChineseTextRecognizerOptions.Builder().build()).process(image)
                .addOnSuccessListener { result ->
                    val text = result.text
                    val amountPattern = Regex("(?<!\\d)((?:\\d{1,3}(?:,\\d{3})+|\\d{1,9})(?:\\.\\d{1,2})?)(?!\\d)")
                    val totalLine = text.lineSequence().filter { line ->
                        listOf("\u5408\u8ba1", "\u603b\u8ba1", "\u5b9e\u4ed8", "\u5e94\u4ed8", "total", "amount due")
                            .any { line.contains(it, ignoreCase = true) }
                    }.flatMap { amountPattern.findAll(it) }.lastOrNull()?.groupValues?.get(1)
                    val amount = (totalLine ?: amountPattern.findAll(text).lastOrNull()?.groupValues?.get(1))?.replace(",", "")
                    val category = inferCategory(text)
                    val title = text.lineSequence().map { it.trim() }.firstOrNull { it.length in 2..30 }.orEmpty()
                    val description = title.ifBlank { "\u5c0f\u7968\u6d88\u8d39" }
                    val latinCount = description.count { it in 'A'..'Z' || it in 'a'..'z' }
                    val hanCount = description.count { it in '\u4e00'..'\u9fff' }
                    if (latinCount > hanCount && latinCount >= 3) {
                        viewModel.setStatusMessage("\u6b63\u5728\u5c06\u82f1\u6587\u5c0f\u7968\u7ffb\u8bd1\u4e3a\u4e2d\u6587\u2026")
                        val options = TranslatorOptions.Builder()
                            .setSourceLanguage(TranslateLanguage.ENGLISH)
                            .setTargetLanguage(TranslateLanguage.CHINESE)
                            .build()
                        val translator = Translation.getClient(options)
                        translator.downloadModelIfNeeded()
                            .addOnSuccessListener {
                                translator.translate(description)
                                    .addOnSuccessListener { translated ->
                                        translator.close()
                                        viewModel.applyReceipt(amount, translated.ifBlank { description }, category)
                                    }
                                    .addOnFailureListener {
                                        translator.close()
                                        viewModel.applyReceipt(amount, description, category)
                                        viewModel.setStatusMessage("\u7ffb\u8bd1\u4e0d\u53ef\u7528\uff0c\u8bf7\u624b\u52a8\u4fee\u6539\u540d\u79f0")
                                    }
                            }
                            .addOnFailureListener {
                                translator.close()
                                viewModel.applyReceipt(amount, description, category)
                                viewModel.setStatusMessage("\u9700\u4e0b\u8f7d\u7ffb\u8bd1\u6a21\u578b\uff0c\u8bf7\u8054\u7f51\u540e\u91cd\u8bd5")
                            }
                    } else {
                        viewModel.applyReceipt(amount, description, category)
                    }
                }
                .addOnFailureListener { viewModel.applyReceipt(null, "\u5c0f\u7968\u8bc6\u522b\u5931\u8d25\uff0c\u8bf7\u624b\u52a8\u586b\u5199", null) }
        }.onFailure { viewModel.applyReceipt(null, "\u65e0\u6cd5\u8bfb\u53d6\u56fe\u7247\uff0c\u8bf7\u624b\u52a8\u586b\u5199", null) }
    }

    val galleryPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri -> uri?.let(::recognizeReceipt) }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        pendingPhoto?.takeIf { success }?.let(::recognizeReceipt)
    }

    Column(modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("\u65b0\u589e\u652f\u51fa")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = {
                val file = File(context.cacheDir, "receipt-${System.currentTimeMillis()}.jpg")
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                pendingPhoto = uri
                camera.launch(uri)
            }) { Text("\u62cd\u6444\u5c0f\u7968") }
            OutlinedButton(onClick = { galleryPicker.launch("image/*") }) { Text("\u9009\u62e9\u5c0f\u7968\u7167\u7247") }
        }
        Text("\u8bc6\u522b\u7ed3\u679c\u4f1a\u81ea\u52a8\u586b\u5165\uff0c\u4fdd\u5b58\u524d\u53ef\u4ee5\u4fee\u6539")
        OutlinedTextField(state.amount, viewModel::setAmount, Modifier.fillMaxWidth(), label = { Text("\u91d1\u989d") },
            prefix = { Text(state.currency.symbol) }, singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
        ChoiceChips(CurrencyCode.entries, state.currency, { it.name }, viewModel::setCurrency)
        Text("\u7c7b\u522b")
        ChoiceChips(Category.entries, state.category, { it.label }, viewModel::setCategory)
        OutlinedTextField(state.note, viewModel::setNote, Modifier.fillMaxWidth(),
            label = { Text("\u5546\u54c1\u540d\u79f0\u6216\u5907\u6ce8") }, singleLine = true)
        OutlinedButton(onClick = {
            val date = state.date
            DatePickerDialog(context, { _, year, month, day -> viewModel.setDate(LocalDate.of(year, month + 1, day)) },
                date.year, date.monthValue - 1, date.dayOfMonth).show()
        }) { Text("\u65e5\u671f\uff1a${state.date}") }
        Spacer(Modifier.height(2.dp))
        Button(onClick = viewModel::save, enabled = state.canSave, modifier = Modifier.fillMaxWidth()) {
            Text("\u4fdd\u5b58")
        }
        state.savedMessage?.let { Text(it) }
    }
}

private fun inferCategory(text: String): Category? {
    val value = text.lowercase()
    return when {
        listOf("\u9910", "\u996d", "coffee", "cafe", "restaurant", "\u98df\u5802", "mcdonald", "starbucks", "kfc", "foodpanda", "grabfood").any(value::contains) -> Category.FOOD
        listOf("\u8d85\u5e02", "\u4fbf\u5229\u5e97", "snack", "\u96f6\u98df", "convenience store").any(value::contains) -> Category.SNACK
        listOf("\u51fa\u79df", "\u5730\u94c1", "\u516c\u4ea4", "taxi", "uber", "\u4ea4\u901a", "metro", "bus", "train", "grabcar", "grab ride", "grabtaxi").any(value::contains) -> Category.TRANSPORT
        listOf("\u836f", "\u8bca\u6240", "\u533b\u9662", "pharmacy", "clinic", "chemist").any(value::contains) -> Category.MEDICAL
        listOf("\u6c34\u7535", "\u7535\u8d39", "electric").any(value::contains) -> Category.ELECTRICITY
        listOf("\u623f\u79df", "rent").any(value::contains) -> Category.RENT
        listOf("wifi", "\u5bbd\u5e26").any(value::contains) -> Category.WIFI
        listOf("\u6d17\u53d1", "\u7eb8\u5dfe", "\u65e5\u7528\u54c1", "\u65e5\u7528").any(value::contains) -> Category.DAILY
        else -> Category.OTHER
    }
}
