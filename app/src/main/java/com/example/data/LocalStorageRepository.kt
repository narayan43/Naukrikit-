package com.example.data

import android.content.Context
import android.content.SharedPreferences
import com.example.model.*
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

/**
 * Local-First Offline Persistence Repository using Android SharedPreferences + structured JSON.
 * Uses exact NaukriKit persistence keys and maintains an idempotent UUID-tagged sync queue
 * ready for future Supabase / Cloudflare Worker synchronization.
 */
class LocalStorageRepository(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("naukrikit_local_store", Context.MODE_PRIVATE)

    companion object {
        const val KEY_MY_EXAMS = "nk_my_exams_v1"
        const val KEY_SETTINGS = "nk_settings_v1"
        const val KEY_USER_ATTEMPTS = "naukrikit_user_attempts_v1"
        const val KEY_TEST_ATTEMPTS = "nk_test_attempts_v1"
        const val PREFIX_ACTIVE_TEST = "nk_active_test_"
        const val KEY_LAST_PRACTICE = "naukrikit_last_practice_v1"
        const val KEY_BOOKMARKS = "naukrikit_bookmarks"
        const val KEY_REPORTS = "naukrikit_reports"
        const val KEY_SYNC_QUEUE = "naukrikit_sync_queue_v1"
        const val MAX_SYNC_QUEUE = 500
    }

    fun generateUuid(): String = try {
        UUID.randomUUID().toString()
    } catch (_: Throwable) {
        "nk-${System.currentTimeMillis()}-${(100000..999999).random()}"
    }

    fun nowIso(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
        return sdf.format(Date())
    }

    // --- Selected Exams ---
    fun getMyExamIds(): List<String> {
        val raw = prefs.getString(KEY_MY_EXAMS, null) ?: return CatalogData.DEFAULT_MY_EXAMS
        return try {
            val arr = JSONArray(raw)
            val list = (0 until arr.length()).map { arr.getString(it) }
            list.ifEmpty { CatalogData.DEFAULT_MY_EXAMS }
        } catch (_: Exception) {
            CatalogData.DEFAULT_MY_EXAMS
        }
    }

    fun saveMyExamIds(ids: List<String>) {
        val arr = JSONArray()
        ids.distinct().forEach { arr.put(it) }
        prefs.edit().putString(KEY_MY_EXAMS, arr.toString()).apply()
    }

    // --- App Settings ---
    fun getSettings(): AppSettings {
        val raw = prefs.getString(KEY_SETTINGS, null) ?: return AppSettings()
        return try {
            val obj = JSONObject(raw)
            AppSettings(
                theme = AppThemeMode.fromRaw(obj.optString("theme", "dark")),
                fontSize = ReadingFontSize.fromRaw(obj.optString("fontSize", "medium")),
                soundFeedback = obj.optBoolean("soundFeedback", true)
            )
        } catch (_: Exception) {
            AppSettings()
        }
    }

    fun saveSettings(settings: AppSettings) {
        val obj = JSONObject().apply {
            put("theme", settings.theme.raw)
            put("fontSize", settings.fontSize.raw)
            put("soundFeedback", settings.soundFeedback)
        }
        prefs.edit().putString(KEY_SETTINGS, obj.toString()).apply()
    }

    // --- Question Attempts ---
    fun getUserAttempts(): List<UserAttempt> {
        val raw = prefs.getString(KEY_USER_ATTEMPTS, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                UserAttempt(
                    id = o.optString("id"),
                    questionId = o.optString("question_id"),
                    mode = o.optString("mode", "practice"),
                    selectedOption = OptionKey.fromRaw(o.optString("selected_option", "")),
                    isCorrect = o.optBoolean("is_correct", false),
                    timeTakenSeconds = o.optInt("time_taken_seconds", 0),
                    attemptedAt = o.optString("attempted_at", "")
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun recordUserAttempt(attempt: UserAttempt) {
        val existing = getUserAttempts().toMutableList()
        existing.add(attempt)
        val arr = JSONArray()
        existing.forEach { a ->
            arr.put(JSONObject().apply {
                put("id", a.id)
                put("question_id", a.questionId)
                put("mode", a.mode)
                put("selected_option", a.selectedOption?.raw ?: JSONObject.NULL)
                put("is_correct", a.isCorrect)
                put("time_taken_seconds", a.timeTakenSeconds)
                put("attempted_at", a.attemptedAt)
            })
        }
        prefs.edit().putString(KEY_USER_ATTEMPTS, arr.toString()).apply()
        enqueueSync(
            SyncQueueItem(
                id = attempt.id,
                entityType = "attempt",
                payloadJson = arr.getJSONObject(arr.length() - 1).toString(),
                createdAt = attempt.attemptedAt
            )
        )
    }

    // --- Test Attempts ---
    fun getTestAttempts(): List<TestAttemptPayload> {
        val raw = prefs.getString(KEY_TEST_ATTEMPTS, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                val answersObj = o.optJSONObject("answers_json") ?: JSONObject()
                val answersMap = mutableMapOf<String, TestAnswerRecord>()
                val keys = answersObj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val rec = answersObj.optJSONObject(k) ?: continue
                    answersMap[k] = TestAnswerRecord(
                        selectedOption = OptionKey.fromRaw(rec.optString("selected_option", "")),
                        isCorrect = rec.optBoolean("is_correct", false),
                        timeTakenSeconds = rec.optInt("time_taken_seconds", 0),
                        markedForReview = rec.optBoolean("marked_for_review", false)
                    )
                }
                TestAttemptPayload(
                    id = o.optString("id"),
                    testId = o.optString("test_id"),
                    examId = o.optString("exam_id"),
                    title = o.optString("title"),
                    score = o.optDouble("score", 0.0),
                    maxScore = o.optDouble("max_score", 0.0),
                    accuracy = o.optInt("accuracy", 0),
                    totalTimeSeconds = o.optInt("total_time_seconds", 0),
                    submittedAt = o.optString("submitted_at", ""),
                    answersJson = answersMap
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun recordTestAttempt(payload: TestAttemptPayload) {
        val existing = getTestAttempts().toMutableList()
        existing.add(0, payload)
        val arr = JSONArray()
        existing.forEach { t ->
            val ansObj = JSONObject()
            t.answersJson.forEach { (qId, rec) ->
                ansObj.put(qId, JSONObject().apply {
                    put("selected_option", rec.selectedOption?.raw ?: JSONObject.NULL)
                    put("is_correct", rec.isCorrect)
                    put("time_taken_seconds", rec.timeTakenSeconds)
                    put("marked_for_review", rec.markedForReview)
                })
            }
            arr.put(JSONObject().apply {
                put("id", t.id)
                put("test_id", t.testId)
                put("exam_id", t.examId)
                put("title", t.title)
                put("score", t.score)
                put("max_score", t.maxScore)
                put("accuracy", t.accuracy)
                put("total_time_seconds", t.totalTimeSeconds)
                put("submitted_at", t.submittedAt)
                put("answers_json", ansObj)
            })
        }
        prefs.edit().putString(KEY_TEST_ATTEMPTS, arr.toString()).apply()
        enqueueSync(
            SyncQueueItem(
                id = payload.id,
                entityType = "test_attempt",
                payloadJson = arr.getJSONObject(0).toString(),
                createdAt = payload.submittedAt
            )
        )
    }

    // --- Active Test Cache (Crash-Safe Timer Recovery) ---
    fun saveActiveTestCache(cache: ActiveTestCacheState) {
        val orderArr = JSONArray().apply { cache.questionOrder.forEach { put(it) } }
        val optMapObj = JSONObject()
        cache.optionOrderMap.forEach { (qId, keys) ->
            optMapObj.put(qId, JSONArray().apply { keys.forEach { put(it.raw) } })
        }
        val statesObj = JSONObject()
        cache.qStates.forEach { (qId, st) ->
            statesObj.put(qId, JSONObject().apply {
                put("selectedOption", st.selectedOption?.raw ?: JSONObject.NULL)
                put("visited", st.visited)
                put("markedForReview", st.markedForReview)
                put("timeSpentSeconds", st.timeSpentSeconds)
            })
        }
        val root = JSONObject().apply {
            put("testId", cache.testId)
            put("examId", cache.examId)
            put("title", cache.title)
            put("currentIndex", cache.currentIndex)
            put("endTimeTimestamp", cache.endTimeTimestamp)
            put("remainingSeconds", cache.remainingSeconds)
            put("questionOrder", orderArr)
            put("optionOrderMap", optMapObj)
            put("qStates", statesObj)
            put("updatedAt", cache.updatedAt)
        }
        prefs.edit().putString("$PREFIX_ACTIVE_TEST${cache.testId}", root.toString()).apply()
    }

    fun getActiveTestCache(testId: String): ActiveTestCacheState? {
        val raw = prefs.getString("$PREFIX_ACTIVE_TEST$testId", null) ?: return null
        return parseActiveTestCache(raw)
    }

    fun getAnyActiveTestCache(): ActiveTestCacheState? {
        val all = prefs.all
        val caches = all.entries
            .filter { it.key.startsWith(PREFIX_ACTIVE_TEST) && it.value is String }
            .mapNotNull { parseActiveTestCache(it.value as String) }
            .filter { it.endTimeTimestamp > System.currentTimeMillis() }
        return caches.maxByOrNull { it.updatedAt }
    }

    fun clearActiveTestCache(testId: String) {
        prefs.edit().remove("$PREFIX_ACTIVE_TEST$testId").apply()
    }

    private fun parseActiveTestCache(raw: String): ActiveTestCacheState? {
        return try {
            val o = JSONObject(raw)
            val orderArr = o.optJSONArray("questionOrder") ?: JSONArray()
            val order = (0 until orderArr.length()).map { orderArr.getString(it) }
            val optObj = o.optJSONObject("optionOrderMap") ?: JSONObject()
            val optMap = mutableMapOf<String, List<OptionKey>>()
            val ok = optObj.keys()
            while (ok.hasNext()) {
                val qId = ok.next()
                val arr = optObj.optJSONArray(qId) ?: continue
                optMap[qId] = (0 until arr.length()).mapNotNull { OptionKey.fromRaw(arr.getString(it)) }
            }
            val statesObj = o.optJSONObject("qStates") ?: JSONObject()
            val states = mutableMapOf<String, QuestionRuntimeState>()
            val sk = statesObj.keys()
            while (sk.hasNext()) {
                val qId = sk.next()
                val s = statesObj.optJSONObject(qId) ?: continue
                states[qId] = QuestionRuntimeState(
                    selectedOption = OptionKey.fromRaw(s.optString("selectedOption", "")),
                    visited = s.optBoolean("visited", false),
                    markedForReview = s.optBoolean("markedForReview", false),
                    timeSpentSeconds = s.optInt("timeSpentSeconds", 0)
                )
            }
            ActiveTestCacheState(
                testId = o.optString("testId"),
                examId = o.optString("examId"),
                title = o.optString("title"),
                currentIndex = o.optInt("currentIndex", 0),
                endTimeTimestamp = o.optLong("endTimeTimestamp", 0L),
                remainingSeconds = o.optInt("remainingSeconds", 0),
                questionOrder = order,
                optionOrderMap = optMap,
                qStates = states,
                updatedAt = o.optString("updatedAt", "")
            )
        } catch (_: Exception) {
            null
        }
    }

    // --- Last Practice Session ---
    fun getLastPracticeSession(): LastPracticeSession? {
        val raw = prefs.getString(KEY_LAST_PRACTICE, null) ?: return null
        return try {
            val o = JSONObject(raw)
            LastPracticeSession(
                examId = o.optString("examId"),
                subjectId = o.optString("subjectId").takeIf { it.isNotBlank() && it != "null" },
                chapterId = o.optString("chapterId").takeIf { it.isNotBlank() && it != "null" },
                label = o.optString("label"),
                updatedAt = o.optString("updatedAt")
            )
        } catch (_: Exception) {
            null
        }
    }

    fun saveLastPracticeSession(session: LastPracticeSession) {
        val o = JSONObject().apply {
            put("examId", session.examId)
            put("subjectId", session.subjectId ?: JSONObject.NULL)
            put("chapterId", session.chapterId ?: JSONObject.NULL)
            put("label", session.label)
            put("updatedAt", session.updatedAt)
        }
        prefs.edit().putString(KEY_LAST_PRACTICE, o.toString()).apply()
    }

    // --- Bookmarks ---
    fun getBookmarks(): Set<String> {
        val raw = prefs.getString(KEY_BOOKMARKS, null) ?: return emptySet()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { arr.getString(it) }.toSet()
        } catch (_: Exception) {
            emptySet()
        }
    }

    fun toggleBookmark(questionId: String): Set<String> {
        val set = getBookmarks().toMutableSet()
        val added = if (questionId in set) {
            set.remove(questionId)
            false
        } else {
            set.add(questionId)
            true
        }
        val arr = JSONArray().apply { set.forEach { put(it) } }
        prefs.edit().putString(KEY_BOOKMARKS, arr.toString()).apply()
        enqueueSync(
            SyncQueueItem(
                id = generateUuid(),
                entityType = "bookmark",
                payloadJson = JSONObject().put("question_id", questionId).put("saved", added).toString(),
                createdAt = nowIso()
            )
        )
        return set
    }

    // --- Question Reports ---
    fun getReports(): List<QuestionReport> {
        val raw = prefs.getString(KEY_REPORTS, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                val rArr = o.optJSONArray("reasons") ?: JSONArray()
                QuestionReport(
                    id = o.optString("id"),
                    questionId = o.optString("question_id"),
                    reasons = (0 until rArr.length()).map { rArr.getString(it) },
                    note = o.optString("note").takeIf { it.isNotBlank() && it != "null" },
                    createdAt = o.optString("created_at")
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveReport(report: QuestionReport) {
        val list = getReports().toMutableList()
        list.add(0, report)
        val arr = JSONArray()
        list.forEach { r ->
            arr.put(JSONObject().apply {
                put("id", r.id)
                put("question_id", r.questionId)
                put("reasons", JSONArray().apply { r.reasons.forEach { put(it) } })
                put("note", r.note ?: JSONObject.NULL)
                put("created_at", r.createdAt)
            })
        }
        prefs.edit().putString(KEY_REPORTS, arr.toString()).apply()
        enqueueSync(
            SyncQueueItem(
                id = report.id,
                entityType = "report",
                payloadJson = arr.getJSONObject(0).toString(),
                createdAt = report.createdAt
            )
        )
    }

    // --- Offline-Safe Sync Queue (Capped at 500) ---
    fun getPendingSyncCount(): Int {
        val raw = prefs.getString(KEY_SYNC_QUEUE, null) ?: return 0
        return try {
            JSONArray(raw).length()
        } catch (_: Exception) {
            0
        }
    }

    private fun enqueueSync(item: SyncQueueItem) {
        val raw = prefs.getString(KEY_SYNC_QUEUE, null)
        val arr = try {
            if (raw != null) JSONArray(raw) else JSONArray()
        } catch (_: Exception) {
            JSONArray()
        }
        arr.put(JSONObject().apply {
            put("id", item.id)
            put("entityType", item.entityType)
            put("payloadJson", item.payloadJson)
            put("createdAt", item.createdAt)
        })
        val trimmed = JSONArray()
        val start = maxOf(0, arr.length() - MAX_SYNC_QUEUE)
        for (i in start until arr.length()) {
            trimmed.put(arr.get(i))
        }
        prefs.edit().putString(KEY_SYNC_QUEUE, trimmed.toString()).apply()
    }

    /**
     * Structural hook ready for idempotent Supabase upload when cloud backend is connected.
     */
    fun flushPendingSync(): Int {
        // Local-first mode: items remain safely persisted until cloud sync endpoint is attached.
        return getPendingSyncCount()
    }

    fun resetLocalProgress() {
        val editor = prefs.edit()
        editor.remove(KEY_USER_ATTEMPTS)
        editor.remove(KEY_TEST_ATTEMPTS)
        editor.remove(KEY_BOOKMARKS)
        editor.remove(KEY_LAST_PRACTICE)
        editor.remove(KEY_SYNC_QUEUE)
        prefs.all.keys
            .filter { it.startsWith(PREFIX_ACTIVE_TEST) }
            .forEach { editor.remove(it) }
        editor.apply()
    }
}
