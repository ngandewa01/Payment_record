package com.paylog.app.ui

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.paylog.app.data.Payment

private fun masked(last4: String) = "XXXXXX$last4"

// ------------------------------------------------------------------ PhonePe

@Composable
fun PhonePeDetail(p: Payment, onBack: () -> Unit, onEdit: () -> Unit, onDelete: () -> Unit) {
    val t = themeOf(p.payApp)
    StatusBarIcons(darkIcons = false)

    Column(Modifier.fillMaxSize().background(t.page)) {
        Column(Modifier.fillMaxWidth().background(t.header).statusBarsPadding().padding(bottom = 22.dp)) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                BackButton(t.onHeader, onBack)
                Spacer(Modifier.weight(1f))
                ActionIcon(Ic.Edit, "Edit payment", t.onHeader, onEdit)
                ActionIcon(Ic.Trash, "Delete payment", t.onHeader, onDelete)
            }
            Row(
                Modifier.padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                OkBadge(40.dp)
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Transaction Successful", color = t.onHeader, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                    Text(Fmt.phonePeHeader(p.whenMillis), color = t.onHeaderSoft, fontSize = 13.sp)
                }
            }
        }

        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            PpCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("Paid to", color = Pal.Muted, fontSize = 12.sp)
                        Text(p.name, color = Pal.Ink, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    }
                    Text(Fmt.amount(p.amount), color = Pal.Ink, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                }
                if (p.bankName.isNotBlank()) {
                    PpDivider()
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("Banking name", color = Pal.Muted, fontSize = 12.sp)
                            Text(p.bankName, color = Pal.Ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        }
                        VerifiedShield(22.dp)
                    }
                }
                PpDivider()
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("Sent to", color = Pal.Muted, fontSize = 12.sp)
                    Text(p.upi, color = Pal.Ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            PpCard {
                Text("Transfer details", color = t.label, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                if (p.txnId.isNotBlank()) PpRow(t.txnLabel, p.txnId)
                if (p.account.isNotBlank()) PpRow("Debited from", "${masked(p.account)}  ${Fmt.amount(p.amount)}")
                if (p.utr.isNotBlank()) PpRow("UTR", p.utr)
                if (p.txnId.isBlank() && p.account.isBlank() && p.utr.isBlank()) {
                    MutedText("No transfer details saved. Tap the pencil to add them.")
                }
            }
            Spacer(Modifier.navigationBarsPadding())
        }
    }
}

@Composable
private fun PpCard(content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Pal.White).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        content = content,
    )
}

@Composable
private fun PpDivider() {
    Box(Modifier.fillMaxWidth().height(1.dp).background(Pal.PhonePeTint))
}

@Composable
private fun PpRow(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(label, color = Pal.Muted, fontSize = 12.sp)
        Text(value, color = Pal.Ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    }
}

// --------------------------------------------------------------- Google Pay

@Composable
fun GpayDetail(p: Payment, onBack: () -> Unit, onEdit: () -> Unit, onDelete: () -> Unit) {
    val t = themeOf(p.payApp)
    StatusBarIcons(darkIcons = true)
    var expanded by rememberSaveable { mutableStateOf(true) }

    Column(Modifier.fillMaxSize().background(t.page)) {
        Row(
            Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BackButton(t.onHeader, onBack)
            Spacer(Modifier.weight(1f))
            ActionIcon(Ic.Edit, "Edit payment", t.onHeader, onEdit)
            ActionIcon(Ic.Trash, "Delete payment", t.onHeader, onDelete)
        }
        GoogleStrip()

        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                Modifier.size(64.dp).clip(CircleShape).background(t.tint),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    p.name.trim().firstOrNull()?.uppercase() ?: "?",
                    color = t.tintText,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
            Text("To ${p.name}", color = Pal.GText, fontSize = 20.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center)
            Text(p.upi, color = Pal.GMuted, fontSize = 14.sp)
            Text(
                Fmt.amount(p.amount),
                modifier = Modifier.padding(top = 8.dp),
                color = Pal.GText,
                fontSize = 44.sp,
                fontWeight = FontWeight.Normal,
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                SvgIcon(Ic.Tick, Pal.Ok, iconSize = 18.dp, stroke = 3f)
                Text("Completed", color = Pal.Ok, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            }
            Text(Fmt.dateShort(p.whenMillis), color = Pal.GMuted, fontSize = 13.sp)

            Spacer(Modifier.height(12.dp))
            GpayBankCard(p, expanded) { expanded = !expanded }

            Text(
                "POWERED BY UPI",
                modifier = Modifier.padding(top = 20.dp),
                color = Pal.GMuted,
                fontSize = 11.sp,
                letterSpacing = 1.4.sp,
                fontWeight = FontWeight.Medium,
            )
            Spacer(Modifier.navigationBarsPadding())
        }
    }
}

@Composable
private fun GpayBankCard(p: Payment, expanded: Boolean, onToggle: () -> Unit) {
    val t = themeOf(p.payApp)
    val shape = RoundedCornerShape(16.dp)
    val bankLine = listOf(p.fromBank, p.account).filter { it.isNotBlank() }.joinToString(" ")
    Column(
        Modifier.fillMaxWidth().clip(shape).background(t.card).border(1.dp, Pal.GLine, shape),
    ) {
        Row(
            Modifier.fillMaxWidth().clickable(onClick = onToggle).padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                Modifier.size(36.dp).clip(CircleShape).background(Pal.White),
                contentAlignment = Alignment.Center,
            ) { SvgIcon(Ic.Bank, t.accent, iconSize = 20.dp) }
            Text(
                bankLine.ifBlank { "Payment details" },
                modifier = Modifier.weight(1f),
                color = Pal.GText,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
            )
            SvgIcon(Ic.Chevron, Pal.GMuted, iconSize = 20.dp)
        }
        AnimatedVisibility(expanded) {
            Column(
                Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (p.txnId.isNotBlank()) GpRow("UPI transaction ID", p.txnId)
                val to = listOf(p.bankName, p.toUpi).filter { it.isNotBlank() }.joinToString("\n")
                if (to.isNotBlank()) GpRow("To:", to)
                val from = listOf(p.fromName, p.fromUpi).filter { it.isNotBlank() }.joinToString("\n")
                if (from.isNotBlank()) GpRow("From:", from)
                if (p.googleTxnId.isNotBlank()) GpRow("Google transaction ID", p.googleTxnId)
                if (p.txnId.isBlank() && to.isBlank() && from.isBlank() && p.googleTxnId.isBlank()) {
                    MutedText("No more details saved. Tap the pencil to add them.")
                }
            }
        }
    }
}

@Composable
private fun GpRow(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(label, color = Pal.GMuted, fontSize = 12.sp)
        Text(value, color = Pal.GText, fontSize = 15.sp)
    }
}

// --------------------------------------------- PhonePe bank-transfer receipt

/** True for receipts whose receiver is a masked bank account instead of a UPI ID or phone. */
fun isBankTransfer(p: Payment): Boolean =
    p.toBank.isNotBlank() || ('@' !in p.upi && Regex("""[Xx*•·]{2,}""").containsMatchIn(p.upi))

@Composable
fun PhonePeBankDetail(p: Payment, onBack: () -> Unit, onEdit: () -> Unit, onDelete: () -> Unit) {
    StatusBarIcons(darkIcons = false)
    val context = androidx.compose.ui.platform.LocalContext.current
    val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
    var open by rememberSaveable { mutableStateOf(true) }
    val copy: (String) -> Unit = { clipboard.setText(androidx.compose.ui.text.AnnotatedString(it)) }
    val share = {
        val text = buildString {
            append("PhonePe payment of ${Fmt.amount(p.amount)} to ${p.name}")
            append("\n${Fmt.phonePeHeader(p.whenMillis)}")
            if (p.txnId.isNotBlank()) append("\nTransaction ID: ${p.txnId}")
            if (p.utr.isNotBlank()) append("\nUTR: ${p.utr}")
        }
        val send = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(android.content.Intent.EXTRA_TEXT, text)
        }
        context.startActivity(android.content.Intent.createChooser(send, "Share receipt"))
    }

    Column(Modifier.fillMaxSize().background(Pal.DarkBg)) {
        Row(
            Modifier.fillMaxWidth().background(Pal.SuccessGreen).statusBarsPadding().padding(start = 4.dp, end = 20.dp, top = 8.dp, bottom = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BackButton(Pal.White, onBack)
            Column(Modifier.padding(start = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Transaction Successful", color = Pal.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text(Fmt.phonePeHeader(p.whenMillis), color = Pal.White, fontSize = 14.sp)
            }
        }

        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Pal.DarkCard).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text("Transfer to", color = Pal.DarkText, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                BankLine(
                    tint = Pal.BankBlue,
                    title = p.upi,
                    subtitle = p.toBank,
                    amount = Fmt.amount(p.amount),
                    boldAmount = true,
                )
                DarkDivider()
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Banking Name", color = Pal.DarkMuted, fontSize = 15.sp, modifier = Modifier.width(120.dp))
                    Text(":  ${p.bankName.ifBlank { p.name }}", color = Pal.DarkText, fontSize = 15.sp, modifier = Modifier.weight(1f, fill = false))
                    Spacer(Modifier.width(8.dp))
                    VerifiedShield(18.dp)
                }
                DarkDivider()

                Row(
                    Modifier.fillMaxWidth().clickable { open = !open },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    SvgIcon(Ic.Doc, Pal.DarkText, iconSize = 24.dp)
                    Text("Transfer Details", color = Pal.DarkText, fontSize = 17.sp, modifier = Modifier.weight(1f))
                    SvgIcon(if (open) listOf("M6 15l6-6 6 6") else Ic.Chevron, Pal.DarkText, iconSize = 22.dp)
                }
                AnimatedVisibility(open) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        if (p.txnId.isNotBlank()) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("PhonePe Transaction ID", color = Pal.DarkMuted, fontSize = 14.sp)
                                CopyRow(p.txnId, 16.sp, Pal.DarkText) { copy(p.txnId) }
                            }
                        }
                        if (p.account.isNotBlank() || p.utr.isNotBlank()) {
                            Text("Debited from", color = Pal.DarkMuted, fontSize = 14.sp)
                            BankLine(
                                tint = Pal.BankRed,
                                title = if (p.account.isNotBlank()) masked(p.account) else "",
                                subtitle = p.fromBank,
                                amount = Fmt.amount(p.amount),
                                boldAmount = false,
                            )
                            if (p.utr.isNotBlank()) {
                                Box(Modifier.padding(start = 66.dp)) {
                                    CopyRow("UTR: ${p.utr}", 16.sp, Pal.DarkMuted) { copy(p.utr) }
                                }
                            }
                        }
                    }
                }
                DarkDivider()
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    RoundAction(Ic.Edit, "Edit", onEdit)
                    RoundAction(Ic.Trash, "Delete", onDelete)
                    RoundAction(listOf("M12 3v12", "M7 8l5-5 5 5", "M5 14v5h14v-5"), "Share", share)
                }
            }
            Text(
                "Powered by UPI",
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                color = Pal.DarkMuted,
                fontSize = 14.sp,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.navigationBarsPadding())
        }
    }
}

@Composable
private fun DarkDivider() {
    Box(Modifier.fillMaxWidth().height(1.dp).background(Pal.DarkLine))
}

@Composable
private fun BankLine(tint: Color, title: String, subtitle: String, amount: String, boldAmount: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Box(Modifier.size(52.dp).clip(CircleShape).background(Pal.White), contentAlignment = Alignment.Center) {
            SvgIcon(Ic.Bank, tint, iconSize = 28.dp)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, color = Pal.DarkText, fontSize = 20.sp)
            if (subtitle.isNotBlank()) Text(subtitle, color = Pal.DarkMuted, fontSize = 16.sp)
        }
        Text(
            amount,
            color = Pal.DarkText,
            fontSize = 20.sp,
            fontWeight = if (boldAmount) FontWeight.Bold else FontWeight.Normal,
        )
    }
}

@Composable
private fun CopyRow(text: String, size: androidx.compose.ui.unit.TextUnit, color: Color, onCopy: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(text, color = color, fontSize = size, modifier = Modifier.weight(1f))
        ActionIcon(
            listOf(
                "M9 9h10a1 1 0 0 1 1 1v10a1 1 0 0 1-1 1H9a1 1 0 0 1-1-1V10a1 1 0 0 1 1-1z",
                "M16 6V4a1 1 0 0 0-1-1H5a1 1 0 0 0-1 1v10a1 1 0 0 0 1 1h2",
            ),
            "Copy",
            Pal.PurpleIcon,
            onCopy,
        )
    }
}

@Composable
private fun RoundAction(paths: List<String>, label: String, onClick: () -> Unit) {
    Column(
        Modifier.clickable(onClick = onClick).padding(horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(Modifier.size(64.dp).clip(CircleShape).background(Pal.PurpleDot), contentAlignment = Alignment.Center) {
            SvgIcon(paths, Pal.PurpleIcon, iconSize = 26.dp)
        }
        Text(label, color = Pal.DarkText, fontSize = 15.sp)
    }
}
