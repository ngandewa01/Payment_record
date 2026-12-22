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
