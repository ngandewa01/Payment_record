package com.paylog.app.ui

import android.app.Application
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.paylog.app.data.AppDatabase
import com.paylog.app.data.Payment
import com.paylog.app.model.PayApp
import com.paylog.app.ocr.ScreenshotReader
import com.paylog.app.parser.ParsedReceipt
import com.paylog.app.parser.ReceiptParser
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface Screen {
    data object Home : Screen
    data class Form(val app: PayApp, val editId: Long? = null) : Screen
    data class Success(val id: Long) : Screen
    data class Detail(val id: Long) : Screen
}

enum class FieldKey {
    NAME, UPI, TO_UPI, AMOUNT, BANK_NAME, TO_BANK, TXN_ID, ACCOUNT, UTR,
    FROM_BANK, FROM_NAME, FROM_UPI, GOOGLE_TXN, WHEN,
}

data class FormData(
    val name: String = "",
    val upi: String = "",
    val toUpi: String = "",
    val amount: String = "",
    val bankName: String = "",
    val toBank: String = "",
    val txnId: String = "",
    val account: String = "",
    val utr: String = "",
    val fromBank: String = "",
    val fromName: String = "",
    val fromUpi: String = "",
    val googleTxnId: String = "",
    val whenMillis: Long = System.currentTimeMillis(),
) {
    fun get(key: FieldKey): String = when (key) {
        FieldKey.NAME -> name
        FieldKey.UPI -> upi
        FieldKey.TO_UPI -> toUpi
        FieldKey.AMOUNT -> amount
        FieldKey.BANK_NAME -> bankName
        FieldKey.TO_BANK -> toBank
        FieldKey.TXN_ID -> txnId
        FieldKey.ACCOUNT -> account
        FieldKey.UTR -> utr
        FieldKey.FROM_BANK -> fromBank
        FieldKey.FROM_NAME -> fromName
        FieldKey.FROM_UPI -> fromUpi
        FieldKey.GOOGLE_TXN -> googleTxnId
        FieldKey.WHEN -> ""
    }

    fun with(key: FieldKey, value: String): FormData = when (key) {
        FieldKey.NAME -> copy(name = value)
        FieldKey.UPI -> copy(upi = value)
        FieldKey.TO_UPI -> copy(toUpi = value)
        FieldKey.AMOUNT -> copy(amount = value)
        FieldKey.BANK_NAME -> copy(bankName = value)
        FieldKey.TO_BANK -> copy(toBank = value)
        FieldKey.TXN_ID -> copy(txnId = value)
        FieldKey.ACCOUNT -> copy(account = value)
        FieldKey.UTR -> copy(utr = value)
        FieldKey.FROM_BANK -> copy(fromBank = value)
        FieldKey.FROM_NAME -> copy(fromName = value)
        FieldKey.FROM_UPI -> copy(fromUpi = value)
        FieldKey.GOOGLE_TXN -> copy(googleTxnId = value)
        FieldKey.WHEN -> this
    }
}

sealed interface ScanState {
    data object None : ScanState
    data object Reading : ScanState
    data class Done(val count: Int) : ScanState
    data class Failed(val message: String) : ScanState
}

private fun Payment.toForm() = FormData(
    name = name, upi = upi, toUpi = toUpi, amount = amount, bankName = bankName, toBank = toBank, txnId = txnId,
    account = account, utr = utr, fromBank = fromBank, fromName = fromName, fromUpi = fromUpi,
    googleTxnId = googleTxnId, whenMillis = whenMillis,
)

private fun FormData.toPayment(app: PayApp, cleanAmount: String, id: Long) = Payment(
    id = id,
    app = app.name,
    name = name.trim(),
    upi = upi.trim(),
    amount = cleanAmount,
    bankName = bankName.trim(),
    toUpi = toUpi.trim(),
    toBank = toBank.trim(),
    txnId = txnId.trim(),
    account = account.trim(),
    utr = utr.trim(),
    fromBank = fromBank.trim(),
    fromName = fromName.trim(),
    fromUpi = fromUpi.trim(),
    googleTxnId = googleTxnId.trim(),
    whenMillis = whenMillis,
)

/** Fills [base] with whatever the receipt gave, and says which fields were filled. */
private fun ParsedReceipt.applyTo(base: FormData): Pair<FormData, Set<FieldKey>> {
    var f = base
    val keys = mutableSetOf<FieldKey>()
    fun put(key: FieldKey, value: String?) {
        if (!value.isNullOrBlank()) {
            f = f.with(key, value.trim())
            keys += key
        }
    }
    put(FieldKey.NAME, name)
    put(FieldKey.UPI, upi)
    put(FieldKey.TO_UPI, toUpi)
    put(FieldKey.AMOUNT, amount)
    put(FieldKey.BANK_NAME, bankName)
    put(FieldKey.TO_BANK, toBank)
    put(FieldKey.TXN_ID, txnId)
    put(FieldKey.ACCOUNT, account)
    put(FieldKey.UTR, utr)
    put(FieldKey.FROM_BANK, fromBank)
    put(FieldKey.FROM_NAME, fromName)
    put(FieldKey.FROM_UPI, fromUpi)
    put(FieldKey.GOOGLE_TXN, googleTxnId)
    if (whenMillis != null) {
        f = f.copy(whenMillis = whenMillis)
        keys += FieldKey.WHEN
    }
    return f to keys
}

/** "1,250.50" or "₹1250.5" become "1250.5". Returns null for anything that is not a positive number. */
fun normalizeAmount(raw: String): String? =
    raw.replace(",", "").replace("₹", "").trim()
        .toBigDecimalOrNull()
        ?.takeIf { it.signum() > 0 }
        ?.stripTrailingZeros()
        ?.toPlainString()

class AppViewModel(application: Application) : AndroidViewModel(application) {
    private val dao = AppDatabase.get(application).dao()
    private val prefs = application.getSharedPreferences("paylog", android.content.Context.MODE_PRIVATE)

    /** Receipts show only a logo for your own bank, so the name is remembered per account last-4. */
    private fun rememberBank(account: String, bank: String) {
        if (bank.isNotBlank()) prefs.edit().putString("last_bank", bank).apply()
        if (account.isNotBlank() && bank.isNotBlank()) prefs.edit().putString("bank_$account", bank).apply()
    }

    val payments: StateFlow<List<Payment>> =
        dao.observeAll().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    var stack by mutableStateOf<List<Screen>>(listOf(Screen.Home))
        private set
    val current: Screen get() = stack.last()

    var form by mutableStateOf(FormData())
        private set
    var autoFilled by mutableStateOf<Set<FieldKey>>(emptySet())
        private set
    var scan by mutableStateOf<ScanState>(ScanState.None)
        private set
    var showErrors by mutableStateOf(false)
        private set
    var reading by mutableStateOf(false)
        private set
    var homeMessage by mutableStateOf<String?>(null)
        private set
    var savedAt by mutableLongStateOf(0L)
        private set

    private var initialForm = FormData()

    /** True when the open form holds anything the user has not saved. */
    val isFormDirty: Boolean get() = form != initialForm

    // ------------------------------------------------------------ navigation

    fun pop() {
        if (stack.size > 1) stack = stack.dropLast(1)
    }

    fun goHome() {
        stack = listOf(Screen.Home)
    }

    fun openDetail(id: Long) {
        stack = stack + Screen.Detail(id)
    }

    fun finishSuccess(id: Long) {
        if (current == Screen.Success(id)) stack = listOf(Screen.Home, Screen.Detail(id))
    }

    fun clearHomeMessage() {
        homeMessage = null
    }

    // ------------------------------------------------------------------ form

    private fun resetForm(f: FormData) {
        form = f
        initialForm = f
        autoFilled = emptySet()
        scan = ScanState.None
        showErrors = false
    }

    fun startNew(app: PayApp) {
        resetForm(if (app == PayApp.PHONEPE) FormData(fromBank = prefs.getString("last_bank", null) ?: "HDFC Bank") else FormData())
        stack = stack + Screen.Form(app)
    }

    fun startEdit(p: Payment) {
        resetForm(p.toForm())
        stack = stack + Screen.Form(p.payApp, p.id)
    }

    /** Opens a fresh form for the same receiver; amount and date start empty and current. */
    fun sendAgain(p: Payment) {
        resetForm(
            FormData(
                name = p.name, upi = p.upi, toUpi = p.toUpi, bankName = p.bankName, toBank = p.toBank,
                account = p.account, fromBank = p.fromBank, fromName = p.fromName, fromUpi = p.fromUpi,
                whenMillis = System.currentTimeMillis(),
            ),
        )
        stack = stack + Screen.Form(p.payApp)
    }

    fun setField(key: FieldKey, value: String) {
        form = form.with(key, value)
        autoFilled = autoFilled - key
    }

    fun setWhen(millis: Long) {
        form = form.copy(whenMillis = millis)
        autoFilled = autoFilled - FieldKey.WHEN
    }

    fun save() {
        val screen = current as? Screen.Form ?: return
        val data = form
        val amount = normalizeAmount(data.amount)
        // Bank-transfer receipts have no separate "Paid to" line; the banking name is the person.
        val named = if (data.name.isBlank() && data.bankName.isNotBlank()) data.copy(name = data.bankName) else data
        if (named.name.isBlank() || named.upi.isBlank() || amount == null) {
            showErrors = true
            return
        }
        viewModelScope.launch {
            if (screen.app == PayApp.PHONEPE) rememberBank(named.account.trim(), named.fromBank.trim())
            val payment = named.toPayment(screen.app, amount, screen.editId ?: 0L)
            if (screen.editId != null) {
                dao.update(payment)
                pop()
            } else {
                val id = dao.insert(payment)
                savedAt = System.currentTimeMillis()
                stack = listOf(Screen.Home, Screen.Success(id))
            }
        }
    }

    fun delete(id: Long) {
        viewModelScope.launch {
            dao.delete(id)
            goHome()
        }
    }

    // ------------------------------------------------------------ screenshots

    /**
     * Reads a receipt screenshot. From the home screen ([forApp] null) the app is detected and the
     * matching form opens. From a form, only the fields the screenshot gave are replaced.
     * The image itself is never stored.
     */
    fun scanImage(uri: Uri, forApp: PayApp?) {
        viewModelScope.launch {
            reading = true
            if (forApp != null) scan = ScanState.Reading
            val parsed = try {
                ReceiptParser.parse(ScreenshotReader.readRows(getApplication<Application>(), uri), forApp)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                null
            } finally {
                reading = false
            }
            handleScan(parsed, forApp)
        }
    }

    private fun handleScan(parsed: ParsedReceipt?, forApp: PayApp?) {
        val fromHome = forApp == null
        val target = parsed?.app ?: forApp
        if (parsed == null || target == null) {
            val message = if (parsed == null) {
                "Couldn't read that image. Try another screenshot, or type the details."
            } else {
                "Couldn't tell whether this is a PhonePe or Google Pay receipt. " +
                    "Open the app's page and upload it there."
            }
            if (fromHome) homeMessage = message else scan = ScanState.Failed(message)
            return
        }

        if (fromHome) resetForm(FormData())
        val (scanned, scannedKeys) = parsed.applyTo(form)
        var filled = scanned
        val keys = scannedKeys.toMutableSet()
        if (target == PayApp.PHONEPE && filled.fromBank.isBlank()) {
            val bank = prefs.getString("bank_${filled.account}", null) ?: prefs.getString("last_bank", null) ?: "HDFC Bank"
            filled = filled.copy(fromBank = bank)
            keys += FieldKey.FROM_BANK
        }
        form = filled
        autoFilled = keys
        scan = if (keys.isEmpty()) {
            ScanState.Failed("No details found in that image. Fill them in by hand.")
        } else {
            ScanState.Done(keys.size)
        }
        // A scanned form counts as unsaved work even before the user edits anything.
        initialForm = FormData()

        val openForm = current as? Screen.Form
        stack = when {
            fromHome -> stack + Screen.Form(target)
            openForm != null && openForm.app != target -> stack.dropLast(1) + Screen.Form(target)
            else -> stack
        }
    }
}
