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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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

// Sizes below were measured against a real PhonePe bank-transfer receipt, element by element.
private val BankTextStart = 56.dp

@Composable
fun PhonePeDarkDetail(
    p: Payment,
    bankTransfer: Boolean,
    history: List<Payment>,
    onBack: () -> Unit,
    onSendAgain: () -> Unit,
    onOpen: (Long) -> Unit,
) {
    StatusBarIcons(darkIcons = false)
    val context = androidx.compose.ui.platform.LocalContext.current
    val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
    var open by rememberSaveable { mutableStateOf(true) }
    var showHistory by rememberSaveable { mutableStateOf(false) }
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
    val split = {
        val text = "Please pay your share of ${Fmt.amount(p.amount)} for ${p.name} (${Fmt.phonePeHeader(p.whenMillis)})."
        val send = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(android.content.Intent.EXTRA_TEXT, text)
        }
        context.startActivity(android.content.Intent.createChooser(send, "Split expense"))
    }
    val support = {
        try {
            context.startActivity(
                android.content.Intent(
                    android.content.Intent.ACTION_VIEW,
                    android.net.Uri.parse("https://support.phonepe.com"),
                ),
            )
        } catch (e: Exception) {
            // No browser to open the page; nothing else to do.
        }
    }

    Column(Modifier.fillMaxSize().background(Pal.DarkBg)) {
        // Header
        Row(
            Modifier.fillMaxWidth().background(Pal.SuccessGreen).statusBarsPadding()
                .padding(start = 4.dp, end = 16.dp, top = 5.dp, bottom = 4.5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            androidx.compose.material3.IconButton(
                onClick = onBack,
                modifier = Modifier.semantics { contentDescription = "Back" },
            ) { SvgIcon(Ic.ArrowBack, Pal.White, iconSize = 25.dp, stroke = 1.7f) }
            Column(Modifier.padding(start = 20.dp)) {
                Text("Transaction Successful", color = Pal.White, fontSize = 16.5.sp, lineHeight = 19.sp, fontWeight = FontWeight.Bold)
                Text(Fmt.phonePeHeader(p.whenMillis), color = Pal.White, fontSize = 12.sp, lineHeight = 15.sp)
            }
        }

        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(start = 8.dp, end = 8.dp, top = 10.dp, bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Pal.DarkCard)
                    .padding(start = 17.dp, end = 17.dp, top = 8.dp, bottom = 15.dp),
            ) {
                Text(if (bankTransfer) "Transfer to" else "Paid to", color = Pal.DarkText, fontSize = 15.5.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(12.6.dp))
                BankLine(
                    circle = 40.dp,
                    tint = Pal.BankBlue,
                    bankName = p.toBank,
                    tile = !bankTransfer,
                    title = if (bankTransfer) p.upi else p.name,
                    titleSize = 16.8.sp,
                    subtitle = if (bankTransfer) p.toBank else p.upi,
                    amount = Fmt.amount(p.amount),
                    amountSize = 16.5.sp,
                    boldAmount = true,
                    textTop = 2.dp,
                )
                Spacer(Modifier.height(10.dp))
                DarkDivider()
                if (bankTransfer) {
                Spacer(Modifier.height(10.5.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Banking Name", color = Pal.DarkMuted, fontSize = 11.7.sp, modifier = Modifier.width(108.dp))
                    Text(":", color = Pal.DarkMuted, fontSize = 12.sp, modifier = Modifier.width(12.dp))
                    Text(
                        p.bankName.ifBlank { p.name },
                        color = Pal.DarkText,
                        fontSize = 11.8.sp,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Spacer(Modifier.width(1.7.dp))
                    VerifiedShield(13.3.dp, tick = Pal.DarkBg)
                }
                Spacer(Modifier.height(11.dp))
                DarkDivider()
                }
                Spacer(Modifier.height(17.1.dp))

                Row(
                    Modifier.fillMaxWidth().clickable { open = !open },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(17.dp),
                ) {
                    SvgIcon(Ic.Doc, Pal.DarkText, iconSize = 21.5.dp)
                    Text(if (bankTransfer) "Transfer Details" else "Payment Details", color = Pal.DarkText, fontSize = 13.8.sp, modifier = Modifier.weight(1f))
                    SvgIcon(if (open) listOf("M6 15l6-6 6 6") else Ic.Chevron, Pal.DarkText, iconSize = 20.dp)
                }
                Spacer(Modifier.height(10.9.dp))
                AnimatedVisibility(open) {
                    Column {
                        if (p.txnId.isNotBlank()) {
                            Text("PhonePe Transaction ID", color = Pal.DarkMuted, fontSize = 11.7.sp)
                            CopyRow(p.txnId, 14.4.sp, Pal.DarkText) { copy(p.txnId) }
                        }
                        if (p.account.isNotBlank() || p.utr.isNotBlank()) {
                            Spacer(Modifier.height(8.5.dp))
                            Text("Debited from", color = Pal.DarkMuted, fontSize = 11.7.sp)
                            Spacer(Modifier.height(0.5.dp))
                            BankLine(
                                circle = 32.dp,
                                tint = Pal.BankRed,
                                bankName = p.fromBank.ifBlank { "HDFC Bank" },
                                title = if (p.account.isNotBlank()) masked(p.account) else "",
                                titleSize = 16.5.sp,
                                subtitle = "",
                                amount = Fmt.amount(p.amount),
                                amountSize = 15.8.sp,
                                boldAmount = false,
                                textTop = 4.3.dp,
                                extraGap = 10.2.dp,
                                extra = if (p.utr.isNotBlank()) {
                                    { CopyRow("UTR: ${p.utr}", 15.2.sp, Pal.DarkMuted) { copy(p.utr) } }
                                } else null,
                            )
                            Spacer(Modifier.height(1.7.dp))
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                DarkDivider()
                Spacer(Modifier.height(16.dp))
                Row(Modifier.fillMaxWidth()) {
                    RoundAction(Modifier.weight(1f), listOf("M7 17L17 7", "M8 7h9v9"), if (bankTransfer) "Send Again" else "Pay Again", onSendAgain)
                    RoundAction(Modifier.weight(1f), listOf("M12 21a9 9 0 1 0 0-18 9 9 0 0 0 0 18z", "M12 7v5l3 2"), "View History") { showHistory = true }
                    if (!bankTransfer) {
                        RoundAction(
                            Modifier.weight(1f),
                            listOf("M12 20v-7", "M12 13L6 6", "M12 13l6-7", "M4 8l2-3 3 1.5", "M20 8l-2-3-3 1.5"),
                            "Split Expense",
                            split,
                        )
                    }
                    RoundAction(
                        Modifier.weight(1f),
                        listOf(
                            "M18 8a3 3 0 1 0 0-6 3 3 0 0 0 0 6z", "M6 15a3 3 0 1 0 0-6 3 3 0 0 0 0 6z",
                            "M18 22a3 3 0 1 0 0-6 3 3 0 0 0 0 6z", "M8.6 13.5l6.8 4M15.4 6.5l-6.8 4",
                        ),
                        "Share Receipt",
                        share,
                    )
                }
            }

            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Pal.DarkCard)
                    .clickable(onClick = support).padding(start = 21.dp, end = 17.dp, top = 16.dp, bottom = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(30.dp),
            ) {
                SvgIcon(
                    listOf("M4.2 20.5l1.4-3.9A8.6 8.6 0 1 1 8.4 19.2z", "M9.7 9.4a2.4 2.4 0 1 1 3.4 2.2c-.8.4-1.1.9-1.1 1.7", "M12 16.4h.01"),
                    Pal.DarkText,
                    iconSize = 22.dp,
                )
                Text("Contact PhonePe Support", color = Pal.DarkText, fontSize = 14.sp, modifier = Modifier.weight(1f))
                SvgIcon(listOf("M9 6l6 6-6 6"), Pal.DarkText, iconSize = 20.dp)
            }

            Column(
                Modifier.fillMaxWidth().padding(top = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text("Powered by", color = Pal.DarkText, fontSize = 12.sp)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    androidx.compose.foundation.Image(
                        painter = androidx.compose.ui.res.painterResource(com.paylog.app.R.drawable.upi_logo),
                        contentDescription = "UPI",
                        modifier = Modifier.height(13.dp),
                        contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                    )
                    androidx.compose.foundation.Image(
                        painter = androidx.compose.ui.res.painterResource(com.paylog.app.R.drawable.yes_bank_logo),
                        contentDescription = "YES BANK",
                        modifier = Modifier.height(14.dp),
                        contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                    )
                }
            }
            Spacer(Modifier.navigationBarsPadding())
        }
    }

    if (showHistory) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showHistory = false },
            title = { Text("Payments to ${p.name}") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    history.forEach { h ->
                        Row(
                            Modifier.fillMaxWidth().clickable {
                                showHistory = false
                                if (h.id != p.id) onOpen(h.id)
                            }.padding(vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(Fmt.dateShort(h.whenMillis), fontSize = 14.sp)
                            Text(Fmt.amount(h.amount), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = { showHistory = false }) { Text("Close") }
            },
        )
    }
}

@Composable
private fun DarkDivider() {
    Box(Modifier.fillMaxWidth().height(1.dp).background(Pal.DarkLine))
}

/** The bank's own logo when this app ships one, otherwise null (a plain bank icon is drawn). */
private fun bankLogo(name: String): Int? {
    val n = name.lowercase()
    return when {
        "state bank" in n || "sbi" in n -> com.paylog.app.R.drawable.sbi_logo
        "hdfc" in n -> com.paylog.app.R.drawable.hdfc_logo
        else -> null
    }
}

/** Circle, a text column that always starts at the same x, and an amount on the right. */
@Composable
private fun BankLine(
    circle: androidx.compose.ui.unit.Dp,
    tint: Color,
    bankName: String,
    tile: Boolean = false,
    title: String,
    titleSize: androidx.compose.ui.unit.TextUnit,
    subtitle: String,
    amount: String,
    amountSize: androidx.compose.ui.unit.TextUnit,
    boldAmount: Boolean,
    textTop: androidx.compose.ui.unit.Dp,
    extraGap: androidx.compose.ui.unit.Dp = 0.dp,
    extra: (@Composable () -> Unit)? = null,
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        Box(Modifier.width(BankTextStart)) {
            Box(
                Modifier.size(circle).clip(if (tile) RoundedCornerShape(12.dp) else CircleShape)
                    .background(if (tile) Pal.AvatarPurple else Pal.White),
                contentAlignment = Alignment.Center,
            ) {
                val logo = if (tile) null else bankLogo(bankName)
                if (tile) {
                    SvgIcon(Ic.Person, Pal.White, iconSize = circle * 0.55f, stroke = 2.2f)
                } else if (logo != null) {
                    androidx.compose.foundation.Image(
                        painter = androidx.compose.ui.res.painterResource(logo),
                        contentDescription = bankName,
                        modifier = Modifier.fillMaxSize().padding(circle * 0.04f),
                        contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                    )
                } else {
                    SvgIcon(Ic.Bank, tint, iconSize = circle * 0.55f)
                }
            }
        }
        Column(Modifier.weight(1f).padding(top = textTop)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(title, color = Pal.DarkText, fontSize = titleSize, modifier = Modifier.weight(1f))
                Text(
                    amount,
                    color = Pal.DarkText,
                    fontSize = amountSize,
                    fontWeight = if (boldAmount) FontWeight.Bold else FontWeight.Normal,
                )
            }
            if (subtitle.isNotBlank()) {
                Text(subtitle, color = Pal.DarkMuted, fontSize = 13.7.sp, modifier = Modifier.offset(y = (-2).dp))
            }
            if (extra != null) {
                Spacer(Modifier.height(extraGap))
                extra()
            }
        }
    }
}

@Composable
private fun CopyRow(text: String, size: androidx.compose.ui.unit.TextUnit, color: Color, onCopy: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(text, color = color, fontSize = size, modifier = Modifier.weight(1f))
        Box(
            Modifier.padding(end = 4.dp).size(17.dp).wrapContentSize(unbounded = true).clickable(onClick = onCopy).semantics { contentDescription = "Copy" },
            contentAlignment = Alignment.Center,
        ) {
            SvgIcon(
                listOf(
                    "M9.5 8.5h5.5l4 4V20a1 1 0 0 1-1 1H9.5a1 1 0 0 1-1-1V9.5a1 1 0 0 1 1-1z",
                    "M15 8.5v4h4",
                    "M5 15.5V6a1 1 0 0 1 1-1h9.5",
                ),
                Pal.PurpleIcon,
                iconSize = 18.dp,
            )
        }
    }
}

@Composable
private fun RoundAction(modifier: Modifier, paths: List<String>, label: String, onClick: () -> Unit) {
    Column(
        modifier.clickable(onClick = onClick).padding(horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(Modifier.size(48.dp).clip(CircleShape).background(Pal.PurpleDot), contentAlignment = Alignment.Center) {
            SvgIcon(paths, Pal.PurpleIcon, iconSize = 22.dp)
        }
        Text(label, color = Pal.DarkText, fontSize = 12.sp, textAlign = TextAlign.Center)
    }
}
