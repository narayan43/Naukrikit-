package com.naukrikit.data

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/** The two repositories, made once for the whole app. */
object Nk {
    private var started = false
    lateinit var content: ContentRepository
        private set
    private val studentState = MutableStateFlow<StudentRepository?>(null)
    /** null for a moment at start, while the student's files are read. */
    val student: StateFlow<StudentRepository?> get() = studentState

    @Synchronized
    fun start(context: Context) {
        if (started) return
        started = true
        val app = context.applicationContext
        content = ContentRepository(app)
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch { studentState.value = StudentRepository(app) }
    }
}
