@file:OptIn(ExperimentalMaterial3Api::class)

package com.paylog.app.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.paylog.app.model.PayApp
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

private data class FieldSpec(
    val key: FieldKey,
    val label: String,
    val placeholder: String,
    val keyboard: KeyboardType = KeyboardType.Text,
    val caps: KeyboardCapitalization = KeyboardCapitalization.None,
    val required: Boolean = false,
)

private fun specsFor(app: PayApp): List<FieldSpec> = when (app) {
    PayApp.PHONEPE -> listOf(
        FieldSpec(FieldKey.NAME, "Paid to (name) *", "Who did you pay?", caps = KeyboardCapitalization.Words, required = true),
        FieldSpec(FieldKey.UPI, "Mobile, UPI ID or account *", "Mobile, name@bank or XXXXXX1234", KeyboardType.Email, required = true),
        FieldSpec(FieldKey.AMOUNT, "Amount (₹) *", "0", KeyboardType.Decimal, required = true),
        FieldSpec(FieldKey.BANK_NAME, "Banking name", "Name shown by the bank", caps = KeyboardCapitalization.Words),
        FieldSpec(FieldKey.TO_BANK, "Receiver's bank", "Only for bank transfers", caps = KeyboardCapitalization.Words),
        FieldSpec(FieldKey.TXN_ID, "Transaction ID", "Starts with T"),
        FieldSpec(FieldKey.ACCOUNT, "Debited from (last 4 digits)", "XXXX", KeyboardType.Number),
        FieldSpec(FieldKey.FROM_BANK, "Your bank (for its logo)", "For example HDFC Bank", caps = KeyboardCapitalization.Words),
        FieldSpec(FieldKey.UTR, "UTR number", "12-digit UTR", KeyboardType.Number),
    )
    PayApp.GPAY -> listOf(
        FieldSpec(FieldKey.NAME, "To (name) *", "Who did you pay?", caps = KeyboardCapitalization.Words, required = true),
        FieldSpec(FieldKey.UPI, "Mobile number or UPI ID *", "Mobile number or name@bank", KeyboardType.Email, required = true),
        FieldSpec(FieldKey.AMOUNT, "Amount (₹) *", "0", KeyboardType.Decimal, required = true),
        FieldSpec(FieldKey.BANK_NAME, "Receiver banking name", "Name shown under To:", caps = KeyboardCapitalization.Characters),
        FieldSpec(FieldKey.TO_UPI, "Receiver UPI ID", "Shown under To:", KeyboardType.Email),
        FieldSpec(FieldKey.FROM_BANK, "Paid from bank", "Bank name", caps = KeyboardCapitalization.Words),
        FieldSpec(FieldKey.ACCOUNT, "Account last 4 digits", "XXXX", KeyboardType.Number),
        FieldSpec(FieldKey.FROM_NAME, "From (your banking name)", "Name shown under From:", caps = KeyboardCapitalization.Characters),
        FieldSpec(FieldKey.FROM_UPI, "Your UPI ID", "name@bank", KeyboardType.Email),
        FieldSpec(FieldKey.TXN_ID, "UPI transaction ID", "12-digit number", KeyboardType.Number),
        FieldSpec(FieldKey.GOOGLE_TXN, "Google transaction ID", "Starts with CICAg"),
    )
}

@Composable
fun FormScreen(
    app: PayApp,
    editing: Boolean,
    form: FormData,
    autoFilled: Set<FieldKey>,
    scan: ScanState,
    showErrors: Boolean,
    onBack: () -> Unit,
    onChange: (FieldKey, String) -> Unit,
    onWhen: (Long) -> Unit,
    onPickImage: (Uri) -> Unit,
    onSave: () -> Unit,
) {
    val t = themeOf(app)
    StatusBarIcons(darkIcons = t.darkHeaderIcons)

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onPickImage(uri)
    }
    val pickImage = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }

    Column(Modifier.fillMaxSize().background(t.page).imePadding()) {
        Row(
            Modifier.fillMaxWidth().background(t.header).statusBarsPadding().padding(horizontal = 4.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BackButton(t.onHeader, onBack)
            Text(
                if (editing) "Edit ${app.label} payment" else t.formTitle,
                color = t.onHeader,
                fontSize = 19.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
        if (app == PayApp.GPAY) GoogleStrip()

        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (!editing) UploadBox(t, scan, pickImage)

            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(t.card).padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // The receiver's bank only exists on bank-transfer receipts, so show it only when filled.
                specsFor(app).filter { it.key != FieldKey.TO_BANK || form.toBank.isNotBlank() }.forEach { spec ->
                    val value = form.get(spec.key)
                    val invalid = showErrors && spec.required &&
                        (value.isBlank() || (spec.key == FieldKey.AMOUNT && normalizeAmount(value) == null))
                    if (spec.key == FieldKey.FROM_BANK) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            FormField(
                                t = t, spec = spec, value = value, auto = spec.key in autoFilled, invalid = false,
                                onChange = { onChange(spec.key, it) },
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("HDFC Bank", "State Bank of India").forEach { bank ->
                                    Text(
                                        bank,
                                        modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(t.tint)
                                            .clickable { onChange(spec.key, bank) }
                                            .padding(horizontal = 12.dp, vertical = 6.dp),
                                        color = t.tintText,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                            }
                        }
                        return@forEach
                    }
                    FormField(
                        t = t,
                        spec = spec,
                        value = value,
                        auto = spec.key in autoFilled,
                        invalid = invalid,
                        onChange = { raw ->
                            val cleaned = when (spec.keyboard) {
                                KeyboardType.Number -> raw.filter { it.isDigit() }
                                KeyboardType.Decimal -> raw.filter { it.isDigit() || it == '.' || it == ',' }
                                else -> raw
                            }
                            onChange(spec.key, cleaned)
                        },
                    )
                }
                DateTimeField(t, form.whenMillis, FieldKey.WHEN in autoFilled, onWhen)
            }

            MutedText("Fields marked * are needed. Copy the rest from the receipt if you have it.", size = 12)

            Button(
                onClick = onSave,
                modifier = Modifier.fillMaxWidth().height(54.dp),
                shape = RoundedCornerShape(27.dp),
                colors = ButtonDefaults.buttonColors(containerColor = t.accent, contentColor = Pal.White),
            ) {
                Text(if (editing) "Save changes" else "Save payment", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.navigationBarsPadding())
        }
    }
}

@Composable
private fun UploadBox(t: AppTheme, scan: ScanState, onPick: () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    when (scan) {
        ScanState.None -> Row(
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(t.card)
                .drawBehind {
                    drawRoundRect(
                        color = t.accent,
                        cornerRadius = CornerRadius(18.dp.toPx()),
                        style = Stroke(
                            width = 2.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f, 10f)),
                        ),
                    )
                }
                .clickable(onClick = onPick)
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                Modifier.size(46.dp).clip(RoundedCornerShape(14.dp)).background(t.tint),
                contentAlignment = Alignment.Center,
            ) { SvgIcon(Ic.Image, t.accent) }
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("Upload payment screenshot", color = Pal.Ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                MutedText("Details are read and filled in for you")
            }
        }
        else -> Row(
            Modifier.fillMaxWidth().clip(shape).background(t.tint).padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            when (scan) {
                ScanState.Reading -> {
                    CircularProgressIndicator(Modifier.size(24.dp), color = t.accent, strokeWidth = 3.dp)
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("Reading details…", color = Pal.Ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        MutedText("Looking for amount, name, IDs and date")
                    }
                }
                is ScanState.Done -> Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OkBadge(20.dp)
                        Text("Details filled in", color = Pal.Ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    }
                    MutedText("${scan.count} fields read. Check them below and edit anything that's wrong.")
                    TextButton(onClick = onPick) { Text("Use a different screenshot", color = t.tintText) }
                }
                is ScanState.Failed -> Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("Couldn't fill the form", color = Pal.Ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    MutedText(scan.message)
                    TextButton(onClick = onPick) { Text("Try another screenshot", color = t.tintText) }
                }
                ScanState.None -> Unit
            }
        }
    }
}

@Composable
private fun FieldLabel(t: AppTheme, text: String, auto: Boolean) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(text, color = t.label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        if (auto) Tag("Auto-filled", t.tint, t.tintText)
    }
}

@Composable
private fun FormField(
    t: AppTheme,
    spec: FieldSpec,
    value: String,
    auto: Boolean,
    invalid: Boolean,
    onChange: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        FieldLabel(t, spec.label, auto)
        OutlinedTextField(
            value = value,
            onValueChange = onChange,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            isError = invalid,
            placeholder = { Text(spec.placeholder, color = Pal.Muted) },
            supportingText = if (invalid) ({ Text("Required") }) else null,
            shape = RoundedCornerShape(12.dp),
            keyboardOptions = KeyboardOptions(keyboardType = spec.keyboard, capitalization = spec.caps),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = t.accent,
                unfocusedBorderColor = t.fieldBorder,
                errorBorderColor = Pal.Error,
                focusedContainerColor = t.field,
                unfocusedContainerColor = t.field,
                errorContainerColor = t.field,
                focusedTextColor = Pal.Ink,
                unfocusedTextColor = Pal.Ink,
                cursorColor = t.accent,
            ),
        )
    }
}

@Composable
private fun DateTimeField(t: AppTheme, millis: Long, auto: Boolean, onChange: (Long) -> Unit) {
    val zone = ZoneId.systemDefault()
    val current = Instant.ofEpochMilli(millis).atZone(zone)
    var showDate by remember { mutableStateOf(false) }
    var showTime by remember { mutableStateOf(false) }
    var pickedDate by remember { mutableStateOf<LocalDate?>(null) }
    val shape = RoundedCornerShape(12.dp)

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        FieldLabel(t, "Date and time", auto)
        Box(
            Modifier
                .fillMaxWidth()
                .height(56.dp)
                .clip(shape)
                .background(t.field)
                .border(1.dp, t.fieldBorder, shape)
                .clickable { showDate = true }
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            Text(Fmt.dateShort(millis), color = Pal.Ink, fontSize = 16.sp)
        }
    }

    if (showDate) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = current.toLocalDate().atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        )
        DatePickerDialog(
            onDismissRequest = { showDate = false },
            confirmButton = {
                TextButton(onClick = {
                    val selected = state.selectedDateMillis
                    showDate = false
                    if (selected != null) {
                        pickedDate = Instant.ofEpochMilli(selected).atZone(ZoneOffset.UTC).toLocalDate()
                        showTime = true
                    }
                }) { Text("Next") }
            },
            dismissButton = { TextButton(onClick = { showDate = false }) { Text("Cancel") } },
        ) { DatePicker(state = state) }
    }

    if (showTime) {
        val time = rememberTimePickerState(initialHour = current.hour, initialMinute = current.minute, is24Hour = false)
        AlertDialog(
            onDismissRequest = { showTime = false },
            confirmButton = {
                TextButton(onClick = {
                    val day = pickedDate ?: current.toLocalDate()
                    onChange(day.atTime(time.hour, time.minute).atZone(zone).toInstant().toEpochMilli())
                    showTime = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { showTime = false }) { Text("Cancel") } },
            text = { TimePicker(state = time) },
        )
    }
}
