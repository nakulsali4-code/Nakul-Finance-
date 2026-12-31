package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.FinanceRepository
import com.example.data.GoogleSheetSyncConfig
import com.example.data.GoogleSheetsSyncManager
import com.example.model.DebtEntry
import com.example.model.DebtStatus
import com.example.model.DebtType
import com.example.model.FinanceCategory
import com.example.model.FinanceTransaction
import com.example.model.NoteEntry
import com.example.model.PaymentMode
import com.example.model.SavingsEntry
import com.example.model.SavingsTarget
import com.example.model.TaskEntry
import com.example.model.TaskPriority
import com.example.model.TransactionType
import com.example.model.UiState
import com.example.reminder.NoteReminderScheduler
import com.example.util.FinanceDateUtils
import com.example.util.IndianCurrencyFormatter
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

data class MonthlyChartPoint(
    val year: Int,
    val month: Int,
    val label: String,
    val incomePaise: Long,
    val expensePaise: Long
)

data class CategoryBreakdownItem(
    val categoryId: String,
    val categoryName: String,
    val iconKey: String,
    val colorHex: Long,
    val totalPaise: Long,
    val percentage: Float,
    val transactionCount: Int
)

data class DashboardSummary(
    val totalIncomePaise: Long,
    val totalExpensePaise: Long,
    val currentBalancePaise: Long,
    val totalSavingsPaise: Long,
    val dedicatedSavingsPaise: Long,
    val cashBalancePaise: Long,
    val bankBalancePaise: Long,
    val cashIncomePaise: Long,
    val cashExpensePaise: Long,
    val bankIncomePaise: Long,
    val bankExpensePaise: Long,
    val totalPayablePaise: Long,
    val totalReceivablePaise: Long,
    val pendingPayableCount: Int,
    val pendingReceivableCount: Int,
    val activeNotesCount: Int,
    val activeRemindersCount: Int,
    val pendingTasksCount: Int,
    val todayTasksCount: Int,
    val overdueTasksCount: Int,
    val todayIncomePaise: Long,
    val todayExpensePaise: Long,
    val monthIncomePaise: Long,
    val monthExpensePaise: Long,
    val recentTransactions: List<FinanceTransaction>,
    val monthlyTrend: List<MonthlyChartPoint>
)

data class MonthlyReportSummary(
    val year: Int,
    val month: Int,
    val incomePaise: Long,
    val expensePaise: Long,
    val balancePaise: Long,
    val prevIncomePaise: Long,
    val prevExpensePaise: Long,
    val prevBalancePaise: Long,
    val expenseBreakdown: List<CategoryBreakdownItem>,
    val incomeBreakdown: List<CategoryBreakdownItem>,
    val monthTransactionsCount: Int
)

enum class HistoryTypeFilter(val label: String) {
    ALL("બધા"),
    INCOME("આવક"),
    EXPENSE("ખર્ચ"),
    TRANSFER("ટ્રાન્સફર")
}

enum class HistoryPaymentFilter(val label: String) {
    ALL("બધી રીત"),
    CASH("રોકડ (Cash)"),
    BANK_UPI("બેંક અને UPI"),
    OTHER("અન્ય")
}

data class HistoryFilterState(
    val searchQuery: String = "",
    val typeFilter: HistoryTypeFilter = HistoryTypeFilter.ALL,
    val paymentFilter: HistoryPaymentFilter = HistoryPaymentFilter.ALL,
    val selectedYear: Int? = null,
    val selectedMonth: Int? = null,
    val selectedDateKey: String? = null
)

data class FinanceHomeState(
    val transactions: List<FinanceTransaction> = emptyList(),
    val categories: List<FinanceCategory> = emptyList(),
    val savingsTargets: List<SavingsTarget> = emptyList(),
    val savingsEntries: List<SavingsEntry> = emptyList(),
    val debtEntries: List<DebtEntry> = emptyList(),
    val notes: List<NoteEntry> = emptyList(),
    val tasks: List<TaskEntry> = emptyList(),
    val dashboard: DashboardSummary = DashboardSummary(
        totalIncomePaise = 0L,
        totalExpensePaise = 0L,
        currentBalancePaise = 0L,
        totalSavingsPaise = 0L,
        dedicatedSavingsPaise = 0L,
        cashBalancePaise = 0L,
        bankBalancePaise = 0L,
        cashIncomePaise = 0L,
        cashExpensePaise = 0L,
        bankIncomePaise = 0L,
        bankExpensePaise = 0L,
        totalPayablePaise = 0L,
        totalReceivablePaise = 0L,
        pendingPayableCount = 0,
        pendingReceivableCount = 0,
        activeNotesCount = 0,
        activeRemindersCount = 0,
        pendingTasksCount = 0,
        todayTasksCount = 0,
        overdueTasksCount = 0,
        todayIncomePaise = 0L,
        todayExpensePaise = 0L,
        monthIncomePaise = 0L,
        monthExpensePaise = 0L,
        recentTransactions = emptyList(),
        monthlyTrend = emptyList()
    )
)

class FinanceViewModel(
    private val repository: FinanceRepository,
    private val currentUserId: String,
    private val sheetsSyncManager: GoogleSheetsSyncManager? = null,
    private val reminderScheduler: NoteReminderScheduler? = null
) : ViewModel() {

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarEvents = _snackbarEvents.asSharedFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _isSyncingSheet = MutableStateFlow(false)
    val isSyncingSheet: StateFlow<Boolean> = _isSyncingSheet.asStateFlow()

    val sheetSyncConfig: StateFlow<GoogleSheetSyncConfig> = (
        sheetsSyncManager?.observeConfig(currentUserId)
            ?: flow { emit(GoogleSheetSyncConfig()) }
        ).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = GoogleSheetSyncConfig()
    )

    private val initialYm = FinanceDateUtils.currentYearMonth()
    private val _reportYear = MutableStateFlow(initialYm.first)
    val reportYear: StateFlow<Int> = _reportYear.asStateFlow()

    private val _reportMonth = MutableStateFlow(initialYm.second)
    val reportMonth: StateFlow<Int> = _reportMonth.asStateFlow()

    private val _savingsYear = MutableStateFlow(initialYm.first)
    val savingsYear: StateFlow<Int> = _savingsYear.asStateFlow()

    private val _savingsMonth = MutableStateFlow(initialYm.second)
    val savingsMonth: StateFlow<Int> = _savingsMonth.asStateFlow()

    private val _historyFilter = MutableStateFlow(HistoryFilterState())
    val historyFilter: StateFlow<HistoryFilterState> = _historyFilter.asStateFlow()

    private val _retryTrigger = MutableStateFlow(0)
    private val _isSigningOut = MutableStateFlow(false)
    private var defaultCategoriesChecked = false

    private sealed interface StreamOutcome<out T> {
        data class Ready<T>(val data: T) : StreamOutcome<T>
        data class Failure(
            val streamName: String,
            val error: Throwable,
            val isPermissionDenied: Boolean
        ) : StreamOutcome<Nothing>
    }

    private class TransientPermissionException(
        val streamName: String,
        val originalError: Throwable
    ) : RuntimeException(originalError.message, originalError)

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<UiState<FinanceHomeState>> = combine(
        repository.observeUserMatches(currentUserId),
        _isSigningOut,
        _retryTrigger
    ) { matchesUser, isSigningOut, attempt ->
        Triple(matchesUser, isSigningOut, attempt)
    }.flatMapLatest { (matchesUser, isSigningOut, attempt) ->
        flow<UiState<FinanceHomeState>> {
            if (!matchesUser || isSigningOut) {
                emit(UiState.Loading)
                return@flow
            }
            emit(UiState.Loading)
            val tokenReady = repository.ensureValidAuthToken(forceRefresh = true)
            if (!repository.isUserAuthenticated(currentUserId) || _isSigningOut.value) {
                emit(UiState.Loading)
                return@flow
            }
            if (!tokenReady) {
                delay(TOKEN_RETRY_DELAY_MS)
                repository.ensureValidAuthToken(forceRefresh = true)
                if (!repository.isUserAuthenticated(currentUserId) || _isSigningOut.value) {
                    emit(UiState.Loading)
                    return@flow
                }
            }
            if (attempt > 0 || !defaultCategoriesChecked) {
                val seedResult = repository.ensureDefaultCategoriesSeeded(currentUserId)
                if (seedResult.isSuccess) {
                    defaultCategoriesChecked = true
                }
                if (!repository.isUserAuthenticated(currentUserId) || _isSigningOut.value) {
                    emit(UiState.Loading)
                    return@flow
                }
            }

            val coreStream = combine(
                repository.observeTransactions(currentUserId).wrapStreamOutcome("transactions"),
                repository.observeCategories(currentUserId).wrapStreamOutcome("categories"),
                repository.observeSavingsTargets(currentUserId).wrapStreamOutcome("savingsTargets")
            ) { txState, catState, targetState ->
                Triple(txState, catState, targetState)
            }
            val secondaryStream = combine(
                repository.observeSavingsEntries(currentUserId).wrapStreamOutcome("savingsEntries"),
                repository.observeDebtEntries(currentUserId).wrapStreamOutcome("debtEntries"),
                repository.observeNotes(currentUserId).wrapStreamOutcome("notes")
            ) { entryState, debtState, noteState ->
                Triple(entryState, debtState, noteState)
            }
            val tasksStream = repository.observeTasks(currentUserId).wrapStreamOutcome("tasks")

            val combinedStream = combine(coreStream, secondaryStream, tasksStream) { core, secondary, taskState ->
                val (txState, catState, targetState) = core
                val (entryState, debtState, noteState) = secondary
                val failure = listOf(txState, catState, targetState, entryState, debtState, noteState, taskState)
                    .filterIsInstance<StreamOutcome.Failure>()
                    .firstOrNull()
                if (failure != null) {
                    if (!repository.isUserAuthenticated(currentUserId) || _isSigningOut.value) {
                        UiState.Loading
                    } else if (failure.isPermissionDenied) {
                        throw TransientPermissionException(failure.streamName, failure.error)
                    } else {
                        UiState.Error("[${failure.streamName}] ${failure.error.message ?: "ડેટા લોડ કરવામાં ભૂલ આવી"}")
                    }
                } else if (
                    txState is StreamOutcome.Ready &&
                    catState is StreamOutcome.Ready &&
                    targetState is StreamOutcome.Ready &&
                    entryState is StreamOutcome.Ready &&
                    debtState is StreamOutcome.Ready &&
                    noteState is StreamOutcome.Ready &&
                    taskState is StreamOutcome.Ready
                ) {
                    val transactions = txState.data
                    val categories = catState.data
                    val targets = targetState.data
                    val entries = entryState.data
                    val debts = debtState.data
                    val notes = noteState.data
                    val tasks = taskState.data
                    reminderScheduler?.syncAllReminders(notes)
                    reminderScheduler?.syncAllTaskReminders(tasks)
                    UiState.Success(
                        FinanceHomeState(
                            transactions = transactions,
                            categories = categories,
                            savingsTargets = targets,
                            savingsEntries = entries,
                            debtEntries = debts,
                            notes = notes,
                            tasks = tasks,
                            dashboard = buildDashboardSummary(transactions, entries, debts, notes, tasks)
                        )
                    )
                } else {
                    UiState.Loading
                }
            }
            emitAll(combinedStream)
        }.retryWhen { cause, retryAttempt ->
            if (cause is TransientPermissionException &&
                !_isSigningOut.value &&
                repository.isUserAuthenticated(currentUserId) &&
                retryAttempt < MAX_PERMISSION_RETRIES
            ) {
                Log.w(
                    TAG,
                    "Transient PERMISSION_DENIED on ${cause.streamName} (retry ${retryAttempt + 1}); refreshing ID token"
                )
                delay(if (retryAttempt == 0L) FIRST_PERMISSION_RETRY_MS else SECOND_PERMISSION_RETRY_MS)
                if (_isSigningOut.value || !repository.isUserAuthenticated(currentUserId)) {
                    return@retryWhen false
                }
                repository.ensureValidAuthToken(forceRefresh = true)
                !_isSigningOut.value && repository.isUserAuthenticated(currentUserId)
            } else {
                false
            }
        }.catch { cause ->
            if (cause is CancellationException) throw cause
            if (_isSigningOut.value || !repository.isUserAuthenticated(currentUserId)) {
                emit(UiState.Loading)
            } else {
                val rootError = (cause as? TransientPermissionException)?.originalError ?: cause
                val streamLabel = (cause as? TransientPermissionException)?.streamName ?: "firestore"
                Log.w(TAG, "Error observing $streamLabel", rootError)
                emit(UiState.Error("[$streamLabel] ${rootError.message ?: "ડેટા લોડ કરવામાં ભૂલ આવી"}"))
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = UiState.Loading
    )

    fun prepareForSignOut() {
        _isSigningOut.value = true
    }

    fun resumeSession() {
        val wasSigningOut = _isSigningOut.value
        _isSigningOut.value = false
        if ((wasSigningOut || uiState.value is UiState.Error) && repository.isUserAuthenticated(currentUserId)) {
            defaultCategoriesChecked = false
            _retryTrigger.value += 1
        }
        flushOfflineSheetQueue()
    }

    fun retry() {
        _isSigningOut.value = false
        defaultCategoriesChecked = false
        _retryTrigger.value += 1
        flushOfflineSheetQueue()
    }

    fun flushOfflineSheetQueue(emitMessageWhenEmpty: Boolean = false) {
        val manager = sheetsSyncManager ?: return
        if (_isSigningOut.value) return
        viewModelScope.launch {
            val res = manager.flushPendingQueue(currentUserId)
            res.onSuccess { sentCount ->
                if (sentCount > 0) {
                    _snackbarEvents.emit("ઓફલાઇન સાચવેલી $sentCount એન્ટ્રી Google Sheet માં મોકલાઈ ગઈ!")
                } else if (emitMessageWhenEmpty) {
                    _snackbarEvents.emit("બધી એન્ટ્રી પહેલેથી Google Sheet માં મોકલાઈ ગઈ છે!")
                }
            }
        }
    }

    private fun <T> Flow<T>.wrapStreamOutcome(streamName: String): Flow<StreamOutcome<T>> =
        map<T, StreamOutcome<T>> { StreamOutcome.Ready(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                val isPermissionDenied = firestoreError?.code == FirebaseFirestoreException.Code.PERMISSION_DENIED
                if (!_isSigningOut.value && repository.isUserAuthenticated(currentUserId)) {
                    Log.w(TAG, "Error observing $streamName (permissionDenied=$isPermissionDenied)", rootError)
                }
                emit(StreamOutcome.Failure(streamName, rootError, isPermissionDenied))
            }

    private fun buildDashboardSummary(
        transactions: List<FinanceTransaction>,
        savingsEntries: List<SavingsEntry>,
        debtEntries: List<DebtEntry>,
        notes: List<NoteEntry>,
        tasks: List<TaskEntry>
    ): DashboardSummary {
        var totalIncome = 0L
        var totalExpense = 0L
        var todayIncome = 0L
        var todayExpense = 0L
        var monthIncome = 0L
        var monthExpense = 0L
        var cashIncome = 0L
        var cashExpense = 0L
        var bankIncome = 0L
        var bankExpense = 0L
        var cashTransferNet = 0L
        var bankTransferNet = 0L

        val todayKey = FinanceDateUtils.todayDateKey()
        val (curYear, curMonth) = FinanceDateUtils.currentYearMonth()
        val currentYmPrefix = FinanceDateUtils.toYearMonthKey(curYear, curMonth)

        transactions.forEach { tx ->
            when (tx.parsedType) {
                TransactionType.INCOME -> {
                    totalIncome += tx.amountPaise
                    if (tx.dateKey == todayKey) todayIncome += tx.amountPaise
                    if (tx.dateKey.startsWith(currentYmPrefix)) monthIncome += tx.amountPaise
                    when (tx.parsedPaymentMode) {
                        PaymentMode.CASH -> cashIncome += tx.amountPaise
                        PaymentMode.UPI, PaymentMode.BANK_TRANSFER -> bankIncome += tx.amountPaise
                        PaymentMode.OTHER -> Unit
                    }
                }
                TransactionType.EXPENSE -> {
                    totalExpense += tx.amountPaise
                    if (tx.dateKey == todayKey) todayExpense += tx.amountPaise
                    if (tx.dateKey.startsWith(currentYmPrefix)) monthExpense += tx.amountPaise
                    when (tx.parsedPaymentMode) {
                        PaymentMode.CASH -> cashExpense += tx.amountPaise
                        PaymentMode.UPI, PaymentMode.BANK_TRANSFER -> bankExpense += tx.amountPaise
                        PaymentMode.OTHER -> Unit
                    }
                }
                TransactionType.TRANSFER -> {
                    if (tx.categoryId == com.example.model.TransferDirections.BANK_TO_CASH_ID) {
                        cashTransferNet += tx.amountPaise
                        bankTransferNet -= tx.amountPaise
                    } else {
                        cashTransferNet -= tx.amountPaise
                        bankTransferNet += tx.amountPaise
                    }
                }
            }
        }

        val currentBalance = totalIncome - totalExpense
        val cashBalance = (cashIncome - cashExpense) + cashTransferNet
        val bankBalance = (bankIncome - bankExpense) + bankTransferNet
        val dedicatedSavings = savingsEntries.sumOf { it.amountPaise }
        val totalSavings = if (dedicatedSavings > 0L) dedicatedSavings else maxOf(0L, currentBalance)

        val recentMonths = FinanceDateUtils.recentMonthsList(6)
        val trend = recentMonths.map { (y, m) ->
            val ymPrefix = FinanceDateUtils.toYearMonthKey(y, m)
            var mInc = 0L
            var mExp = 0L
            transactions.forEach { tx ->
                if (tx.dateKey.startsWith(ymPrefix)) {
                    when (tx.parsedType) {
                        TransactionType.INCOME -> mInc += tx.amountPaise
                        TransactionType.EXPENSE -> mExp += tx.amountPaise
                        TransactionType.TRANSFER -> Unit
                    }
                }
            }
            MonthlyChartPoint(
                year = y,
                month = m,
                label = FinanceDateUtils.shortGujaratiMonthName(m),
                incomePaise = mInc,
                expensePaise = mExp
            )
        }

        var totalPayable = 0L
        var totalReceivable = 0L
        var pendingPayableCount = 0
        var pendingReceivableCount = 0
        debtEntries.forEach { debt ->
            val remaining = debt.remainingPaise
            if (remaining > 0L && debt.parsedStatus == DebtStatus.PENDING) {
                when (debt.parsedType) {
                    DebtType.PAYABLE -> {
                        totalPayable += remaining
                        pendingPayableCount++
                    }
                    DebtType.RECEIVABLE -> {
                        totalReceivable += remaining
                        pendingReceivableCount++
                    }
                }
            }
        }

        val activeNotesCount = notes.count { !it.completed }
        val nowMillis = System.currentTimeMillis()
        val activeRemindersCount = notes.count {
            !it.completed && it.reminderEnabled && it.reminderAtMillis >= nowMillis
        }
        val pendingTasksCount = tasks.count { !it.completed }
        val todayTasksCount = tasks.count { !it.completed && it.dueDateKey == todayKey }
        val overdueTasksCount = tasks.count { !it.completed && it.dueAtMillis in 1 until nowMillis }

        return DashboardSummary(
            totalIncomePaise = totalIncome,
            totalExpensePaise = totalExpense,
            currentBalancePaise = currentBalance,
            totalSavingsPaise = totalSavings,
            dedicatedSavingsPaise = dedicatedSavings,
            cashBalancePaise = cashBalance,
            bankBalancePaise = bankBalance,
            cashIncomePaise = cashIncome,
            cashExpensePaise = cashExpense,
            bankIncomePaise = bankIncome,
            bankExpensePaise = bankExpense,
            totalPayablePaise = totalPayable,
            totalReceivablePaise = totalReceivable,
            pendingPayableCount = pendingPayableCount,
            pendingReceivableCount = pendingReceivableCount,
            activeNotesCount = activeNotesCount,
            activeRemindersCount = activeRemindersCount,
            pendingTasksCount = pendingTasksCount,
            todayTasksCount = todayTasksCount,
            overdueTasksCount = overdueTasksCount,
            todayIncomePaise = todayIncome,
            todayExpensePaise = todayExpense,
            monthIncomePaise = monthIncome,
            monthExpensePaise = monthExpense,
            recentTransactions = transactions.take(6),
            monthlyTrend = trend
        )
    }

    fun buildMonthlyReport(
        transactions: List<FinanceTransaction>,
        categories: List<FinanceCategory>,
        year: Int,
        month: Int
    ): MonthlyReportSummary {
        val ymPrefix = FinanceDateUtils.toYearMonthKey(year, month)
        val (prevYear, prevMonth) = FinanceDateUtils.previousMonth(year, month)
        val prevYmPrefix = FinanceDateUtils.toYearMonthKey(prevYear, prevMonth)

        var income = 0L
        var expense = 0L
        var prevIncome = 0L
        var prevExpense = 0L
        val monthTxs = mutableListOf<FinanceTransaction>()

        transactions.forEach { tx ->
            if (tx.dateKey.startsWith(ymPrefix)) {
                monthTxs.add(tx)
                when (tx.parsedType) {
                    TransactionType.INCOME -> income += tx.amountPaise
                    TransactionType.EXPENSE -> expense += tx.amountPaise
                    TransactionType.TRANSFER -> Unit
                }
            } else if (tx.dateKey.startsWith(prevYmPrefix)) {
                when (tx.parsedType) {
                    TransactionType.INCOME -> prevIncome += tx.amountPaise
                    TransactionType.EXPENSE -> prevExpense += tx.amountPaise
                    TransactionType.TRANSFER -> Unit
                }
            }
        }

        val expenseBreakdown = computeCategoryBreakdown(
            transactions = monthTxs.filter { it.parsedType == TransactionType.EXPENSE },
            categories = categories,
            totalPaise = expense
        )
        val incomeBreakdown = computeCategoryBreakdown(
            transactions = monthTxs.filter { it.parsedType == TransactionType.INCOME },
            categories = categories,
            totalPaise = income
        )

        return MonthlyReportSummary(
            year = year,
            month = month,
            incomePaise = income,
            expensePaise = expense,
            balancePaise = income - expense,
            prevIncomePaise = prevIncome,
            prevExpensePaise = prevExpense,
            prevBalancePaise = prevIncome - prevExpense,
            expenseBreakdown = expenseBreakdown,
            incomeBreakdown = incomeBreakdown,
            monthTransactionsCount = monthTxs.size
        )
    }

    fun computeCategoryBreakdown(
        transactions: List<FinanceTransaction>,
        categories: List<FinanceCategory>,
        totalPaise: Long = transactions.sumOf { it.amountPaise }
    ): List<CategoryBreakdownItem> {
        val categoryMap = categories.associateBy { it.id }
        return transactions
            .groupBy { it.categoryId }
            .map { (catId, list) ->
                val sum = list.sumOf { it.amountPaise }
                val cat = categoryMap[catId]
                val pct = if (totalPaise > 0L) (sum.toFloat() / totalPaise.toFloat()) * 100f else 0f
                CategoryBreakdownItem(
                    categoryId = catId,
                    categoryName = cat?.name ?: list.firstOrNull()?.categoryName ?: "અન્ય",
                    iconKey = cat?.iconKey ?: "other",
                    colorHex = cat?.colorHex ?: 0xFF64748BL,
                    totalPaise = sum,
                    percentage = pct,
                    transactionCount = list.size
                )
            }
            .sortedByDescending { it.totalPaise }
    }

    fun filterTransactions(
        transactions: List<FinanceTransaction>,
        filter: HistoryFilterState
    ): List<FinanceTransaction> {
        val query = filter.searchQuery.trim().lowercase()
        return transactions.filter { tx ->
            val matchesType = when (filter.typeFilter) {
                HistoryTypeFilter.ALL -> true
                HistoryTypeFilter.INCOME -> tx.parsedType == TransactionType.INCOME
                HistoryTypeFilter.EXPENSE -> tx.parsedType == TransactionType.EXPENSE
                HistoryTypeFilter.TRANSFER -> tx.parsedType == TransactionType.TRANSFER
            }
            val matchesPayment = when (filter.paymentFilter) {
                HistoryPaymentFilter.ALL -> true
                HistoryPaymentFilter.CASH ->
                    tx.parsedPaymentMode == PaymentMode.CASH || tx.parsedType == TransactionType.TRANSFER
                HistoryPaymentFilter.BANK_UPI ->
                    tx.parsedPaymentMode == PaymentMode.UPI ||
                        tx.parsedPaymentMode == PaymentMode.BANK_TRANSFER ||
                        tx.parsedType == TransactionType.TRANSFER
                HistoryPaymentFilter.OTHER ->
                    tx.parsedPaymentMode == PaymentMode.OTHER && tx.parsedType != TransactionType.TRANSFER
            }
            val matchesDate = when {
                !filter.selectedDateKey.isNullOrBlank() -> tx.dateKey == filter.selectedDateKey
                filter.selectedYear != null && filter.selectedMonth != null -> {
                    tx.dateKey.startsWith(
                        FinanceDateUtils.toYearMonthKey(filter.selectedYear, filter.selectedMonth)
                    )
                }
                filter.selectedYear != null -> tx.dateKey.startsWith("${filter.selectedYear}-")
                else -> true
            }
            val matchesSearch = if (query.isEmpty()) {
                true
            } else {
                tx.categoryName.lowercase().contains(query) ||
                    tx.remark.lowercase().contains(query) ||
                    tx.transactionCode.lowercase().contains(query) ||
                    tx.parsedPaymentMode.gujaratiLabel.lowercase().contains(query) ||
                    (tx.amountPaise / 100).toString().contains(query)
            }
            matchesType && matchesPayment && matchesDate && matchesSearch
        }.sortedByDescending { it.timestampMillis }
    }

    fun setReportMonthYear(year: Int, month: Int) {
        _reportYear.value = year
        _reportMonth.value = month
    }

    fun setSavingsMonthYear(year: Int, month: Int) {
        _savingsYear.value = year
        _savingsMonth.value = month
    }

    fun updateHistorySearch(query: String) {
        _historyFilter.value = _historyFilter.value.copy(searchQuery = query)
    }

    fun updateHistoryTypeFilter(typeFilter: HistoryTypeFilter) {
        _historyFilter.value = _historyFilter.value.copy(typeFilter = typeFilter)
    }

    fun updateHistoryPaymentFilter(paymentFilter: HistoryPaymentFilter) {
        _historyFilter.value = _historyFilter.value.copy(paymentFilter = paymentFilter)
    }

    fun updateHistoryDateFilter(year: Int?, month: Int?, dateKey: String?) {
        _historyFilter.value = _historyFilter.value.copy(
            selectedYear = year,
            selectedMonth = month,
            selectedDateKey = dateKey
        )
    }

    fun clearHistoryFilters() {
        _historyFilter.value = HistoryFilterState()
    }

    fun saveTransaction(
        editingId: String?,
        transactionCode: String,
        type: TransactionType,
        amountPaise: Long,
        category: FinanceCategory,
        paymentMode: PaymentMode,
        dateKey: String,
        timeText: String,
        remark: String,
        linkedDebtEntry: DebtEntry? = null,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val tsMillis = FinanceDateUtils.combineDateAndTimeMillis(dateKey, timeText)
            val existingCode = if (!editingId.isNullOrBlank()) {
                (uiState.value as? UiState.Success)?.data?.transactions
                    ?.firstOrNull { it.id == editingId }?.transactionCode
                    ?: transactionCode
            } else {
                transactionCode
            }
            val savedId: String?
            val result: Result<Unit> = if (editingId.isNullOrBlank()) {
                val addRes = repository.addTransaction(
                    transactionCode = transactionCode,
                    type = type,
                    amountPaise = amountPaise,
                    categoryId = category.id,
                    categoryName = category.name,
                    paymentMode = paymentMode,
                    dateKey = dateKey,
                    timeText = timeText,
                    timestampMillis = tsMillis,
                    remark = remark
                )
                savedId = addRes.getOrNull()
                addRes.map { }
            } else {
                savedId = editingId
                repository.updateTransaction(
                    transactionId = editingId,
                    type = type,
                    amountPaise = amountPaise,
                    categoryId = category.id,
                    categoryName = category.name,
                    paymentMode = paymentMode,
                    dateKey = dateKey,
                    timeText = timeText,
                    timestampMillis = tsMillis,
                    remark = remark
                )
            }

            var debtUpdateMessage: String? = null
            if (result.isSuccess && editingId.isNullOrBlank() && linkedDebtEntry != null) {
                val newPaid = (linkedDebtEntry.paidPaise + amountPaise)
                    .coerceIn(0L, linkedDebtEntry.amountPaise)
                val debtRes = repository.recordDebtPayment(
                    entryId = linkedDebtEntry.id,
                    newPaidPaise = newPaid,
                    totalAmountPaise = linkedDebtEntry.amountPaise
                )
                debtRes.onSuccess {
                    val remaining = (linkedDebtEntry.amountPaise - newPaid).coerceAtLeast(0L)
                    val kindLabel = if (linkedDebtEntry.parsedType == DebtType.PAYABLE) "દેવું" else "લેણું"
                    debtUpdateMessage = if (remaining == 0L) {
                        "${type.gujaratiLabel} નોંધાઈ અને ${linkedDebtEntry.personName} નું $kindLabel પૂરું ચૂકતે થયું!"
                    } else {
                        "${type.gujaratiLabel} નોંધાઈ! ${linkedDebtEntry.personName} ની નવી બાકી: ${IndianCurrencyFormatter.formatPaise(remaining)}"
                    }
                    val newStatus = if (newPaid >= linkedDebtEntry.amountPaise) {
                        DebtStatus.SETTLED.name
                    } else {
                        DebtStatus.PENDING.name
                    }
                    val updatedDebt = linkedDebtEntry.copy(paidPaise = newPaid, status = newStatus)
                    sheetsSyncManager?.let { manager ->
                        viewModelScope.launch {
                            manager.syncDebtIfEnabled(currentUserId, updatedDebt)
                        }
                    }
                }.onFailure { err ->
                    debtUpdateMessage = "${type.gujaratiLabel} નોંધાઈ, પણ ${err.localizedMessage ?: "બાકી રકમ અપડેટ થઈ શકી નહીં."}"
                }
            }

            _isSaving.value = false
            result.onSuccess {
                _snackbarEvents.emit(
                    debtUpdateMessage ?: if (editingId.isNullOrBlank()) {
                        "${type.gujaratiLabel} સફળતાપૂર્વક ઉમેરાઈ!"
                    } else {
                        "${type.gujaratiLabel} સફળતાપૂર્વક અપડેટ થઈ!"
                    }
                )
                onComplete()
                if (!savedId.isNullOrBlank()) {
                    val syncedTx = FinanceTransaction(
                        id = savedId,
                        userId = currentUserId,
                        transactionCode = existingCode.trim(),
                        type = type.name,
                        amountPaise = amountPaise,
                        categoryId = category.id,
                        categoryName = category.name.trim(),
                        paymentMode = paymentMode.name,
                        dateKey = dateKey,
                        timeText = timeText,
                        timestampMillis = tsMillis,
                        remark = remark.trim()
                    )
                    syncTransactionInBackground(syncedTx)
                }
            }.onFailure { err ->
                _snackbarEvents.emit(err.localizedMessage ?: "વ્યવહાર સાચવવામાં ભૂલ આવી")
            }
        }
    }

    fun deleteTransaction(transactionId: String) {
        viewModelScope.launch {
            val result = repository.deleteTransaction(transactionId)
            result.onSuccess {
                _snackbarEvents.emit("વ્યવહાર કાઢી નાખવામાં આવ્યો")
                sheetsSyncManager?.let { manager ->
                    viewModelScope.launch {
                        manager.deleteTransactionIfEnabled(currentUserId, transactionId)
                    }
                }
            }.onFailure { err ->
                _snackbarEvents.emit(err.localizedMessage ?: "વ્યવહાર કાઢી નાખવામાં ભૂલ આવી")
            }
        }
    }

    fun saveCategory(
        editingId: String?,
        name: String,
        type: TransactionType,
        iconKey: String,
        colorHex: Long,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = if (editingId.isNullOrBlank()) {
                repository.addCategory(name, type, iconKey, colorHex)
            } else {
                repository.updateCategory(editingId, name, type, iconKey, colorHex)
            }
            _isSaving.value = false
            result.onSuccess {
                _snackbarEvents.emit(
                    if (editingId.isNullOrBlank()) "નવી કેટેગરી ઉમેરાઈ!"
                    else "કેટેગરી અપડેટ થઈ!"
                )
                onComplete()
            }.onFailure { err ->
                _snackbarEvents.emit(err.localizedMessage ?: "કેટેગરી સાચવવામાં ભૂલ આવી")
            }
        }
    }

    fun deleteCategory(categoryId: String) {
        viewModelScope.launch {
            val result = repository.deleteCategory(categoryId)
            result.onSuccess {
                _snackbarEvents.emit("કેટેગરી કાઢી નાખવામાં આવી")
            }.onFailure { err ->
                _snackbarEvents.emit(err.localizedMessage ?: "કેટેગરી કાઢી નાખવામાં ભૂલ આવી")
            }
        }
    }

    fun saveMonthlySavingsTarget(
        year: Int,
        month: Int,
        targetAmountPaise: Long,
        note: String,
        existsAlready: Boolean,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val ym = FinanceDateUtils.toYearMonthKey(year, month)
            val result = repository.setMonthlySavingsTarget(ym, targetAmountPaise, note, existsAlready)
            _isSaving.value = false
            result.onSuccess {
                _snackbarEvents.emit("માસિક બચત લક્ષ્ય સાચવ્યું!")
                onComplete()
            }.onFailure { err ->
                _snackbarEvents.emit(err.localizedMessage ?: "લક્ષ્ય સાચવવામાં ભૂલ આવી")
            }
        }
    }

    fun addSavingsEntry(
        title: String,
        amountPaise: Long,
        dateKey: String,
        note: String,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val tsMillis = FinanceDateUtils.combineDateAndTimeMillis(
                dateKey,
                FinanceDateUtils.currentTimeText()
            )
            val result = repository.addSavingsEntry(title, amountPaise, dateKey, tsMillis, note)
            _isSaving.value = false
            result.onSuccess { newId ->
                _snackbarEvents.emit("બચત રકમ જમા થઈ!")
                onComplete()
                sheetsSyncManager?.let { manager ->
                    viewModelScope.launch {
                        val synced = SavingsEntry(
                            id = newId,
                            userId = currentUserId,
                            title = title.trim(),
                            amountPaise = amountPaise,
                            dateKey = dateKey,
                            timestampMillis = tsMillis,
                            note = note.trim()
                        )
                        val syncRes = manager.syncSavingsIfEnabled(currentUserId, synced)
                        syncRes.onFailure {
                            _snackbarEvents.emit("બચત સેવ થઈ, પણ Google Sheet સિંક થઈ શકી નહીં")
                        }
                    }
                }
            }.onFailure { err ->
                _snackbarEvents.emit(err.localizedMessage ?: "બચત સાચવવામાં ભૂલ આવી")
            }
        }
    }

    fun deleteSavingsEntry(entryId: String) {
        viewModelScope.launch {
            val result = repository.deleteSavingsEntry(entryId)
            result.onSuccess {
                _snackbarEvents.emit("બચત એન્ટ્રી કાઢી નાખી")
                sheetsSyncManager?.let { manager ->
                    viewModelScope.launch {
                        manager.deleteSavingsIfEnabled(currentUserId, entryId)
                    }
                }
            }.onFailure { err ->
                _snackbarEvents.emit(err.localizedMessage ?: "બચત કાઢી નાખવામાં ભૂલ આવી")
            }
        }
    }

    fun saveDebtEntry(
        editingId: String?,
        type: DebtType,
        personName: String,
        amountPaise: Long,
        paidPaise: Long,
        dateKey: String,
        dueDateKey: String,
        note: String,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val tsMillis = FinanceDateUtils.combineDateAndTimeMillis(
                dateKey,
                FinanceDateUtils.currentTimeText()
            )
            val savedId: String?
            val result: Result<Unit> = if (editingId.isNullOrBlank()) {
                val addRes = repository.addDebtEntry(
                    type = type,
                    personName = personName,
                    amountPaise = amountPaise,
                    paidPaise = paidPaise,
                    dateKey = dateKey,
                    dueDateKey = dueDateKey,
                    timestampMillis = tsMillis,
                    note = note
                )
                savedId = addRes.getOrNull()
                addRes.map { }
            } else {
                savedId = editingId
                repository.updateDebtEntry(
                    entryId = editingId,
                    type = type,
                    personName = personName,
                    amountPaise = amountPaise,
                    paidPaise = paidPaise,
                    dateKey = dateKey,
                    dueDateKey = dueDateKey,
                    timestampMillis = tsMillis,
                    note = note
                )
            }
            _isSaving.value = false
            result.onSuccess {
                _snackbarEvents.emit(
                    if (editingId.isNullOrBlank()) "${type.shortLabel} એન્ટ્રી ઉમેરાઈ!"
                    else "${type.shortLabel} એન્ટ્રી અપડેટ થઈ!"
                )
                onComplete()
                if (!savedId.isNullOrBlank()) {
                    val status = if (paidPaise >= amountPaise) DebtStatus.SETTLED else DebtStatus.PENDING
                    val syncedDebt = DebtEntry(
                        id = savedId,
                        userId = currentUserId,
                        type = type.name,
                        personName = personName.trim(),
                        amountPaise = amountPaise,
                        paidPaise = paidPaise,
                        status = status.name,
                        dateKey = dateKey,
                        dueDateKey = dueDateKey.trim(),
                        timestampMillis = tsMillis,
                        note = note.trim()
                    )
                    sheetsSyncManager?.let { manager ->
                        viewModelScope.launch {
                            val syncRes = manager.syncDebtIfEnabled(currentUserId, syncedDebt)
                            syncRes.onFailure {
                                _snackbarEvents.emit("એન્ટ્રી સેવ થઈ, પણ Google Sheet સિંક થઈ શકી નહીં")
                            }
                        }
                    }
                }
            }.onFailure { err ->
                _snackbarEvents.emit(err.localizedMessage ?: "દેવું-લેણું સાચવવામાં ભૂલ આવી")
            }
        }
    }

    fun recordDebtPayment(
        entry: DebtEntry,
        addedPaymentPaise: Long,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val newPaid = (entry.paidPaise + addedPaymentPaise).coerceIn(0L, entry.amountPaise)
            val result = repository.recordDebtPayment(
                entryId = entry.id,
                newPaidPaise = newPaid,
                totalAmountPaise = entry.amountPaise
            )
            _isSaving.value = false
            result.onSuccess {
                val msg = if (newPaid >= entry.amountPaise) {
                    "${entry.personName} નો હિસાબ પૂરો ચૂકતે થયો!"
                } else {
                    "ચુકવણી નોંધાઈ! બાકી રકમ અપડેટ થઈ."
                }
                _snackbarEvents.emit(msg)
                onComplete()
                val newStatus = if (newPaid >= entry.amountPaise) DebtStatus.SETTLED.name else DebtStatus.PENDING.name
                val updatedDebt = entry.copy(paidPaise = newPaid, status = newStatus)
                sheetsSyncManager?.let { manager ->
                    viewModelScope.launch {
                        manager.syncDebtIfEnabled(currentUserId, updatedDebt)
                    }
                }
            }.onFailure { err ->
                _snackbarEvents.emit(err.localizedMessage ?: "ચુકવણી નોંધવામાં ભૂલ આવી")
            }
        }
    }

    fun markDebtSettled(entry: DebtEntry) {
        recordDebtPayment(entry, entry.remainingPaise)
    }

    fun deleteDebtEntry(entryId: String) {
        viewModelScope.launch {
            val result = repository.deleteDebtEntry(entryId)
            result.onSuccess {
                _snackbarEvents.emit("દેવું-લેણું એન્ટ્રી કાઢી નાખી")
                sheetsSyncManager?.let { manager ->
                    viewModelScope.launch {
                        manager.deleteDebtIfEnabled(currentUserId, entryId)
                    }
                }
            }.onFailure { err ->
                _snackbarEvents.emit(err.localizedMessage ?: "એન્ટ્રી કાઢી નાખવામાં ભૂલ આવી")
            }
        }
    }

    fun saveAndTestGoogleSheet(
        webhookUrl: String,
        autoSyncEnabled: Boolean,
        onComplete: () -> Unit = {}
    ) {
        val manager = sheetsSyncManager ?: return
        viewModelScope.launch {
            _isSyncingSheet.value = true
            val saveRes = manager.saveConfig(currentUserId, webhookUrl, autoSyncEnabled)
            if (saveRes.isFailure) {
                _isSyncingSheet.value = false
                _snackbarEvents.emit(
                    saveRes.exceptionOrNull()?.localizedMessage ?: "માન્ય લિંક દાખલ કરો"
                )
                return@launch
            }
            val testRes = manager.testConnection(webhookUrl)
            _isSyncingSheet.value = false
            testRes.onSuccess { msg ->
                _snackbarEvents.emit(msg)
                flushOfflineSheetQueue()
                onComplete()
            }.onFailure { err ->
                _snackbarEvents.emit(
                    "લિંક સેવ થઈ, પણ ટેસ્ટ નિષ્ફળ: ${err.localizedMessage ?: "લિંક/પરવાનગી તપાસો"}"
                )
            }
        }
    }

    fun syncAllToGoogleSheet(webhookUrlOverride: String? = null) {
        val manager = sheetsSyncManager ?: return
        val data = (uiState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            _isSyncingSheet.value = true
            if (!webhookUrlOverride.isNullOrBlank()) {
                val saveRes = manager.saveConfig(
                    userId = currentUserId,
                    webhookUrl = webhookUrlOverride,
                    autoSyncEnabled = sheetSyncConfig.value.autoSyncEnabled
                )
                if (saveRes.isFailure) {
                    _isSyncingSheet.value = false
                    _snackbarEvents.emit(
                        saveRes.exceptionOrNull()?.localizedMessage ?: "માન્ય લિંક દાખલ કરો"
                    )
                    return@launch
                }
            }
            val result = manager.syncAll(
                userId = currentUserId,
                webhookUrlOverride = webhookUrlOverride,
                transactions = data.transactions,
                debts = data.debtEntries,
                savings = data.savingsEntries,
                notes = data.notes,
                tasks = data.tasks
            )
            _isSyncingSheet.value = false
            result.onSuccess { summary ->
                _snackbarEvents.emit(summary)
            }.onFailure { err ->
                _snackbarEvents.emit(err.localizedMessage ?: "Google Sheet સિંક નિષ્ફળ ગયું")
            }
        }
    }

    suspend fun syncAllBeforeSignOut(): Boolean {
        val manager = sheetsSyncManager ?: return false
        val data = (uiState.value as? UiState.Success)?.data ?: return false
        val config = manager.getConfig(currentUserId)
        if (!config.isConfigured || !config.autoSyncEnabled) {
            return false
        }
        _isSyncingSheet.value = true
        return try {
            val result = withTimeoutOrNull(LOGOUT_SYNC_TIMEOUT_MS) {
                manager.syncAll(
                    userId = currentUserId,
                    transactions = data.transactions,
                    debts = data.debtEntries,
                    savings = data.savingsEntries,
                    notes = data.notes,
                    tasks = data.tasks
                )
            }
            result?.isSuccess == true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Auto-sync before sign-out failed", e)
            false
        } finally {
            _isSyncingSheet.value = false
        }
    }

    fun saveNote(
        editingId: String?,
        title: String,
        content: String,
        pinned: Boolean,
        completed: Boolean,
        reminderEnabled: Boolean,
        reminderDateKey: String,
        reminderTimeText: String,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val nowMillis = System.currentTimeMillis()
            val cleanDate = if (reminderEnabled) reminderDateKey else ""
            val cleanTime = if (reminderEnabled) reminderTimeText else ""
            val reminderAtMillis = if (reminderEnabled && cleanDate.isNotBlank() && cleanTime.isNotBlank()) {
                FinanceDateUtils.combineDateAndTimeMillis(cleanDate, cleanTime)
            } else {
                0L
            }
            val savedId: String?
            val result: Result<Unit> = if (editingId.isNullOrBlank()) {
                val addRes = repository.addNote(
                    title = title,
                    content = content,
                    pinned = pinned,
                    completed = completed,
                    reminderEnabled = reminderEnabled,
                    reminderAtMillis = reminderAtMillis,
                    reminderDateKey = cleanDate,
                    reminderTimeText = cleanTime,
                    updatedMillis = nowMillis
                )
                savedId = addRes.getOrNull()
                addRes.map { }
            } else {
                savedId = editingId
                repository.updateNote(
                    noteId = editingId,
                    title = title,
                    content = content,
                    pinned = pinned,
                    completed = completed,
                    reminderEnabled = reminderEnabled,
                    reminderAtMillis = reminderAtMillis,
                    reminderDateKey = cleanDate,
                    reminderTimeText = cleanTime,
                    updatedMillis = nowMillis
                )
            }
            _isSaving.value = false
            result.onSuccess {
                _snackbarEvents.emit(
                    when {
                        editingId.isNullOrBlank() && reminderEnabled -> "નોંધ અને રિમાઇન્ડર સેવ થઈ!"
                        editingId.isNullOrBlank() -> "નોંધ સફળતાપૂર્વક ઉમેરાઈ!"
                        else -> "નોંધ સફળતાપૂર્વક અપડેટ થઈ!"
                    }
                )
                onComplete()
                if (!savedId.isNullOrBlank()) {
                    val note = NoteEntry(
                        id = savedId,
                        userId = currentUserId,
                        title = title.trim(),
                        content = content.trim(),
                        pinned = pinned,
                        completed = completed,
                        reminderEnabled = reminderEnabled,
                        reminderAtMillis = reminderAtMillis,
                        reminderDateKey = cleanDate,
                        reminderTimeText = cleanTime,
                        updatedMillis = nowMillis
                    )
                    reminderScheduler?.scheduleOrCancel(note)
                    sheetsSyncManager?.let { manager ->
                        viewModelScope.launch {
                            manager.syncNoteIfEnabled(currentUserId, note)
                        }
                    }
                }
            }.onFailure { err ->
                _snackbarEvents.emit(err.localizedMessage ?: "નોંધ સાચવવામાં ભૂલ આવી")
            }
        }
    }

    fun toggleNoteCompleted(note: NoteEntry) {
        val nextCompleted = !note.completed
        saveNote(
            editingId = note.id,
            title = note.title,
            content = note.content,
            pinned = note.pinned,
            completed = nextCompleted,
            reminderEnabled = note.reminderEnabled,
            reminderDateKey = note.reminderDateKey,
            reminderTimeText = note.reminderTimeText
        )
    }

    fun toggleNotePinned(note: NoteEntry) {
        saveNote(
            editingId = note.id,
            title = note.title,
            content = note.content,
            pinned = !note.pinned,
            completed = note.completed,
            reminderEnabled = note.reminderEnabled,
            reminderDateKey = note.reminderDateKey,
            reminderTimeText = note.reminderTimeText
        )
    }

    fun deleteNote(noteId: String) {
        viewModelScope.launch {
            val result = repository.deleteNote(noteId)
            result.onSuccess {
                reminderScheduler?.cancelReminder(noteId)
                _snackbarEvents.emit("નોંધ કાઢી નાખી")
                sheetsSyncManager?.let { manager ->
                    viewModelScope.launch {
                        manager.deleteNoteIfEnabled(currentUserId, noteId)
                    }
                }
            }.onFailure { err ->
                _snackbarEvents.emit(err.localizedMessage ?: "નોંધ કાઢી નાખવામાં ભૂલ આવી")
            }
        }
    }

    fun saveTask(
        editingId: String?,
        title: String,
        description: String,
        priority: TaskPriority,
        completed: Boolean,
        dueDateKey: String,
        dueTimeText: String,
        reminderEnabled: Boolean,
        repeatDaily: Boolean = false,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val nowMillis = System.currentTimeMillis()
            val rawDueAtMillis = FinanceDateUtils.combineDateAndTimeMillis(dueDateKey, dueTimeText)
            val effectiveDueAtMillis = if (repeatDaily && reminderEnabled && !completed && rawDueAtMillis <= nowMillis) {
                val next = com.example.reminder.NoteReminderScheduler.computeNextDailyTriggerMillis(
                    dueTimeText = dueTimeText,
                    afterMillis = nowMillis
                )
                if (next > 0L) next else rawDueAtMillis
            } else {
                rawDueAtMillis
            }
            val effectiveDueDateKey = if (effectiveDueAtMillis != rawDueAtMillis && effectiveDueAtMillis > 0L) {
                FinanceDateUtils.toDateKey(effectiveDueAtMillis)
            } else {
                dueDateKey
            }
            val savedId: String?
            val result: Result<Unit> = if (editingId.isNullOrBlank()) {
                val addRes = repository.addTask(
                    title = title,
                    description = description,
                    priority = priority,
                    completed = completed,
                    dueDateKey = effectiveDueDateKey,
                    dueTimeText = dueTimeText,
                    dueAtMillis = effectiveDueAtMillis,
                    reminderEnabled = reminderEnabled,
                    repeatDaily = repeatDaily,
                    updatedMillis = nowMillis
                )
                savedId = addRes.getOrNull()
                addRes.map { }
            } else {
                savedId = editingId
                repository.updateTask(
                    taskId = editingId,
                    title = title,
                    description = description,
                    priority = priority,
                    completed = completed,
                    dueDateKey = effectiveDueDateKey,
                    dueTimeText = dueTimeText,
                    dueAtMillis = effectiveDueAtMillis,
                    reminderEnabled = reminderEnabled,
                    repeatDaily = repeatDaily,
                    updatedMillis = nowMillis
                )
            }
            _isSaving.value = false
            result.onSuccess {
                _snackbarEvents.emit(
                    when {
                        editingId.isNullOrBlank() && reminderEnabled && repeatDaily ->
                            "દરરોજનો ટાસ્ક સેવ થયો! દરરોજ ${FinanceDateUtils.formatDisplayTime12h(dueTimeText)} વાગ્યે સ્ક્રીન પર મેસેજ આવશે."
                        editingId.isNullOrBlank() && reminderEnabled ->
                            "ટાસ્ક સેવ થયો! સેટ કરેલા સમયે સ્ક્રીન પર મેસેજ આવશે."
                        editingId.isNullOrBlank() -> "ટાસ્ક સફળતાપૂર્વક ઉમેરાયો!"
                        reminderEnabled && repeatDaily ->
                            "દરરોજનો ટાસ્ક અપડેટ થયો! દરરોજ ${FinanceDateUtils.formatDisplayTime12h(dueTimeText)} વાગ્યે મેસેજ આવશે."
                        else -> "ટાસ્ક સફળતાપૂર્વક અપડેટ થયો!"
                    }
                )
                onComplete()
                if (!savedId.isNullOrBlank()) {
                    val task = TaskEntry(
                        id = savedId,
                        userId = currentUserId,
                        title = title.trim(),
                        description = description.trim(),
                        priority = priority.name,
                        completed = completed,
                        dueDateKey = effectiveDueDateKey,
                        dueTimeText = dueTimeText,
                        dueAtMillis = effectiveDueAtMillis,
                        reminderEnabled = reminderEnabled,
                        repeatDaily = repeatDaily,
                        updatedMillis = nowMillis
                    )
                    reminderScheduler?.scheduleOrCancelTask(task)
                    sheetsSyncManager?.let { manager ->
                        viewModelScope.launch {
                            manager.syncTaskIfEnabled(currentUserId, task)
                        }
                    }
                }
            }.onFailure { err ->
                _snackbarEvents.emit(err.localizedMessage ?: "ટાસ્ક સાચવવામાં ભૂલ આવી")
            }
        }
    }

    fun toggleTaskCompleted(task: TaskEntry) {
        saveTask(
            editingId = task.id,
            title = task.title,
            description = task.description,
            priority = task.parsedPriority,
            completed = !task.completed,
            dueDateKey = task.dueDateKey,
            dueTimeText = task.dueTimeText,
            reminderEnabled = task.reminderEnabled,
            repeatDaily = task.repeatDaily
        )
    }

    fun deleteTask(taskId: String) {
        viewModelScope.launch {
            val result = repository.deleteTask(taskId)
            result.onSuccess {
                reminderScheduler?.cancelTaskReminder(taskId)
                _snackbarEvents.emit("ટાસ્ક કાઢી નાખ્યો")
                sheetsSyncManager?.let { manager ->
                    viewModelScope.launch {
                        manager.deleteTaskIfEnabled(currentUserId, taskId)
                    }
                }
            }.onFailure { err ->
                _snackbarEvents.emit(err.localizedMessage ?: "ટાસ્ક કાઢી નાખવામાં ભૂલ આવી")
            }
        }
    }

    fun sendTestTaskNotification(title: String, body: String) {
        reminderScheduler?.showTestTaskNotification(title, body)
        viewModelScope.launch {
            _snackbarEvents.emit("ટેસ્ટ મેસેજ મોકલ્યો! ફોનની ઉપરની નોટિફિકેશન પટ્ટી તપાસો.")
        }
    }

    fun setGlobalRemindersEnabled(enabled: Boolean) {
        val success = uiState.value as? UiState.Success ?: return
        reminderScheduler?.setGlobalRemindersEnabled(
            enabled = enabled,
            notes = success.data.notes,
            tasks = success.data.tasks
        )
    }

    fun disconnectGoogleSheet() {
        val manager = sheetsSyncManager ?: return
        viewModelScope.launch {
            manager.clearConfig(currentUserId)
            _snackbarEvents.emit("Google Sheet લિંક હટાવી દેવામાં આવી")
        }
    }

    private fun syncTransactionInBackground(tx: FinanceTransaction) {
        val manager = sheetsSyncManager ?: return
        viewModelScope.launch {
            val res = manager.syncTransactionIfEnabled(
                userId = currentUserId,
                action = "upsert_transaction",
                transaction = tx
            )
            res.onFailure {
                _snackbarEvents.emit("વ્યવહાર સેવ થયો, પણ Google Sheet સિંક થઈ શકી નહીં")
            }
        }
    }

    private companion object {
        const val TAG = "FinanceVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
        const val MAX_PERMISSION_RETRIES = 2L
        const val TOKEN_RETRY_DELAY_MS = 400L
        const val FIRST_PERMISSION_RETRY_MS = 450L
        const val SECOND_PERMISSION_RETRY_MS = 1100L
        const val LOGOUT_SYNC_TIMEOUT_MS = 8000L
    }
}
