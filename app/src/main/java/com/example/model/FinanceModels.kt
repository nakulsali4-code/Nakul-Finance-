package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class TransactionType(val gujaratiLabel: String) {
    INCOME("આવક"),
    EXPENSE("ખર્ચ"),
    TRANSFER("ટ્રાન્સફર");

    companion object {
        fun fromRaw(raw: String): TransactionType =
            entries.firstOrNull { it.name == raw } ?: EXPENSE
    }
}

object TransferDirections {
    const val BANK_TO_CASH_ID = "transfer_bank_to_cash"
    const val BANK_TO_CASH_LABEL = "બેંક → રોકડ (ઉપાડ)"
    const val CASH_TO_BANK_ID = "transfer_cash_to_bank"
    const val CASH_TO_BANK_LABEL = "રોકડ → બેંક (જમા)"
}

enum class PaymentMode(val gujaratiLabel: String) {
    CASH("રોકડ (Cash)"),
    UPI("UPI"),
    BANK_TRANSFER("બેંક ટ્રાન્સફર"),
    OTHER("અન્ય");

    companion object {
        fun fromRaw(raw: String): PaymentMode =
            entries.firstOrNull { it.name == raw } ?: CASH
    }
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class FinanceTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val transactionCode: String = "",
    val type: String = TransactionType.EXPENSE.name,
    val amountPaise: Long = 0L,
    val categoryId: String = "",
    val categoryName: String = "",
    val paymentMode: String = PaymentMode.CASH.name,
    val dateKey: String = "",
    val timeText: String = "",
    val timestampMillis: Long = 0L,
    val remark: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedType: TransactionType
        get() = TransactionType.fromRaw(type)

    val parsedPaymentMode: PaymentMode
        get() = PaymentMode.fromRaw(paymentMode)
}

@Keep
@IgnoreExtraProperties
data class FinanceCategory(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val type: String = TransactionType.EXPENSE.name,
    val iconKey: String = "other",
    val colorHex: Long = 0xFF0A6847L,
    val systemDefault: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedType: TransactionType
        get() = TransactionType.fromRaw(type)
}

@Keep
@IgnoreExtraProperties
data class SavingsTarget(
    @DocumentId val id: String = "",
    val userId: String = "",
    val yearMonth: String = "",
    val targetAmountPaise: Long = 0L,
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SavingsEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val amountPaise: Long = 0L,
    val dateKey: String = "",
    val timestampMillis: Long = 0L,
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

enum class DebtType(val gujaratiLabel: String, val shortLabel: String) {
    PAYABLE("દેવું (આપવાના)", "દેવું"),
    RECEIVABLE("લેણું (લેવાના)", "લેણું");

    companion object {
        fun fromRaw(raw: String): DebtType =
            entries.firstOrNull { it.name == raw } ?: PAYABLE
    }
}

enum class DebtStatus(val gujaratiLabel: String) {
    PENDING("બાકી"),
    SETTLED("ચૂકતે");

    companion object {
        fun fromRaw(raw: String): DebtStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

@Keep
@IgnoreExtraProperties
data class DebtEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val type: String = DebtType.PAYABLE.name,
    val personName: String = "",
    val amountPaise: Long = 0L,
    val paidPaise: Long = 0L,
    val status: String = DebtStatus.PENDING.name,
    val dateKey: String = "",
    val dueDateKey: String = "",
    val timestampMillis: Long = 0L,
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedType: DebtType
        get() = DebtType.fromRaw(type)

    val parsedStatus: DebtStatus
        get() = DebtStatus.fromRaw(status)

    val remainingPaise: Long
        get() = (amountPaise - paidPaise).coerceAtLeast(0L)
}

@Keep
@IgnoreExtraProperties
data class NoteEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val content: String = "",
    val pinned: Boolean = false,
    val completed: Boolean = false,
    val reminderEnabled: Boolean = false,
    val reminderAtMillis: Long = 0L,
    val reminderDateKey: String = "",
    val reminderTimeText: String = "",
    val updatedMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

enum class TaskPriority(val gujaratiLabel: String) {
    LOW("સામાન્ય"),
    MEDIUM("મધ્યમ"),
    HIGH("ઉચ્ચ");

    companion object {
        fun fromRaw(raw: String): TaskPriority =
            entries.firstOrNull { it.name == raw } ?: MEDIUM
    }
}

@Keep
@IgnoreExtraProperties
data class TaskEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val description: String = "",
    val priority: String = TaskPriority.MEDIUM.name,
    val completed: Boolean = false,
    val dueDateKey: String = "",
    val dueTimeText: String = "",
    val dueAtMillis: Long = 0L,
    val reminderEnabled: Boolean = true,
    val repeatDaily: Boolean = false,
    val updatedMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedPriority: TaskPriority
        get() = TaskPriority.fromRaw(priority)
}

data class DefaultCategorySeed(
    val id: String,
    val name: String,
    val type: TransactionType,
    val iconKey: String,
    val colorHex: Long
)

object DefaultCategories {
    const val PAYABLE_CATEGORY_ID = "exp_payable"
    const val RECEIVABLE_CATEGORY_ID = "inc_receivable"

    val expenseDefaults = listOf(
        DefaultCategorySeed("exp_petrol", "પેટ્રોલ (Petrol)", TransactionType.EXPENSE, "petrol", 0xFFEA580CL),
        DefaultCategorySeed("exp_food", "ભોજન (Food)", TransactionType.EXPENSE, "food", 0xFFD97706L),
        DefaultCategorySeed("exp_shopping", "ખરીદી (Shopping)", TransactionType.EXPENSE, "shopping", 0xFFDB2777L),
        DefaultCategorySeed("exp_travel", "મુસાફરી (Travel)", TransactionType.EXPENSE, "travel", 0xFF2563EBL),
        DefaultCategorySeed("exp_mobile", "મોબાઇલ રિચાર્જ", TransactionType.EXPENSE, "mobile", 0xFF7C3AEDL),
        DefaultCategorySeed("exp_electricity", "વીજળી બિલ", TransactionType.EXPENSE, "electricity", 0xFFEAB308L),
        DefaultCategorySeed("exp_medical", "મેડિકલ (Medical)", TransactionType.EXPENSE, "medical", 0xFFDC2626L),
        DefaultCategorySeed("exp_personal", "વ્યક્તિગત (Personal)", TransactionType.EXPENSE, "personal", 0xFF0D9488L),
        DefaultCategorySeed("exp_home", "ઘર ખર્ચ (Home)", TransactionType.EXPENSE, "home", 0xFF059669L),
        DefaultCategorySeed(PAYABLE_CATEGORY_ID, "દેવું (ચુકવણી)", TransactionType.EXPENSE, "debt_payable", 0xFFF59E0BL),
        DefaultCategorySeed("exp_other", "અન્ય (Other)", TransactionType.EXPENSE, "other", 0xFF64748BL)
    )

    val incomeDefaults = listOf(
        DefaultCategorySeed("inc_salary", "પગાર (Salary)", TransactionType.INCOME, "salary", 0xFF15803DL),
        DefaultCategorySeed("inc_business", "વેપાર (Business)", TransactionType.INCOME, "business", 0xFF0A6847L),
        DefaultCategorySeed("inc_freelance", "ફ્રીલાન્સ (Freelance)", TransactionType.INCOME, "freelance", 0xFF0284C7L),
        DefaultCategorySeed("inc_interest", "વ્યાજ / રોકાણ", TransactionType.INCOME, "investment", 0xFF7C3AEDL),
        DefaultCategorySeed("inc_gift", "ભેટ / બોનસ", TransactionType.INCOME, "gift", 0xFFD97706L),
        DefaultCategorySeed(RECEIVABLE_CATEGORY_ID, "લેણું (વસૂલાત)", TransactionType.INCOME, "debt_receivable", 0xFF0891B2L),
        DefaultCategorySeed("inc_other", "અન્ય આવક", TransactionType.INCOME, "other", 0xFF475569L)
    )

    val allDefaults = expenseDefaults + incomeDefaults

    val debtSystemDefaults = listOf(
        expenseDefaults.first { it.id == PAYABLE_CATEGORY_ID },
        incomeDefaults.first { it.id == RECEIVABLE_CATEGORY_ID }
    )

    fun isPayableCategory(category: FinanceCategory?): Boolean {
        if (category == null) return false
        if (category.id == PAYABLE_CATEGORY_ID) return true
        val lower = category.name.lowercase()
        return category.parsedType == TransactionType.EXPENSE &&
            (lower.contains("દેવું") || lower.contains("દેવ") || lower.contains("payable") || lower.contains("debt"))
    }

    fun isReceivableCategory(category: FinanceCategory?): Boolean {
        if (category == null) return false
        if (category.id == RECEIVABLE_CATEGORY_ID) return true
        val lower = category.name.lowercase()
        return category.parsedType == TransactionType.INCOME &&
            (lower.contains("લેણું") || lower.contains("receivable") || lower.contains("વસૂલાત"))
    }
}
