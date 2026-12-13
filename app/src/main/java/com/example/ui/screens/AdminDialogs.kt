package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.ads.RewardedAdManager
import com.example.data.model.AdvertisementItem
import com.example.data.model.RewardItem
import com.example.data.model.TaskItem

@Composable
fun TaskEditorDialog(
    initial: TaskItem?,
    onDismiss: () -> Unit,
    onSave: (
        id: String?,
        title: String,
        description: String,
        category: String,
        rewardPoints: Long,
        active: Boolean,
        repeatableDaily: Boolean,
        actionHint: String?
    ) -> Unit
) {
    var title by remember { mutableStateOf(initial?.title.orEmpty()) }
    var description by remember { mutableStateOf(initial?.description.orEmpty()) }
    var category by remember { mutableStateOf(initial?.category ?: "simple") }
    var pointsStr by remember { mutableStateOf(initial?.rewardPoints?.toString() ?: "20") }
    var actionHint by remember { mutableStateOf(initial?.actionHint.orEmpty()) }
    var active by remember { mutableStateOf(initial?.active ?: true) }
    var repeatableDaily by remember { mutableStateOf(initial?.repeatableDaily ?: false) }

    val categories = listOf("simple", "daily", "watch_ad", "referral")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "إضافة مهمة جديدة" else "تعديل المهمة") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("عنوان المهمة") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("وصف المهمة") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    categories.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat) }
                        )
                    }
                }
                OutlinedTextField(
                    value = pointsStr,
                    onValueChange = { pointsStr = it.filter(Char::isDigit) },
                    label = { Text("النقاط") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = actionHint,
                    onValueChange = { actionHint = it },
                    label = { Text("تعليمات الإثبات (اختياري)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = active, onCheckedChange = { active = it })
                    Text("مفعلة")
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = repeatableDaily, onCheckedChange = { repeatableDaily = it })
                    Text("متكررة يومياً")
                }
            }
        },
        confirmButton = {
            val pts = pointsStr.toLongOrNull() ?: 0L
            Button(
                onClick = {
                    onSave(initial?.id, title, description, category, pts, active, repeatableDaily, actionHint)
                },
                enabled = title.trim().length >= 2 && description.trim().length >= 2 && pts > 0
            ) {
                Text("حفظ")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}

@Composable
fun AdEditorDialog(
    initial: AdvertisementItem?,
    onDismiss: () -> Unit,
    onSave: (
        id: String?,
        title: String,
        description: String,
        adUnitId: String,
        rewardPoints: Long,
        active: Boolean,
        oneTimePerDay: Boolean
    ) -> Unit
) {
    var title by remember { mutableStateOf(initial?.title.orEmpty()) }
    var description by remember { mutableStateOf(initial?.description.orEmpty()) }
    var adUnitId by remember {
        mutableStateOf(initial?.adUnitId ?: RewardedAdManager.TEST_REWARDED_AD_UNIT_ID)
    }
    var pointsStr by remember { mutableStateOf(initial?.rewardPoints?.toString() ?: "25") }
    var active by remember { mutableStateOf(initial?.active ?: true) }
    var oneTimePerDay by remember { mutableStateOf(initial?.oneTimePerDay ?: true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "إضافة إعلان AdMob" else "تعديل الإعلان") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("عنوان الإعلان") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("الوصف") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = adUnitId,
                    onValueChange = { adUnitId = it },
                    label = { Text("AdMob Unit ID") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = pointsStr,
                    onValueChange = { pointsStr = it.filter(Char::isDigit) },
                    label = { Text("نقاط المكافأة") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = active, onCheckedChange = { active = it })
                    Text("مفعل")
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = oneTimePerDay, onCheckedChange = { oneTimePerDay = it })
                    Text("مرة واحدة يومياً")
                }
            }
        },
        confirmButton = {
            val pts = pointsStr.toLongOrNull() ?: 0L
            Button(
                onClick = { onSave(initial?.id, title, description, adUnitId, pts, active, oneTimePerDay) },
                enabled = title.trim().length >= 2 && adUnitId.trim().length >= 10 && pts > 0
            ) {
                Text("حفظ")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}

@Composable
fun RewardEditorDialog(
    initial: RewardItem?,
    onDismiss: () -> Unit,
    onSave: (
        id: String?,
        title: String,
        description: String,
        requiredPoints: Long,
        madValueLabel: String,
        paymentMethod: String,
        active: Boolean
    ) -> Unit
) {
    var title by remember { mutableStateOf(initial?.title.orEmpty()) }
    var description by remember { mutableStateOf(initial?.description.orEmpty()) }
    var pointsStr by remember { mutableStateOf(initial?.requiredPoints?.toString() ?: "1000") }
    var madLabel by remember { mutableStateOf(initial?.madValueLabel ?: "20 MAD") }
    var paymentMethod by remember { mutableStateOf(initial?.paymentMethod ?: "تعبئة هاتف / قسيمة") }
    var active by remember { mutableStateOf(initial?.active ?: true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "إضافة مكافأة" else "تعديل المكافأة") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("اسم المكافأة") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("الوصف") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = pointsStr,
                    onValueChange = { pointsStr = it.filter(Char::isDigit) },
                    label = { Text("النقاط المطلوبة") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = madLabel,
                    onValueChange = { madLabel = it },
                    label = { Text("القيمة بالدرهم (مثال: 50 MAD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = paymentMethod,
                    onValueChange = { paymentMethod = it },
                    label = { Text("طريقة التسليم") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = active, onCheckedChange = { active = it })
                    Text("مفعلة")
                }
            }
        },
        confirmButton = {
            val pts = pointsStr.toLongOrNull() ?: 0L
            Button(
                onClick = { onSave(initial?.id, title, description, pts, madLabel, paymentMethod, active) },
                enabled = title.trim().length >= 2 && madLabel.isNotBlank() && paymentMethod.trim().length >= 2 && pts > 0
            ) {
                Text("حفظ")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}
