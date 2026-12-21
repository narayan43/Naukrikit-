package com.naukrikit.data

import android.content.Context
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.naukrikit.core.Catalog
import com.naukrikit.core.CsvContent
import com.naukrikit.core.NoteFile
import com.naukrikit.core.Question
import com.naukrikit.core.TestFile
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface LoadState<out T> {
    data object Loading : LoadState<Nothing>
    data class Failed(val message: String) : LoadState<Nothing>
    data class Ready<out T>(val value: T) : LoadState<T>
}

/** The questions, tests, notes and pictures. Later they can come from the internet: then only this class changes. */
class ContentRepository(context: Context) {
    private val app = context.applicationContext

    @OptIn(ExperimentalCoroutinesApi::class)
    private val io = Dispatchers.IO.limitedParallelism(1)
    private val scope = CoroutineScope(SupervisorJob() + io)
    private val csv = CsvContent { name -> app.assets.open("content/$name").use { it.readBytes().decodeToString() } }

    private val catalogState = MutableStateFlow<LoadState<Catalog>>(LoadState.Loading)
    val catalog: StateFlow<LoadState<Catalog>> get() = catalogState
    private val questionState = MutableStateFlow<LoadState<Map<String, Question>>>(LoadState.Loading)
    val questions: StateFlow<LoadState<Map<String, Question>>> get() = questionState

    init { load() }

    fun retry() = load()

    private fun load() {
        if (catalogState.value !is LoadState.Ready) catalogState.value = LoadState.Loading
        if (questionState.value !is LoadState.Ready) questionState.value = LoadState.Loading
        scope.launch {
            catalogState.value = attempt { csv.catalog }
            questionState.value = attempt { csv.questions }
        }
    }

    private fun <T> attempt(read: () -> T): LoadState<T> =
        try { LoadState.Ready(read()) } catch (e: Exception) { LoadState.Failed(e.message ?: e.toString()) }

    suspend fun test(id: String): TestFile? = withContext(io) { csv.test(id) }
    suspend fun allQuestions(): Map<String, Question> = withContext(io) { csv.questions }
    suspend fun note(chapterId: String): NoteFile? = withContext(io) { csv.note(chapterId) }

    private val pictures = LruCache<String, ImageBitmap>(60)
    fun cachedPicture(file: String): ImageBitmap? = pictures.get(file)
    suspend fun picture(file: String): ImageBitmap? = pictures.get(file) ?: withContext(Dispatchers.IO) {
        try {
            app.assets.open("images/$file").use { BitmapFactory.decodeStream(it) }?.asImageBitmap()?.also { pictures.put(file, it) }
        } catch (e: java.io.IOException) {
            null
        }
    }
}
