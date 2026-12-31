package com.example.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.DebtEntry
import com.example.model.FinanceTransaction
import com.example.model.NoteEntry
import com.example.model.SavingsEntry
import com.example.model.TaskEntry
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

private val Context.sheetsSyncDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "google_sheets_sync_prefs"
)

data class GoogleSheetSyncConfig(
    val webhookUrl: String = "",
    val autoSyncEnabled: Boolean = true,
    val lastSyncMillis: Long = 0L,
    val lastSyncStatus: String = "",
    val pendingCount: Int = 0
) {
    val isConfigured: Boolean
        get() = webhookUrl.isNotBlank()
}

class GoogleSheetsSyncManager(
    context: Context
) {
    private val appContext = context.applicationContext
    private val dataStore = appContext.sheetsSyncDataStore

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val flushMutex = Mutex()

    private fun urlKey(userId: String) = stringPreferencesKey("webhook_url_$userId")
    private fun autoSyncKey(userId: String) = booleanPreferencesKey("auto_sync_$userId")
    private fun lastSyncMillisKey(userId: String) = longPreferencesKey("last_sync_ms_$userId")
    private fun lastSyncStatusKey(userId: String) = stringPreferencesKey("last_sync_status_$userId")
    private fun pendingQueueKey(userId: String) = stringPreferencesKey("pending_queue_json_$userId")

    fun isOnline(): Boolean {
        return try {
            val cm = appContext.getSystemService(ConnectivityManager::class.java) ?: return false
            val network = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(network) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        } catch (_: Exception) {
            false
        }
    }

    fun observeConfig(userId: String): Flow<GoogleSheetSyncConfig> =
        dataStore.data.map { prefs ->
            val pendingLen = parseQueue(prefs[pendingQueueKey(userId)]).length()
            GoogleSheetSyncConfig(
                webhookUrl = prefs[urlKey(userId)].orEmpty(),
                autoSyncEnabled = prefs[autoSyncKey(userId)] ?: true,
                lastSyncMillis = prefs[lastSyncMillisKey(userId)] ?: 0L,
                lastSyncStatus = prefs[lastSyncStatusKey(userId)].orEmpty(),
                pendingCount = pendingLen
            )
        }

    suspend fun getConfig(userId: String): GoogleSheetSyncConfig = observeConfig(userId).first()

    fun validateWebhookUrl(rawUrl: String): String? {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return null
        val parsed = trimmed.toHttpUrlOrNull()
            ?: return "માન્ય HTTPS લિંક દાખલ કરો (દા.ત. https://script.google.com/...)."
        if (!parsed.isHttps) {
            return "સુરક્ષા માટે માત્ર https:// લિંક જ માન્ય છે."
        }
        return null
    }

    suspend fun saveConfig(
        userId: String,
        webhookUrl: String,
        autoSyncEnabled: Boolean
    ): Result<Unit> {
        val cleanUrl = webhookUrl.trim()
        val validationError = validateWebhookUrl(cleanUrl)
        if (validationError != null) {
            return Result.failure(IllegalArgumentException(validationError))
        }
        return try {
            dataStore.edit { prefs ->
                prefs[urlKey(userId)] = cleanUrl
                prefs[autoSyncKey(userId)] = autoSyncEnabled
                if (cleanUrl.isEmpty()) {
                    prefs[lastSyncStatusKey(userId)] = ""
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun clearConfig(userId: String): Result<Unit> {
        return try {
            dataStore.edit { prefs ->
                prefs.remove(urlKey(userId))
                prefs.remove(lastSyncMillisKey(userId))
                prefs.remove(lastSyncStatusKey(userId))
                prefs.remove(pendingQueueKey(userId))
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun testConnection(webhookUrl: String): Result<String> {
        val cleanUrl = webhookUrl.trim()
        if (cleanUrl.isEmpty()) {
            return Result.failure(IllegalArgumentException("પહેલા Google Apps Script લિંક પેસ્ટ કરો."))
        }
        val validationError = validateWebhookUrl(cleanUrl)
        if (validationError != null) {
            return Result.failure(IllegalArgumentException(validationError))
        }
        val payload = JSONObject().put("action", "ping")
        return postJson(cleanUrl, payload).map { responseBody ->
            val msg = runCatching { JSONObject(responseBody).optString("message") }.getOrNull()
            if (!msg.isNullOrBlank()) msg else "Google Sheet સાથે સફળતાપૂર્વક કનેક્ટ થયું!"
        }
    }

    suspend fun syncTransactionIfEnabled(
        userId: String,
        action: String,
        transaction: FinanceTransaction
    ): Result<Unit> {
        val config = getConfig(userId)
        if (!config.isConfigured || !config.autoSyncEnabled) {
            return Result.success(Unit)
        }
        val payload = JSONObject()
            .put("action", action)
            .put("record", transactionToJson(transaction))
        return executeAndRecordStatus(userId, config.webhookUrl, payload, "વ્યવહાર સિંક થયો")
    }

    suspend fun deleteTransactionIfEnabled(
        userId: String,
        transactionId: String
    ): Result<Unit> {
        val config = getConfig(userId)
        if (!config.isConfigured || !config.autoSyncEnabled) {
            return Result.success(Unit)
        }
        val payload = JSONObject()
            .put("action", "delete_transaction")
            .put("recordId", transactionId)
        return executeAndRecordStatus(userId, config.webhookUrl, payload, "વ્યવહાર Sheet માંથી હટાવ્યો")
    }

    suspend fun syncDebtIfEnabled(
        userId: String,
        debt: DebtEntry
    ): Result<Unit> {
        val config = getConfig(userId)
        if (!config.isConfigured || !config.autoSyncEnabled) {
            return Result.success(Unit)
        }
        val payload = JSONObject()
            .put("action", "upsert_debt")
            .put("record", debtToJson(debt))
        return executeAndRecordStatus(userId, config.webhookUrl, payload, "દેવું-લેણું સિંક થયું")
    }

    suspend fun deleteDebtIfEnabled(
        userId: String,
        entryId: String
    ): Result<Unit> {
        val config = getConfig(userId)
        if (!config.isConfigured || !config.autoSyncEnabled) {
            return Result.success(Unit)
        }
        val payload = JSONObject()
            .put("action", "delete_debt")
            .put("recordId", entryId)
        return executeAndRecordStatus(userId, config.webhookUrl, payload, "દેવું-લેણું Sheet માંથી હટાવ્યું")
    }

    suspend fun syncSavingsIfEnabled(
        userId: String,
        entry: SavingsEntry
    ): Result<Unit> {
        val config = getConfig(userId)
        if (!config.isConfigured || !config.autoSyncEnabled) {
            return Result.success(Unit)
        }
        val payload = JSONObject()
            .put("action", "upsert_savings")
            .put("record", savingsToJson(entry))
        return executeAndRecordStatus(userId, config.webhookUrl, payload, "બચત એન્ટ્રી સિંક થઈ")
    }

    suspend fun deleteSavingsIfEnabled(
        userId: String,
        entryId: String
    ): Result<Unit> {
        val config = getConfig(userId)
        if (!config.isConfigured || !config.autoSyncEnabled) {
            return Result.success(Unit)
        }
        val payload = JSONObject()
            .put("action", "delete_savings")
            .put("recordId", entryId)
        return executeAndRecordStatus(userId, config.webhookUrl, payload, "બચત એન્ટ્રી Sheet માંથી હટાવી")
    }

    suspend fun syncNoteIfEnabled(
        userId: String,
        note: NoteEntry
    ): Result<Unit> {
        val config = getConfig(userId)
        if (!config.isConfigured || !config.autoSyncEnabled) {
            return Result.success(Unit)
        }
        val payload = JSONObject()
            .put("action", "upsert_note")
            .put("record", noteToJson(note))
        return executeAndRecordStatus(userId, config.webhookUrl, payload, "નોંધ સિંક થઈ")
    }

    suspend fun deleteNoteIfEnabled(
        userId: String,
        noteId: String
    ): Result<Unit> {
        val config = getConfig(userId)
        if (!config.isConfigured || !config.autoSyncEnabled) {
            return Result.success(Unit)
        }
        val payload = JSONObject()
            .put("action", "delete_note")
            .put("recordId", noteId)
        return executeAndRecordStatus(userId, config.webhookUrl, payload, "નોંધ Sheet માંથી હટાવી")
    }

    suspend fun syncTaskIfEnabled(
        userId: String,
        task: TaskEntry
    ): Result<Unit> {
        val config = getConfig(userId)
        if (!config.isConfigured || !config.autoSyncEnabled) {
            return Result.success(Unit)
        }
        val payload = JSONObject()
            .put("action", "upsert_task")
            .put("record", taskToJson(task))
        return executeAndRecordStatus(userId, config.webhookUrl, payload, "ટાસ્ક સિંક થયો")
    }

    suspend fun deleteTaskIfEnabled(
        userId: String,
        taskId: String
    ): Result<Unit> {
        val config = getConfig(userId)
        if (!config.isConfigured || !config.autoSyncEnabled) {
            return Result.success(Unit)
        }
        val payload = JSONObject()
            .put("action", "delete_task")
            .put("recordId", taskId)
        return executeAndRecordStatus(userId, config.webhookUrl, payload, "ટાસ્ક Sheet માંથી હટાવ્યો")
    }

    suspend fun syncAll(
        userId: String,
        webhookUrlOverride: String? = null,
        transactions: List<FinanceTransaction>,
        debts: List<DebtEntry>,
        savings: List<SavingsEntry>,
        notes: List<NoteEntry> = emptyList(),
        tasks: List<TaskEntry> = emptyList()
    ): Result<String> {
        val config = getConfig(userId)
        val targetUrl = (webhookUrlOverride ?: config.webhookUrl).trim()
        if (targetUrl.isEmpty()) {
            return Result.failure(IllegalArgumentException("પહેલા Google Sheet લિંક સેવ કરો."))
        }
        val validationError = validateWebhookUrl(targetUrl)
        if (validationError != null) {
            return Result.failure(IllegalArgumentException(validationError))
        }

        val txArray = JSONArray().apply {
            transactions.sortedByDescending { it.timestampMillis }.forEach { put(transactionToJson(it)) }
        }
        val debtArray = JSONArray().apply {
            debts.sortedByDescending { it.timestampMillis }.forEach { put(debtToJson(it)) }
        }
        val savingsArray = JSONArray().apply {
            savings.sortedByDescending { it.timestampMillis }.forEach { put(savingsToJson(it)) }
        }
        val notesArray = JSONArray().apply {
            notes.sortedByDescending { it.updatedMillis }.forEach { put(noteToJson(it)) }
        }
        val tasksArray = JSONArray().apply {
            tasks.sortedBy { it.dueAtMillis }.forEach { put(taskToJson(it)) }
        }
        val payload = JSONObject()
            .put("action", "sync_all")
            .put("transactions", txArray)
            .put("debts", debtArray)
            .put("savings", savingsArray)
            .put("notes", notesArray)
            .put("tasks", tasksArray)

        val result = postJson(targetUrl, payload)
        return result.fold(
            onSuccess = {
                clearPendingQueue(userId)
                val summary = "કુલ ${transactions.size} વ્યવહાર, ${debts.size} દેવું-લેણું, ${savings.size} બચત, ${notes.size} નોંધ, ${tasks.size} ટાસ્ક Sheet માં મોકલ્યા!"
                recordSyncStatus(userId, summary)
                Result.success(summary)
            },
            onFailure = { err ->
                recordSyncStatus(userId, "ભૂલ: ${err.localizedMessage ?: "સિંક નિષ્ફળ"}")
                Result.failure(err)
            }
        )
    }

    suspend fun flushPendingQueue(userId: String): Result<Int> {
        if (!flushMutex.tryLock()) return Result.success(0)
        return try {
            val config = getConfig(userId)
            if (!config.isConfigured || !isOnline()) {
                return Result.success(0)
            }
            var sentCount = 0
            while (true) {
                val headItem = readHeadQueueItem(userId) ?: break
                val payload = headItem.optJSONObject("payload")
                if (payload == null) {
                    removeHeadQueueItem(userId)
                    continue
                }
                val itemUrl = headItem.optString("url").ifBlank { config.webhookUrl }
                val targetUrl = config.webhookUrl.ifBlank { itemUrl }
                val res = postJson(targetUrl, payload)
                if (res.isSuccess) {
                    removeHeadQueueItem(userId)
                    sentCount += 1
                } else {
                    val err = res.exceptionOrNull()
                    val remaining = readQueueCount(userId)
                    if (isNetworkFailure(err)) {
                        recordSyncStatus(userId, "ઓફલાઇન — $remaining એન્ટ્રી નેટ આવતા જ Sheet માં જશે")
                    } else {
                        recordSyncStatus(userId, "સિંક અટક્યું ($remaining બાકી): ${err?.localizedMessage ?: "સર્વર ભૂલ"}")
                    }
                    break
                }
            }
            if (sentCount > 0) {
                val remaining = readQueueCount(userId)
                val msg = if (remaining == 0) {
                    "ઓફલાઇન સાચવેલી $sentCount એન્ટ્રી Google Sheet માં મોકલાઈ!"
                } else {
                    "$sentCount એન્ટ્રી Sheet માં મોકલાઈ • $remaining બાકી"
                }
                recordSyncStatus(userId, msg)
            }
            Result.success(sentCount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Unable to flush offline sheet queue", e)
            Result.failure(e)
        } finally {
            flushMutex.unlock()
        }
    }

    private suspend fun executeAndRecordStatus(
        userId: String,
        url: String,
        payload: JSONObject,
        successLabel: String
    ): Result<Unit> {
        if (!isOnline()) {
            val queuedCount = enqueuePendingItem(userId, url, payload, successLabel)
            recordSyncStatus(
                userId,
                "ઓફલાઇન સેવ — નેટ આવતા જ Sheet માં જશે ($queuedCount બાકી)"
            )
            return Result.success(Unit)
        }
        val result = postJson(url, payload)
        return result.fold(
            onSuccess = {
                recordSyncStatus(userId, successLabel)
                Result.success(Unit)
            },
            onFailure = { err ->
                if (isNetworkFailure(err)) {
                    val queuedCount = enqueuePendingItem(userId, url, payload, successLabel)
                    recordSyncStatus(
                        userId,
                        "ઓફલાઇન સેવ — નેટ આવતા જ Sheet માં જશે ($queuedCount બાકી)"
                    )
                    Result.success(Unit)
                } else {
                    recordSyncStatus(userId, "સિંક ભૂલ: ${err.localizedMessage ?: "નેટવર્ક સમસ્યા"}")
                    Result.failure(err)
                }
            }
        )
    }

    private fun isNetworkFailure(error: Throwable?): Boolean {
        if (error == null) return false
        return generateSequence(error) { it.cause }.any { it is IOException }
    }

    private fun parseQueue(rawJson: String?): JSONArray {
        if (rawJson.isNullOrBlank()) return JSONArray()
        return runCatching { JSONArray(rawJson) }.getOrElse { JSONArray() }
    }

    private fun extractEntityKey(payload: JSONObject): String {
        val action = payload.optString("action")
        val family = when {
            action.endsWith("_transaction") -> "transaction"
            action.endsWith("_debt") -> "debt"
            action.endsWith("_savings") -> "savings"
            action.endsWith("_note") -> "note"
            action.endsWith("_task") -> "task"
            else -> action
        }
        val recordId = payload.optJSONObject("record")?.optString("recordId").orEmpty()
            .ifBlank { payload.optString("recordId") }
        return if (recordId.isNotBlank()) "$family:$recordId" else ""
    }

    private suspend fun enqueuePendingItem(
        userId: String,
        url: String,
        payload: JSONObject,
        label: String
    ): Int {
        val entityKey = extractEntityKey(payload)
        var newLength = 0
        try {
            dataStore.edit { prefs ->
                val existing = parseQueue(prefs[pendingQueueKey(userId)])
                val updated = JSONArray()
                for (i in 0 until existing.length()) {
                    val item = existing.optJSONObject(i) ?: continue
                    val prevKey = item.optString("entityKey")
                    if (entityKey.isNotBlank() && prevKey == entityKey) {
                        continue
                    }
                    updated.put(item)
                }
                val entry = JSONObject()
                    .put("url", url)
                    .put("payload", payload)
                    .put("label", label)
                    .put("entityKey", entityKey)
                    .put("queuedAt", System.currentTimeMillis())
                updated.put(entry)
                prefs[pendingQueueKey(userId)] = updated.toString()
                newLength = updated.length()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Unable to enqueue offline sheet item", e)
        }
        return newLength
    }

    private suspend fun readHeadQueueItem(userId: String): JSONObject? {
        val prefs = dataStore.data.first()
        val arr = parseQueue(prefs[pendingQueueKey(userId)])
        return if (arr.length() > 0) arr.optJSONObject(0) else null
    }

    private suspend fun readQueueCount(userId: String): Int {
        val prefs = dataStore.data.first()
        return parseQueue(prefs[pendingQueueKey(userId)]).length()
    }

    private suspend fun removeHeadQueueItem(userId: String) {
        try {
            dataStore.edit { prefs ->
                val arr = parseQueue(prefs[pendingQueueKey(userId)])
                if (arr.length() <= 1) {
                    prefs.remove(pendingQueueKey(userId))
                } else {
                    val next = JSONArray()
                    for (i in 1 until arr.length()) {
                        arr.optJSONObject(i)?.let { next.put(it) }
                    }
                    prefs[pendingQueueKey(userId)] = next.toString()
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Unable to trim offline sheet queue", e)
        }
    }

    private suspend fun clearPendingQueue(userId: String) {
        try {
            dataStore.edit { prefs ->
                prefs.remove(pendingQueueKey(userId))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Unable to clear offline sheet queue", e)
        }
    }

    private suspend fun recordSyncStatus(userId: String, status: String) {
        try {
            dataStore.edit { prefs ->
                prefs[lastSyncMillisKey(userId)] = System.currentTimeMillis()
                prefs[lastSyncStatusKey(userId)] = status
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Unable to persist sync status", e)
        }
    }

    private suspend fun postJson(url: String, payload: JSONObject): Result<String> =
        withContext(Dispatchers.IO) {
            try {
                val body = payload.toString().toRequestBody(JSON_MEDIA_TYPE)
                val request = Request.Builder()
                    .url(url)
                    .post(body)
                    .build()

                client.newCall(request).execute().use { response ->
                    val responseText = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        return@withContext Result.failure(
                            IllegalStateException("Google Sheet સર્વર ભૂલ (HTTP ${response.code})")
                        )
                    }
                    if (responseText.trim().startsWith("{")) {
                        val json = runCatching { JSONObject(responseText) }.getOrNull()
                        if (json != null && json.has("ok") && !json.optBoolean("ok", true)) {
                            val errMsg = json.optString("error").ifBlank { "Google Script ભૂલ" }
                            return@withContext Result.failure(IllegalStateException(errMsg))
                        }
                    }
                    Result.success(responseText)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Google Sheet sync failed", e)
                Result.failure(e)
            }
        }

    private fun transactionToJson(tx: FinanceTransaction): JSONObject =
        JSONObject()
            .put("recordId", tx.id)
            .put("date", tx.dateKey)
            .put("time", tx.timeText)
            .put("transactionCode", tx.transactionCode)
            .put("type", tx.parsedType.gujaratiLabel)
            .put("category", tx.categoryName)
            .put("paymentMode", tx.parsedPaymentMode.gujaratiLabel)
            .put("amountRupees", tx.amountPaise / 100.0)
            .put("remark", tx.remark)

    private fun debtToJson(debt: DebtEntry): JSONObject =
        JSONObject()
            .put("recordId", debt.id)
            .put("date", debt.dateKey)
            .put("type", debt.parsedType.shortLabel)
            .put("personName", debt.personName)
            .put("totalRupees", debt.amountPaise / 100.0)
            .put("paidRupees", debt.paidPaise / 100.0)
            .put("remainingRupees", debt.remainingPaise / 100.0)
            .put("status", debt.parsedStatus.gujaratiLabel)
            .put("dueDate", debt.dueDateKey)
            .put("note", debt.note)

    private fun savingsToJson(entry: SavingsEntry): JSONObject =
        JSONObject()
            .put("recordId", entry.id)
            .put("date", entry.dateKey)
            .put("title", entry.title)
            .put("amountRupees", entry.amountPaise / 100.0)
            .put("note", entry.note)

    private fun noteToJson(note: NoteEntry): JSONObject {
        val reminderText = if (note.reminderEnabled && note.reminderDateKey.isNotBlank()) {
            "${note.reminderDateKey} ${note.reminderTimeText}".trim()
        } else {
            ""
        }
        return JSONObject()
            .put("recordId", note.id)
            .put("title", note.title)
            .put("content", note.content)
            .put("pinned", if (note.pinned) "હા" else "ના")
            .put("status", if (note.completed) "પૂર્ણ" else "બાકી")
            .put("reminder", reminderText)
    }

    private fun taskToJson(task: TaskEntry): JSONObject =
        JSONObject()
            .put("recordId", task.id)
            .put("title", task.title)
            .put("description", task.description)
            .put("dueDate", task.dueDateKey)
            .put("dueTime", task.dueTimeText)
            .put("priority", task.parsedPriority.gujaratiLabel)
            .put(
                "reminder",
                when {
                    !task.reminderEnabled -> "બંધ"
                    task.repeatDaily -> "ચાલુ (દરરોજ)"
                    else -> "ચાલુ"
                }
            )
            .put("status", if (task.completed) "પૂર્ણ" else "બાકી")

    companion object {
        private const val TAG = "GoogleSheetsSync"
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

        const val APPS_SCRIPT_CODE: String = """function doGet() {
  return ContentService
    .createTextOutput(JSON.stringify({ ok: true, message: "My Personal Finance Manager Sync Active" }))
    .setMimeType(ContentService.MimeType.JSON);
}

function doPost(e) {
  var lock = LockService.getScriptLock();
  lock.waitLock(15000);
  try {
    var data = JSON.parse(e.postData.contents);
    var ss = SpreadsheetApp.getActiveSpreadsheet();
    var action = data.action || "ping";

    if (action === "ping") {
      ensureSheets_(ss);
      return jsonOut_({ ok: true, message: "Google Sheet સફળતાપૂર્વક કનેક્ટ થયું!" });
    }
    if (action === "upsert_transaction") {
      upsertRow_(getTxSheet_(ss), txRow_(data.record), 9);
      return jsonOut_({ ok: true });
    }
    if (action === "delete_transaction") {
      deleteRow_(getTxSheet_(ss), data.recordId, 9);
      return jsonOut_({ ok: true });
    }
    if (action === "upsert_debt") {
      upsertRow_(getDebtSheet_(ss), debtRow_(data.record), 10);
      return jsonOut_({ ok: true });
    }
    if (action === "delete_debt") {
      deleteRow_(getDebtSheet_(ss), data.recordId, 10);
      return jsonOut_({ ok: true });
    }
    if (action === "upsert_savings") {
      upsertRow_(getSavingsSheet_(ss), savingsRow_(data.record), 5);
      return jsonOut_({ ok: true });
    }
    if (action === "delete_savings") {
      deleteRow_(getSavingsSheet_(ss), data.recordId, 5);
      return jsonOut_({ ok: true });
    }
    if (action === "upsert_note") {
      upsertRow_(getNotesSheet_(ss), noteRow_(data.record), 6);
      return jsonOut_({ ok: true });
    }
    if (action === "delete_note") {
      deleteRow_(getNotesSheet_(ss), data.recordId, 6);
      return jsonOut_({ ok: true });
    }
    if (action === "upsert_task") {
      upsertRow_(getTasksSheet_(ss), taskRow_(data.record), 8);
      return jsonOut_({ ok: true });
    }
    if (action === "delete_task") {
      deleteRow_(getTasksSheet_(ss), data.recordId, 8);
      return jsonOut_({ ok: true });
    }
    if (action === "sync_all") {
      replaceAll_(getTxSheet_(ss), (data.transactions || []).map(txRow_));
      replaceAll_(getDebtSheet_(ss), (data.debts || []).map(debtRow_));
      replaceAll_(getSavingsSheet_(ss), (data.savings || []).map(savingsRow_));
      replaceAll_(getNotesSheet_(ss), (data.notes || []).map(noteRow_));
      replaceAll_(getTasksSheet_(ss), (data.tasks || []).map(taskRow_));
      return jsonOut_({ ok: true, message: "બધો ડેટા સિંક થયો!" });
    }
    return jsonOut_({ ok: false, error: "Unknown action: " + action });
  } catch (err) {
    return jsonOut_({ ok: false, error: String(err) });
  } finally {
    lock.releaseLock();
  }
}

function jsonOut_(obj) {
  return ContentService
    .createTextOutput(JSON.stringify(obj))
    .setMimeType(ContentService.MimeType.JSON);
}

function ensureSheets_(ss) {
  getTxSheet_(ss);
  getDebtSheet_(ss);
  getSavingsSheet_(ss);
  getNotesSheet_(ss);
  getTasksSheet_(ss);
}

function getOrCreateSheet_(ss, name, headers) {
  var sheet = ss.getSheetByName(name);
  if (!sheet) {
    sheet = ss.insertSheet(name);
  }
  if (sheet.getLastRow() === 0) {
    sheet.appendRow(headers);
    sheet.getRange(1, 1, 1, headers.length).setFontWeight("bold");
    sheet.setFrozenRows(1);
  }
  return sheet;
}

function getTxSheet_(ss) {
  return getOrCreateSheet_(ss, "Transactions", [
    "તારીખ", "સમય", "વ્યવહાર ID", "પ્રકાર", "કેટેગરી", "ચુકવણીની રીત", "રકમ (₹)", "વિગત / નોંધ", "Record ID"
  ]);
}

function getDebtSheet_(ss) {
  return getOrCreateSheet_(ss, "Debts", [
    "તારીખ", "પ્રકાર", "વ્યક્તિ", "કુલ રકમ (₹)", "ચૂકવેલ (₹)", "બાકી (₹)", "સ્થિતિ", "નિયત તારીખ", "નોંધ", "Record ID"
  ]);
}

function getSavingsSheet_(ss) {
  return getOrCreateSheet_(ss, "Savings", [
    "તારીખ", "શીર્ષક", "રકમ (₹)", "નોંધ", "Record ID"
  ]);
}

function getNotesSheet_(ss) {
  return getOrCreateSheet_(ss, "Notes", [
    "શીર્ષક", "વિગત", "પિન", "સ્થિતિ", "રિમાઇન્ડર", "Record ID"
  ]);
}

function getTasksSheet_(ss) {
  return getOrCreateSheet_(ss, "Tasks", [
    "ટાસ્ક", "વિગત", "તારીખ", "સમય", "પ્રાથમિકતા", "મેસેજ રિમાઇન્ડર", "સ્થિતિ", "Record ID"
  ]);
}

function txRow_(r) {
  return [r.date || "", r.time || "", r.transactionCode || "", r.type || "", r.category || "", r.paymentMode || "", Number(r.amountRupees || 0), r.remark || "", r.recordId || ""];
}

function debtRow_(r) {
  return [r.date || "", r.type || "", r.personName || "", Number(r.totalRupees || 0), Number(r.paidRupees || 0), Number(r.remainingRupees || 0), r.status || "", r.dueDate || "", r.note || "", r.recordId || ""];
}

function savingsRow_(r) {
  return [r.date || "", r.title || "", Number(r.amountRupees || 0), r.note || "", r.recordId || ""];
}

function noteRow_(r) {
  return [r.title || "", r.content || "", r.pinned || "", r.status || "", r.reminder || "", r.recordId || ""];
}

function taskRow_(r) {
  return [r.title || "", r.description || "", r.dueDate || "", r.dueTime || "", r.priority || "", r.reminder || "", r.status || "", r.recordId || ""];
}

function upsertRow_(sheet, row, idCol) {
  var id = String(row[idCol - 1] || "");
  var lastRow = sheet.getLastRow();
  if (id && lastRow > 1) {
    var ids = sheet.getRange(2, idCol, lastRow - 1, 1).getValues();
    for (var i = 0; i < ids.length; i++) {
      if (String(ids[i][0]) === id) {
        sheet.getRange(i + 2, 1, 1, row.length).setValues([row]);
        return;
      }
    }
  }
  sheet.appendRow(row);
}

function deleteRow_(sheet, recordId, idCol) {
  var id = String(recordId || "");
  var lastRow = sheet.getLastRow();
  if (!id || lastRow <= 1) return;
  var ids = sheet.getRange(2, idCol, lastRow - 1, 1).getValues();
  for (var i = ids.length - 1; i >= 0; i--) {
    if (String(ids[i][0]) === id) {
      sheet.deleteRow(i + 2);
    }
  }
}

function replaceAll_(sheet, rows) {
  var lastRow = sheet.getLastRow();
  if (lastRow > 1) {
    sheet.deleteRows(2, lastRow - 1);
  }
  if (rows.length > 0) {
    sheet.getRange(2, 1, rows.length, rows[0].length).setValues(rows);
  }
}"""
    }
}
