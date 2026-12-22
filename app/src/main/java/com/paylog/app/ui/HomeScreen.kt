package com.paylog.app.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.paylog.app.data.Payment
import com.paylog.app.model.PayApp

@Composable
fun HomeScreen(
    payments: List<Payment>,
    reading: Boolean,
    onPhonePe: () -> Unit,
    onGpay: () -> Unit,
    onPickImage: (Uri) -> Unit,
    onOpen: (Long) -> Unit,
    onEdit: (Payment) -> Unit,
    onDelete: (Long) -> Unit,
) {
    StatusBarIcons(darkIcons = true)

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onPickImage(uri)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(Pal.Bg).statusBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    "UPI NOTES",
                    color = Pal.Muted,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.6.sp,
                )
                Text(
                    "Which app did you pay with?",
                    color = Pal.Ink,
                    fontSize = 28.sp,
                    lineHeight = 34.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
        item {
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                AppCard("PhonePe", Modifier.weight(1f), onPhonePe) { PhonePeLogo(72.dp) }
                AppCard("Google Pay", Modifier.weight(1f), onGpay) { GpayLogo(72.dp) }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    enabled = !reading,
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = RoundedCornerShape(26.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Pal.Ink, contentColor = Pal.White),
                ) {
                    if (reading) {
                        CircularProgressIndicator(Modifier.size(18.dp), color = Pal.White, strokeWidth = 2.dp)
                        Text("  Reading screenshot…", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    } else {
                        SvgIcon(Ic.Image, Pal.White, iconSize = 20.dp)
                        Text("  Upload screenshot", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                MutedText("Pick a PhonePe or Google Pay receipt. It is read on this phone and not kept.")
            }
        }
        item {
            Text(
                "Saved payments",
                modifier = Modifier.padding(top = 12.dp),
                color = Pal.Ink,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
        if (payments.isEmpty()) {
            item {
                Box(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Pal.White).padding(20.dp),
                ) {
                    MutedText("Nothing saved yet. Tap PhonePe or Google Pay above, or upload a screenshot.", size = 14)
                }
            }
        } else {
            items(payments, key = { it.id }) { p -> PaymentRow(p, { onOpen(p.id) }, { onEdit(p) }, { onDelete(p.id) }) }
        }
        item { Spacer(Modifier.navigationBarsPadding()) }
    }
}

@Composable
private fun AppCard(label: String, modifier: Modifier, onClick: () -> Unit, logo: @Composable () -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier
            .clip(shape)
            .background(Pal.White)
            .border(1.dp, Pal.Line, shape)
            .clickable(onClick = onClick)
            .padding(vertical = 22.dp, horizontal = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        logo()
        Text(label, color = Pal.Ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun PaymentRow(p: Payment, onClick: () -> Unit, onEdit: () -> Unit, onDelete: () -> Unit) {
    var menu by remember { mutableStateOf(false) }
    val t = themeOf(p.payApp)
    val shape = RoundedCornerShape(14.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Pal.White)
            .border(1.dp, Pal.Line, shape)
            .combinedClickable(onClick = onClick, onLongClick = { menu = true })
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(t.tint),
            contentAlignment = Alignment.Center,
        ) {
            SvgIcon(Ic.Person, t.accent, iconSize = 20.dp)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                p.name,
                color = Pal.Ink,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            MutedText(Fmt.dateShort(p.whenMillis), size = 12)
        }
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(Fmt.amount(p.amount), color = Pal.Ink, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Tag(p.payApp.label, t.tint, t.tintText)
        }
        // A visible delete button; the app still asks before anything is removed.
        ActionIcon(Ic.Trash, "Delete payment", Pal.Muted, onDelete)
        androidx.compose.material3.DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
            androidx.compose.material3.DropdownMenuItem(text = { Text("Edit") }, onClick = { menu = false; onEdit() })
            androidx.compose.material3.DropdownMenuItem(text = { Text("Delete", color = Pal.Error) }, onClick = { menu = false; onDelete() })
        }
    }
}
