package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.ContentService
import com.example.model.NotePage
import com.example.ui.theme.*

@Composable
fun NotesModal(
    chapterId: String,
    targetPageNumber: Int = 1,
    initialMode: String = "Doc", // "PDF" | "Doc"
    onDismiss: () -> Unit,
    onPracticeChapter: ((String) -> Unit)? = null
) {
    val nk = LocalNkColors.current
    val chapter = remember(chapterId) { ContentService.getChapterById(chapterId) }
    val notes = remember(chapterId) { ContentService.getNotesForChapter(chapterId) }
    var viewMode by remember { mutableStateOf(initialMode) }
    val listState = rememberLazyListState()

    LaunchedEffect(notes, targetPageNumber) {
        val idx = notes.indexOfFirst { it.pageNumber == targetPageNumber }.coerceAtLeast(0)
        if (idx > 0) listState.animateScrollToItem(idx)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.88f),
            shape = RoundedCornerShape(20.dp),
            color = nk.surface,
            border = androidx.compose.foundation.BorderStroke(1.dp, nk.border)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(nk.surfaceElevated)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = chapter?.nameHindi ?: "कॉन्सेप्ट नोट्स",
                            color = nk.textPrimary,
                            fontFamily = DevanagariFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                        Text(
                            text = "${notes.size} Pages • ${if (viewMode == "PDF") "PDF Print View" else "Interactive Doc View"}",
                            color = nk.textMuted,
                            fontFamily = InterFontFamily,
                            fontSize = 12.sp
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        listOf("PDF", "Doc").forEach { mode ->
                            val active = viewMode == mode
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (active) NkOrangeStart else nk.recessed)
                                    .clickable { viewMode = mode }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = mode,
                                    color = if (active) Color.White else nk.textMuted,
                                    fontFamily = InterFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("close_notes_modal")
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = "Close notes", tint = nk.textPrimary)
                        }
                    }
                }

                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    itemsIndexed(notes) { _, page ->
                        NotePageCard(page = page, isPdfMode = viewMode == "PDF")
                    }
                }

                if (onPracticeChapter != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(nk.surfaceElevated)
                            .padding(14.dp)
                    ) {
                        OrangeGradientButton(
                            text = "Practice This Chapter →",
                            onClick = {
                                onDismiss()
                                onPracticeChapter(chapterId)
                            },
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "notes_practice_chapter_btn"
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NotePageCard(page: NotePage, isPdfMode: Boolean) {
    val nk = LocalNkColors.current
    val cardBg = if (isPdfMode) Color(0xFFFFFBEB) else nk.recessed
    val cardText = if (isPdfMode) Color(0xFF0F172A) else nk.textPrimary
    val subText = if (isPdfMode) Color(0xFF334155) else nk.textSecondary

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(cardBg)
            .border(1.dp, if (isPdfMode) NkGold else nk.border, RoundedCornerShape(14.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Page ${page.pageNumber}",
                color = NkOrangeStart,
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp
            )
            Text(
                text = page.questionTypes.joinToString(" • "),
                color = if (isPdfMode) Color(0xFF475569) else nk.textMuted,
                fontFamily = InterFontFamily,
                fontSize = 11.sp
            )
        }
        Text(
            text = page.titleHindi,
            color = cardText,
            fontFamily = DevanagariFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp
        )

        page.formulas.forEach { f ->
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = f.label,
                    color = NkOrangeStart,
                    fontFamily = DevanagariFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp
                )
                MathText(text = "$$${f.latex}$$", color = cardText)
            }
        }

        MathText(text = page.conceptHindi, color = subText)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(if (isPdfMode) Color(0xFFFEF3C7) else nk.surface)
                .border(1.dp, NkEmerald.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "उदाहरण (Solved Example)",
                color = NkEmerald,
                fontFamily = DevanagariFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp
            )
            MathText(text = page.solvedExample.problemHindi, color = cardText, fontWeight = FontWeight.SemiBold)
            MathText(text = page.solvedExample.stepsHindi, color = subText)
            MathText(text = "**उत्तर:** ${page.solvedExample.answerHindi}", color = NkEmerald)
        }
    }
}

@Composable
fun ReportQuestionModal(
    questionId: String,
    onDismiss: () -> Unit,
    onSubmit: (reasons: List<String>, note: String?) -> Unit
) {
    val nk = LocalNkColors.current
    val allReasons = listOf(
        "Wrong Answer Key",
        "Hindi / LaTeX Formatting Error",
        "Incomplete or Unclear Solution",
        "DI Chart / Table Mismatch",
        "Out of Exam Syllabus"
    )
    val selected = remember { mutableStateListOf<String>() }
    var note by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = nk.surface,
        titleContentColor = nk.textPrimary,
        textContentColor = nk.textSecondary,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.Flag, contentDescription = null, tint = NkRose)
                Text("Report Question ($questionId)", fontFamily = InterFontFamily, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                allReasons.forEach { reason ->
                    val checked = reason in selected
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (checked) NkRose.copy(alpha = 0.14f) else nk.recessed)
                            .border(1.dp, if (checked) NkRose else nk.border, RoundedCornerShape(10.dp))
                            .clickable {
                                if (checked) selected.remove(reason) else selected.add(reason)
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = if (checked) Icons.Filled.CheckBox else Icons.Filled.CheckBoxOutlineBlank,
                            contentDescription = null,
                            tint = if (checked) NkRose else nk.textMuted,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(reason, color = nk.textPrimary, fontFamily = InterFontFamily, fontSize = 13.sp)
                    }
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Optional details", fontFamily = InterFontFamily, fontSize = 12.sp) },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 3
                )
            }
        },
        confirmButton = {
            OrangeGradientButton(
                text = "Submit Report",
                enabled = selected.isNotEmpty(),
                onClick = {
                    onSubmit(selected.toList(), note.trim().takeIf { it.isNotEmpty() })
                    onDismiss()
                },
                testTag = "submit_report_btn"
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = nk.textMuted, fontFamily = InterFontFamily)
            }
        }
    )
}

@Composable
fun LoadingSkeleton(modifier: Modifier = Modifier) {
    val nk = LocalNkColors.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        repeat(3) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(nk.surface)
                    .border(1.dp, nk.border, RoundedCornerShape(16.dp))
            )
        }
    }
}

@Composable
fun EmptyState(
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val nk = LocalNkColors.current
    NkCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Inbox,
                contentDescription = null,
                tint = NkGold,
                modifier = Modifier.size(40.dp)
            )
            Text(
                text = title,
                color = nk.textPrimary,
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                textAlign = TextAlign.Center
            )
            Text(
                text = subtitle,
                color = nk.textMuted,
                fontFamily = DevanagariFontFamily,
                fontSize = 13.sp,
                textAlign = TextAlign.Center
            )
            if (!actionLabel.isNullOrBlank() && onAction != null) {
                Spacer(modifier = Modifier.height(4.dp))
                OrangeGradientButton(text = actionLabel, onClick = onAction)
            }
        }
    }
}

@Composable
fun ErrorState(
    messageHindi: String = "डेटा लोड करने में समस्या आई। कृपया पुनः प्रयास करें।",
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val nk = LocalNkColors.current
    NkCard(
        modifier = modifier.fillMaxWidth(),
        borderColor = NkRose.copy(alpha = 0.5f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(Icons.Filled.ErrorOutline, contentDescription = null, tint = NkRose, modifier = Modifier.size(38.dp))
            Text(
                text = messageHindi,
                color = nk.textPrimary,
                fontFamily = DevanagariFontFamily,
                fontSize = 14.sp,
                textAlign = TextAlign.Center
            )
            OrangeGradientButton(text = "Retry", onClick = onRetry)
        }
    }
}
