package com.paylog.app.parser

import com.paylog.app.model.PayApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * The rows below copy the layout of real PhonePe and Google Pay success screens, with invented
 * names, numbers and IDs.
 */
class ReceiptParserTest {
    private val zone = ZoneId.of("Asia/Kolkata")

    private fun millis(y: Int, mo: Int, d: Int, h: Int, mi: Int) =
        LocalDateTime.of(y, mo, d, h, mi).atZone(zone).toInstant().toEpochMilli()

    private val phonePeRows = listOf(
        "Transaction Successful",
        "12:29 pm on 10 Nov 2026",
        "Paid to",
        "Ravi ₹250",
        "••••••4321@ybl",
        "Banking Name : Ravi Kumar Sharma",
        "Sent to : UPI",
        "• XXXXXX4321@ybl",
        "Transfer Details",
        "PhonePe Transaction ID",
        "T2611101229291558000001",
        "Debited from",
        "XXXXXX1234 ₹250",
        "UTR: 700000001234",
        "Send Again View History Split Expense Share Receipt",
        "Contact PhonePe Support",
        "Pay securely with fingerprint",
        "Enjoy seamless and safer payments up to ₹10,000.",
    )

    private val gpayRows = listOf(
        "To Priya Sharma",
        "+91 ••••• •5678",
        "₹120",
        "Pay again",
        "Completed",
        "10 Nov 2026, 12:39 pm",
        "HDFC Bank 1234",
        "UPI transaction ID",
        "130000001234",
        "To: PRIYA SHARMA",
        "••••78-1@okicici on Google Pay",
        "From: TEST USER NAME (HDFC",
        "Bank)",
        "••••01-2@okhdfcbank on Google Pay",
        "Google transaction ID",
        "CICAgXXXXXXXX",
        "POWERED BY UPI",
        "Google Pay",
    )

    @Test
    fun phonePe_receipt_is_read_in_full() {
        val r = ReceiptParser.parse(phonePeRows, null, zone)
        assertEquals(PayApp.PHONEPE, r.app)
        assertEquals("Ravi", r.name)
        assertEquals("XXXXXX4321@ybl", r.upi)
        assertEquals("250", r.amount)
        assertEquals("Ravi Kumar Sharma", r.bankName)
        assertEquals("T2611101229291558000001", r.txnId)
        assertEquals("1234", r.account)
        assertEquals("700000001234", r.utr)
        assertEquals(millis(2026, 11, 10, 12, 29), r.whenMillis)
    }

    @Test
    fun phonePe_labels_and_values_on_separate_rows() {
        val rows = listOf(
            "Transaction Successful",
            "12:29 pm on 10 Nov 2026",
            "Paid to",
            "Ravi",
            "₹250",
            "••••••4321@ybl",
            "Banking Name",
            ":",
            "Ravi Kumar Sharma",
            "Sent to",
            ":",
            "UPI",
            "• XXXXXX4321@ybl",
            "Transfer Details",
            "PhonePe Transaction ID",
            "T2611101229291558000001",
            "Debited from",
            "XXXXXX1234",
            "₹250",
            "UTR:",
            "700000001234",
        )
        val r = ReceiptParser.parse(rows, null, zone)
        assertEquals(PayApp.PHONEPE, r.app)
        assertEquals("Ravi", r.name)
        assertEquals("XXXXXX4321@ybl", r.upi)
        assertEquals("250", r.amount)
        assertEquals("Ravi Kumar Sharma", r.bankName)
        assertEquals("1234", r.account)
        assertEquals("700000001234", r.utr)
    }

    @Test
    fun phonePe_promo_amount_does_not_replace_the_real_one() {
        // The banner "payments up to ₹10,000" must not win over the amount shown twice.
        assertEquals("250", ReceiptParser.parse(phonePeRows, null, zone).amount)
    }

    @Test
    fun googlePay_receipt_is_read_in_full() {
        val r = ReceiptParser.parse(gpayRows, null, zone)
        assertEquals(PayApp.GPAY, r.app)
        assertEquals("Priya Sharma", r.name)
        assertEquals("+91 ••••• •5678", r.upi)
        assertEquals("••••78-1@okicici", r.toUpi)
        assertEquals("120", r.amount)
        assertEquals("PRIYA SHARMA", r.bankName)
        assertEquals("HDFC Bank", r.fromBank)
        assertEquals("1234", r.account)
        assertEquals("130000001234", r.txnId)
        assertEquals("TEST USER NAME", r.fromName)
        assertEquals("••••01-2@okhdfcbank", r.fromUpi)
        assertEquals("CICAgXXXXXXXX", r.googleTxnId)
        assertEquals(millis(2026, 11, 10, 12, 39), r.whenMillis)
    }

    @Test
    fun googlePay_time_without_space_and_amount_with_commas() {
        val rows = gpayRows.map {
            when (it) {
                "10 Nov 2026, 12:39 pm" -> "10 Nov 2026, 12:39pm"
                "₹120" -> "₹1,250.50"
                else -> it
            }
        }
        val r = ReceiptParser.parse(rows, null, zone)
        assertEquals("1250.50", r.amount)
        assertEquals(millis(2026, 11, 10, 12, 39), r.whenMillis)
    }

    @Test
    fun googlePay_morning_and_midnight_times() {
        val am = gpayRows.map { if (it == "10 Nov 2026, 12:39 pm") "3 Dec 2026, 9:05 am" else it }
        assertEquals(millis(2026, 12, 3, 9, 5), ReceiptParser.parse(am, null, zone).whenMillis)
        val midnight = gpayRows.map { if (it == "10 Nov 2026, 12:39 pm") "3 Dec 2026, 12:10 am" else it }
        assertEquals(millis(2026, 12, 3, 0, 10), ReceiptParser.parse(midnight, null, zone).whenMillis)
    }

    @Test
    fun unrelated_text_gives_no_app_and_no_fields() {
        val r = ReceiptParser.parse(listOf("Shopping list", "Milk", "Bread"), null, zone)
        assertNull(r.app)
        assertNull(r.amount)
        assertNull(r.name)
    }

    @Test
    fun empty_input_is_safe() {
        assertNull(ReceiptParser.parse(emptyList(), null, zone).app)
    }

    @Test
    fun hint_is_used_when_the_app_cannot_be_detected() {
        val rows = listOf("Paid to", "Meena", "₹75", "UTR: 700000009999")
        val r = ReceiptParser.parse(rows, PayApp.PHONEPE, zone)
        assertEquals(PayApp.PHONEPE, r.app)
        assertEquals("Meena", r.name)
        assertEquals("75", r.amount)
        assertEquals("700000009999", r.utr)
    }

    private val bankTransferRows = listOf(
        "Transaction Successful",
        "09:15 am on 05 Jan 2026",
        "Transfer to",
        "XXXXXX1234 ₹7,500",
        "State Bank of India",
        "Banking Name : Ravi Kumar Sharma",
        "Transfer Details",
        "PhonePe Transaction ID",
        "T2601050915000012345678",
        "Debited from",
        "XXXXXX4321 ₹7,500",
        "UTR: 001234567890",
        "Send Again View History Share Receipt",
        "Contact PhonePe Support",
        "Powered by UPI",
    )

    @Test
    fun phonePe_bank_transfer_layout() {
        val r = ReceiptParser.parse(bankTransferRows, null, zone)
        assertEquals(PayApp.PHONEPE, r.app)
        assertEquals("Ravi Kumar Sharma", r.name)
        assertEquals("Ravi Kumar Sharma", r.bankName)
        assertEquals("XXXXXX1234", r.upi)
        assertEquals("State Bank of India", r.toBank)
        assertEquals("7500", r.amount)
        assertEquals("T2601050915000012345678", r.txnId)
        assertEquals("4321", r.account)
        assertEquals("001234567890", r.utr)
        assertEquals(millis(2026, 1, 5, 9, 15), r.whenMillis)
    }

    @Test
    fun phonePe_bank_transfer_with_values_on_separate_rows() {
        val rows = bankTransferRows.flatMap { row ->
            when (row) {
                "XXXXXX1234 ₹7,500" -> listOf("XXXXXX1234", "₹7,500")
                "Banking Name : Ravi Kumar Sharma" -> listOf("Banking Name", ":", "Ravi Kumar Sharma")
                else -> listOf(row)
            }
        }
        val r = ReceiptParser.parse(rows, null, zone)
        assertEquals("Ravi Kumar Sharma", r.name)
        assertEquals("XXXXXX1234", r.upi)
        assertEquals("State Bank of India", r.toBank)
        assertEquals("7500", r.amount)
    }

    @Test
    fun phonePe_bank_transfer_when_rupee_sign_is_misread() {
        val rows = bankTransferRows.map { it.replace("₹", "?") }
        assertEquals("7500", ReceiptParser.parse(rows, null, zone).amount)
        val noSign = bankTransferRows.map { it.replace("₹", "") }
        assertEquals("7500", ReceiptParser.parse(noSign, null, zone).amount)
        val separate = bankTransferRows.flatMap {
            if (it == "XXXXXX1234 ₹7,500") listOf("XXXXXX1234", "2 7,500") else listOf(it.replace("₹", ""))
        }
        assertEquals("7500", ReceiptParser.parse(separate, null, zone).amount)
    }
}
