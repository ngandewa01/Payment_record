package com.paylog.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.paylog.app.model.PayApp

/**
 * One saved payment. Fields that only exist on one app's receipt stay empty for the other.
 * [app] holds the [PayApp] name so no type converter is needed.
 */
@Entity(tableName = "payments")
data class Payment(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val app: String,
    val name: String,
    /** Mobile number or UPI ID exactly as the receipt shows it (often masked). */
    val upi: String,
    /** Amount as plain digits with an optional decimal part, for example "1250.50". */
    val amount: String,
    /** Receiver's name as the bank holds it (PhonePe "Banking name", Google Pay "To:"). */
    val bankName: String = "",
    /** Receiver UPI ID shown under "To:" on Google Pay when the top line is a phone number. */
    val toUpi: String = "",
    /** PhonePe Transaction ID or Google Pay UPI transaction ID. */
    val txnId: String = "",
    val account: String = "",
    val utr: String = "",
    /** PhonePe bank-transfer receipts: the receiver's bank, for example "State Bank of India". */
    val toBank: String = "",
    val fromBank: String = "",
    val fromName: String = "",
    val fromUpi: String = "",
    val googleTxnId: String = "",
    val whenMillis: Long,
) {
    val payApp: PayApp get() = PayApp.valueOf(app)
}
