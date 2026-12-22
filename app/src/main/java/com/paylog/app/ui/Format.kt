package com.paylog.app.ui

import java.text.NumberFormat
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.Locale

/** Text shown for amounts and dates, matching how each app writes them. */
object Fmt {
    private val shortMonths = arrayOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
    private val longMonths = arrayOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December",
    )

    private fun at(millis: Long): ZonedDateTime = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault())

    private fun time12(z: ZonedDateTime, upper: Boolean): String {
        val hour = if (z.hour % 12 == 0) 12 else z.hour % 12
        val marker = if (z.hour >= 12) "pm" else "am"
        return "%d:%02d %s".format(hour, z.minute, if (upper) marker.uppercase() else marker)
    }

    /** "₹1,250.50", with Indian digit grouping. Whole amounts show no decimals. */
    fun amount(raw: String): String {
        val value = raw.toBigDecimalOrNull() ?: return "₹$raw"
        val nf = NumberFormat.getNumberInstance(Locale("en", "IN"))
        nf.minimumFractionDigits = if (value.stripTrailingZeros().scale() > 0) 2 else 0
        nf.maximumFractionDigits = 2
        return "₹" + nf.format(value)
    }

    /** "10 Nov 2026, 12:39 pm" (Google Pay, and the home list). */
    fun dateShort(millis: Long): String {
        val z = at(millis)
        return "${z.dayOfMonth} ${shortMonths[z.monthValue - 1]} ${z.year}, ${time12(z, false)}"
    }

    /** "12:29 pm on 10 Nov 2026" (PhonePe receipt header). */
    fun phonePeHeader(millis: Long): String {
        val z = at(millis)
        return "${time12(z, false)} on ${"%02d".format(z.dayOfMonth)} ${shortMonths[z.monthValue - 1]} ${z.year}"
    }

    /** "10 November 2026 at 12:33 PM" (PhonePe success screen). */
    fun phonePeSplash(millis: Long): String {
        val z = at(millis)
        return "${z.dayOfMonth} ${longMonths[z.monthValue - 1]} ${z.year} at ${time12(z, true)}"
    }
}
