package com.paylog.app.parser

import com.paylog.app.model.PayApp
import java.time.LocalDateTime
import java.time.ZoneId

/** Everything that could be read from a receipt screenshot. Missing items stay null. */
data class ParsedReceipt(
    val app: PayApp? = null,
    val name: String? = null,
    val upi: String? = null,
    val toUpi: String? = null,
    val amount: String? = null,
    val bankName: String? = null,
    val toBank: String? = null,
    val txnId: String? = null,
    val account: String? = null,
    val utr: String? = null,
    val fromBank: String? = null,
    val fromName: String? = null,
    val fromUpi: String? = null,
    val googleTxnId: String? = null,
    val whenMillis: Long? = null,
)

/**
 * Turns the text rows read from a PhonePe or Google Pay "payment successful" screen into fields.
 *
 * Input is one string per visual row, top to bottom. Labels and values may sit on the same row
 * ("Banking Name : Ravi") or on separate rows, and both are handled. Nothing here depends on a
 * particular person, bank or number: every value is taken from the text itself.
 */
object ReceiptParser {
    private val IC = RegexOption.IGNORE_CASE

    private val UPI_ID = Regex("""[A-Za-z0-9•·*._\-]+@[A-Za-z][A-Za-z0-9.]*""")
    private val AMOUNT = Regex("""(?:₹|Rs\.?|INR)\s*([0-9][0-9,]*(?:\.[0-9]{1,2})?)""", IC)
    private val TRAILING_AMOUNT = Regex("""\s*(?:₹|Rs\.?|INR)\s*[0-9][0-9,]*(?:\.[0-9]{1,2})?\s*$""", IC)
    private val PURE_AMOUNT = Regex("""^(?:₹|Rs\.?|INR)?\s*[0-9][0-9,]*(?:\.[0-9]{1,2})?$""", IC)
    private val MASKED_ONLY = Regex("""^[\s•·*Xx0-9+\-]+$""")
    private val PHONE = Regex("""^\+?\d{0,3}[\s•·*Xx\d\-]{6,}$""")
    private val MASKED_ACCOUNT = Regex("""[Xx*•·]{2,}\s*(\d{3,6})""")
    private val MASKED_TOKEN = Regex("""[Xx*•·]{2,}\s*\d{3,6}""")
    private val BANK_ROW = Regex("""^([A-Za-z][A-Za-z&. ]*?)\s+(\d{3,6})$""")

    private val MONTHS = listOf("jan", "feb", "mar", "apr", "may", "jun", "jul", "aug", "sep", "oct", "nov", "dec")

    /** "12:29 pm on 10 Nov 2026" (PhonePe header). */
    private val PP_DATE = Regex(
        """(\d{1,2}):(\d{2})\s*([ap])\.?m\.?\s+on\s+(\d{1,2})\s+([A-Za-z]{3,9})\s+(\d{4})""", IC,
    )

    /** "10 Nov 2026, 12:39 pm" (Google Pay). */
    private val GP_DATE = Regex(
        """(\d{1,2})\s+([A-Za-z]{3,9})\s+(\d{4})\s*,?\s*(\d{1,2}):(\d{2})\s*([ap])\.?m\.?""", IC,
    )

    fun parse(rows: List<String>, hint: PayApp? = null, zone: ZoneId = ZoneId.systemDefault()): ParsedReceipt {
        val lines = rows.map { it.replace(Regex("""\s+"""), " ").trim() }.filter { it.isNotEmpty() }
        if (lines.isEmpty()) return ParsedReceipt()
        return when (detect(lines) ?: hint) {
            PayApp.PHONEPE -> parsePhonePe(lines, zone)
            PayApp.GPAY -> parseGpay(lines, zone)
            null -> ParsedReceipt()
        }
    }

    /** Scores the text against each app's wording; null when it cannot tell. */
    internal fun detect(lines: List<String>): PayApp? {
        val text = lines.joinToString("\n")
        val low = text.lowercase()
        var pp = 0
        var gp = 0
        if ("phonepe" in low) pp += 2
        if ("banking name" in low) pp++
        if ("transfer details" in low) pp++
        if (Regex("""\bT\d{15,25}\b""").containsMatchIn(text)) pp++
        if (Regex("""\butr\b""").containsMatchIn(low)) pp++
        if ("google pay" in low || "google transaction" in low) gp += 2
        if ("upi transaction id" in low) gp++
        if ("powered by" in low) gp++
        if (lines.any { it.equals("completed", ignoreCase = true) }) gp++
        return when {
            maxOf(pp, gp) < 2 || pp == gp -> null
            pp > gp -> PayApp.PHONEPE
            else -> PayApp.GPAY
        }
    }

    // ---------------------------------------------------------------- PhonePe

    private fun parsePhonePe(lines: List<String>, zone: ZoneId): ParsedReceipt {
        val text = lines.joinToString("\n")

        val paidIdx = lines.indexOfFirst { Regex("""^paid\s*to""", IC).containsMatchIn(it) }
        var name: String? = null
        if (paidIdx >= 0) {
            for (j in paidIdx + 1..minOf(paidIdx + 4, lines.lastIndex)) {
                val cand = lines[j].replace(TRAILING_AMOUNT, "").trim()
                if (cand.isEmpty() || "@" in cand || MASKED_ONLY.matches(cand) || PURE_AMOUNT.matches(cand)) continue
                name = cand
                break
            }
        }

        // Bank-transfer layout: "Transfer to", a masked account, then the receiver's bank.
        var maskedTarget: String? = null
        var toBank: String? = null
        val transferIdx = lines.indexOfFirst { Regex("""^transfer\s*to\b""", IC).containsMatchIn(it) }
        if (transferIdx >= 0) {
            val window = lines.subList(transferIdx + 1, minOf(transferIdx + 5, lines.size))
            val accIdx = window.indexOfFirst { MASKED_TOKEN.containsMatchIn(it) }
            if (accIdx >= 0) {
                maskedTarget = MASKED_TOKEN.find(window[accIdx])!!.value.replace(" ", "")
                toBank = window.drop(accIdx + 1).take(2).map { it.replace(TRAILING_AMOUNT, "").trim() }
                    .firstOrNull { it.length > 2 && it.all { c -> c.isLetter() || c == ' ' || c == '.' || c == '&' } &&
                        !it.contains("banking name", ignoreCase = true) }
            }
        }

        val sentIdx = lines.indexOfFirst { it.contains("sent to", ignoreCase = true) }
        val upiFromSentTo = if (sentIdx >= 0) {
            UPI_ID.find(lines.drop(sentIdx).take(4).joinToString(" "))?.value
        } else {
            null
        }
        val upi = upiFromSentTo ?: UPI_ID.find(text)?.value ?: maskedTarget ?: phoneBelow(lines, paidIdx)

        val debitedIdx = lines.indexOfFirst { it.contains("debited from", ignoreCase = true) }
        val account = if (debitedIdx >= 0) {
            lines.drop(debitedIdx).take(4).firstNotNullOfOrNull { row ->
                MASKED_ACCOUNT.find(row)?.groupValues?.get(1)?.takeLast(4)
            }
        } else {
            null
        }

        val utr = Regex("""UTR\s*(?:No\.?|Number)?\s*[:\-]?\s*(\d{10,16})""", IC)
            .find(text)?.groupValues?.get(1)

        val txnId = Regex("""\bT\d{15,25}\b""").find(text)?.value
            ?: valueAfter(lines, Regex("""PhonePe\s*Transaction\s*ID""", IC))
                ?.replace(" ", "")?.takeIf { it.length >= 10 }

        val bankName = valueAfter(lines, Regex("""Banking\s*Name""", IC))
            ?.takeUnless { it.contains("sent to", ignoreCase = true) }
            ?.let(::tidyName)
            ?.takeIf { it.isNotEmpty() }

        return ParsedReceipt(
            app = PayApp.PHONEPE,
            // The bank-transfer receipt has no "Paid to" line; the banking name is the person.
            name = name ?: if (transferIdx >= 0) bankName else null,
            upi = upi,
            amount = amountOf(text) ?: amountBesideAccounts(lines),
            bankName = bankName,
            toBank = toBank,
            txnId = txnId,
            account = account,
            utr = utr,
            whenMillis = dateTime(text, zone),
        )
    }

    // ------------------------------------------------------------- Google Pay

    private fun parseGpay(lines: List<String>, zone: ZoneId): ParsedReceipt {
        val text = lines.joinToString("\n")

        // "To Priya" (display name) as opposed to "To: PRIYA SHARMA" (banking name).
        val nameIdx = lines.indexOfFirst { Regex("""^to\s+(?!:)\S""", IC).containsMatchIn(it) }
        val name = if (nameIdx >= 0) {
            lines[nameIdx].replace(Regex("""^to\s+""", IC), "").replace(TRAILING_AMOUNT, "").trim()
        } else {
            null
        }
        val phone = phoneBelow(lines, nameIdx)

        val amount = AMOUNT.find(lines.drop(maxOf(nameIdx, 0)).joinToString("\n"))
            ?.groupValues?.get(1)?.replace(",", "")

        // Bank card row such as "HDFC Bank 5997", just above "UPI transaction ID".
        val txnLabelIdx = lines.indexOfFirst { Regex("""upi\s*transaction\s*id""", IC).containsMatchIn(it) }
        val bankCandidates = if (txnLabelIdx > 0) {
            lines.subList(maxOf(0, txnLabelIdx - 3), txnLabelIdx).asReversed()
        } else {
            lines
        }
        var fromBank: String? = null
        var account: String? = null
        for (row in bankCandidates) {
            val m = BANK_ROW.find(row) ?: continue
            fromBank = m.groupValues[1].trim()
            account = m.groupValues[2].takeLast(4)
            break
        }

        val txnId = valueAfter(lines, Regex("""UPI\s*transaction\s*ID""", IC))
            ?.let { Regex("""\d{9,16}""").find(it.replace(" ", ""))?.value }

        val toBlock = blockAfter(lines, Regex("""^to\s*:""", IC))
        val fromBlock = blockAfter(lines, Regex("""^from\s*:""", IC))

        var fromName: String? = null
        var bankFromBlock: String? = null
        fromBlock?.first?.let { raw ->
            val m = Regex("""^(.*?)\s*\(([^)]*)\)?\s*$""").find(raw)
            if (m != null) {
                fromName = m.groupValues[1].trim()
                bankFromBlock = m.groupValues[2].trim()
            } else {
                fromName = raw
            }
        }

        val googleTxn = valueAfter(lines, Regex("""Google\s*transaction\s*ID""", IC))
            ?.let { Regex("""[A-Za-z0-9_\-]{8,}""").find(it)?.value }

        return ParsedReceipt(
            app = PayApp.GPAY,
            name = name?.takeIf { it.isNotEmpty() },
            upi = phone ?: toBlock?.second,
            toUpi = toBlock?.second,
            amount = amount,
            bankName = toBlock?.first?.takeIf { it.isNotEmpty() },
            txnId = txnId,
            account = account,
            fromBank = fromBank ?: bankFromBlock?.takeIf { it.isNotEmpty() },
            fromName = fromName?.takeIf { it.isNotEmpty() },
            fromUpi = fromBlock?.second,
            googleTxnId = googleTxn,
            whenMillis = dateTime(text, zone),
        )
    }

    // ---------------------------------------------------------------- helpers

    /** The text after a label, on the same row or within the next few rows. */
    private fun valueAfter(lines: List<String>, label: Regex, lookahead: Int = 3): String? {
        for (i in lines.indices) {
            val m = label.find(lines[i]) ?: continue
            val rest = lines[i].substring(m.range.last + 1).trim().trimStart(':', '-', '–', ' ').trim()
            if (rest.isNotEmpty()) return rest
            for (j in i + 1..minOf(i + lookahead, lines.lastIndex)) {
                val v = lines[j].trim().trimStart(':', ' ').trim()
                if (v.isNotEmpty()) return v
            }
        }
        return null
    }

    /**
     * Collects a wrapped block that starts at a row matching [prefix] and ends at the row holding a
     * UPI ID. Returns the joined text without the prefix, and the UPI ID if one was found.
     */
    private fun blockAfter(lines: List<String>, prefix: Regex): Pair<String, String?>? {
        val i = lines.indexOfFirst { prefix.containsMatchIn(it) }
        if (i < 0) return null
        val parts = mutableListOf<String>()
        var id: String? = null
        for (j in i..minOf(i + 4, lines.lastIndex)) {
            val idMatch = UPI_ID.find(lines[j])
            if (idMatch != null) {
                id = idMatch.value
                val before = lines[j].substring(0, idMatch.range.first).trim()
                if (before.isNotEmpty()) parts += before
                break
            }
            parts += lines[j]
        }
        val text = parts.joinToString(" ").replace(prefix, "").trim()
        return text to id
    }

    /** A masked phone number on one of the rows just below row [from]. */
    private fun phoneBelow(lines: List<String>, from: Int): String? {
        if (from < 0) return null
        return lines.drop(from + 1).take(4).firstOrNull { row ->
            PHONE.matches(row) && row.count { it.isDigit() } >= 3
        }
    }

    /**
     * Fallback for when the rupee sign is misread: the number at the end of a row that holds a masked
     * account, or alone on the row right below it. Most frequent wins; the first one breaks ties.
     */
    private fun amountBesideAccounts(lines: List<String>): String? {
        val tail = Regex("""(?:^|\s)\S?\s?(\d{1,3}(?:,\d{2,3})+(?:\.\d{1,2})?|\d{1,7}(?:\.\d{1,2})?)\s*$""")
        val loneNumber = Regex("""^\S?\s?(\d{1,3}(?:,\d{2,3})+(?:\.\d{1,2})?|\d{1,7}(?:\.\d{1,2})?)$""")
        val found = mutableListOf<String>()
        for ((i, row) in lines.withIndex()) {
            val m = MASKED_TOKEN.find(row) ?: continue
            val after = row.substring(m.range.last + 1).trim()
            val hit = if (after.isNotEmpty()) tail.find(" $after")?.groupValues?.get(1)
            else lines.getOrNull(i + 1)?.let { loneNumber.find(it.trim())?.groupValues?.get(1) }
            hit?.replace(",", "")?.let { found += it }
        }
        if (found.isEmpty()) return null
        val counts = found.groupingBy { it }.eachCount()
        val top = counts.values.max()
        return found.first { counts[it] == top }
    }

    /** The amount that appears most often; the first one in the text wins a tie. */
    private fun amountOf(text: String): String? {
        val all = AMOUNT.findAll(text).map { it.groupValues[1].replace(",", "") }.toList()
        if (all.isEmpty()) return null
        val counts = all.groupingBy { it }.eachCount()
        val top = counts.values.max()
        return all.first { counts[it] == top }
    }

    private fun tidyName(raw: String): String =
        raw.replace(Regex("""[^\p{L}.'\s\-]+$"""), "").trim()

    private fun dateTime(text: String, zone: ZoneId): Long? {
        PP_DATE.find(text)?.let { m ->
            val (h, min, ap, d, mon, y) = m.destructured
            toMillis(y.toInt(), mon, d.toInt(), h.toInt(), min.toInt(), ap.equals("p", ignoreCase = true), zone)
                ?.let { return it }
        }
        GP_DATE.find(text)?.let { m ->
            val (d, mon, y, h, min, ap) = m.destructured
            toMillis(y.toInt(), mon, d.toInt(), h.toInt(), min.toInt(), ap.equals("p", ignoreCase = true), zone)
                ?.let { return it }
        }
        return null
    }

    private fun toMillis(year: Int, monthName: String, day: Int, hour12: Int, minute: Int, pm: Boolean, zone: ZoneId): Long? {
        val month = MONTHS.indexOf(monthName.take(3).lowercase()) + 1
        if (month == 0 || hour12 !in 1..12 || minute !in 0..59 || day !in 1..31) return null
        val hour24 = (hour12 % 12) + if (pm) 12 else 0
        return try {
            LocalDateTime.of(year, month, day, hour24, minute).atZone(zone).toInstant().toEpochMilli()
        } catch (e: Exception) {
            null
        }
    }
}
