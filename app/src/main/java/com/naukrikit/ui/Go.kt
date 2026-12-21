package com.naukrikit.ui

import android.net.Uri
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.lifecycle.Lifecycle
import androidx.navigation.NavHostController

val LocalGo = staticCompositionLocalOf<Go> { error("No navigation yet") }

/** Opens screens. The only place that knows how routes are written. */
class Go(private val nav: NavHostController) {
    /** False while another screen is opening, so a double tap does not open two. */
    private fun ready() = nav.currentBackStackEntry?.lifecycle?.currentState == Lifecycle.State.RESUMED

    private fun to(route: String) { if (ready()) nav.navigate(route) }
    private fun query(vararg args: Pair<String, String?>): String =
        args.filter { !it.second.isNullOrEmpty() }.joinToString("&") { "${it.first}=${Uri.encode(it.second)}" }.let { if (it.isEmpty()) "" else "?$it" }

    fun back() { if (ready() && nav.previousBackStackEntry != null) nav.popBackStack() }
    fun home() { nav.popBackStack("home", inclusive = false) }

    /** The five main pages: Back from them goes to Home. */
    fun main(route: String) {
        if (route == "home") home()
        else nav.navigate(route) { popUpTo("home"); launchSingleTop = true }
    }

    fun onboarding() = to("onboarding")
    fun tests() = to("tests")
    fun exam(id: String, tab: String? = null) = to("exam/${Uri.encode(id)}" + query("tab" to tab))
    fun papers() = to("papers")
    fun test(id: String) = to("test/${Uri.encode(id)}")
    fun result(attemptId: String) = to("result/${Uri.encode(attemptId)}")
    /** After Submit: the test itself leaves the back stack. */
    fun resultAfterTest(attemptId: String) = nav.navigate("result/${Uri.encode(attemptId)}") { popUpTo(TEST) { inclusive = true } }
    fun practice(exam: String? = null, subject: String? = null, chapter: String? = null, due: Boolean = false, set: String? = null) =
        to("practice" + query("exam" to exam, "subject" to subject, "chapter" to chapter, "due" to if (due) "1" else null, "set" to set))
    fun study(exam: String? = null, subject: String? = null) = to("study" + query("exam" to exam, "subject" to subject))
    fun note(exam: String, chapter: String) = to("note/${Uri.encode(exam)}/${Uri.encode(chapter)}")
    fun analysis() = to("analysis")
    fun saved(tab: String? = null) = to("saved" + query("tab" to tab))
    fun history() = to("history")
    fun search() = to("search")
    fun profile() = to("profile")
    fun legal(page: String) = to("legal/$page")
    fun drills() = to("drills")

    companion object {
        const val EXAM = "exam/{examId}?tab={tab}"
        const val TEST = "test/{testId}"
        const val RESULT = "result/{attemptId}"
        const val PRACTICE = "practice?exam={exam}&subject={subject}&chapter={chapter}&due={due}&set={set}"
        const val STUDY = "study?exam={exam}&subject={subject}"
        const val NOTE = "note/{examId}/{chapterId}"
        const val SAVED = "saved?tab={tab}"
        const val LEGAL = "legal/{page}"
    }
}
