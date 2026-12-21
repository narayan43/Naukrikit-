package com.naukrikit.core

import android.content.Context
import android.util.AtomicFile
import android.util.Log
import java.io.File
import java.io.FileNotFoundException
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.KSerializer

/**
 * The student's data on this phone: one small JSON file per key, written safely (a crash never leaves half a file).
 * Screens read `flow` and never open files themselves. Make ONE store for the whole app.
 */
class JsonStore(context: Context) {
    private val dir = File(context.filesDir, "nk2").apply { mkdirs() }
    private val keys = ConcurrentHashMap<String, Key<*>>()

    @OptIn(ExperimentalCoroutinesApi::class)
    private val writer = CoroutineScope(SupervisorJob() + Dispatchers.IO.limitedParallelism(1))

    inner class Key<T>(private val name: String, private val type: KSerializer<T>, private val empty: T) {
        private val file = AtomicFile(File(dir, "$name.json"))
        private val state = MutableStateFlow(read())
        val flow: StateFlow<T> get() = state
        val value: T get() = state.value

        private fun read(): T = try {
            NkJson.decodeFromString(type, file.readFully().decodeToString())
        } catch (e: FileNotFoundException) {
            empty
        } catch (e: Exception) {
            Log.w("JsonStore", "Could not read $name", e)
            empty
        }

        /** Changes the value now, and the file just after. Safe from any thread. */
        fun update(change: (T) -> T) {
            synchronized(this) { state.value = change(state.value) }
            writer.launch { save() }
        }
        fun set(v: T) = update { v }

        private fun save() {
            val out = file.startWrite()
            try {
                out.write(NkJson.encodeToString(type, state.value).encodeToByteArray())
                file.finishWrite(out)
            } catch (e: Exception) {
                file.failWrite(out)
                Log.w("JsonStore", "Could not save $name", e)
            }
        }
        internal fun clear() {
            synchronized(this) { state.value = empty }
            writer.launch { file.delete() }
        }
    }

    /** Asking twice for the same name gives the same Key. The first call reads the file, so make it on a background thread. */
    @Suppress("UNCHECKED_CAST")
    fun <T> key(name: String, type: KSerializer<T>, empty: T): Key<T> =
        synchronized(keys) { keys.getOrPut(name) { Key(name, type, empty) } as Key<T> }

    /** Log out or delete account: everything on this phone goes. Every Key must have been made before this is called. */
    fun clearAll() {
        synchronized(keys) { keys.values.forEach { it.clear() } }
    }
}
