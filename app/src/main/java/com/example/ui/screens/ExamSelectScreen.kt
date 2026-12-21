package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ContentService
import com.example.ui.components.*
import com.example.ui.theme.*

@Composable
fun ExamSelectScreen(
    currentSelectedIds: List<String>,
    onBack: () -> Unit,
    onSave: (List<String>) -> Unit
) {
    BackHandler { onBack() }

    val nk = LocalNkColors.current
    val allExams = remember { ContentService.getCatalogExams() }
    val draftIds = remember { mutableStateListOf<String>().apply { addAll(currentSelectedIds) } }
    var query by remember { mutableStateOf("") }
    var activeCategory by remember { mutableStateOf("All") }

    val categories = remember(allExams) {
        listOf("All", "Railway", "SSC", "Police", "State")
    }

    val filtered = remember(allExams, query, activeCategory) {
        allExams.filter { exam ->
            val matchCat = activeCategory == "All" || exam.category.equals(activeCategory, ignoreCase = true)
            val q = query.trim()
            val matchQ = q.isEmpty() ||
                exam.name.contains(q, ignoreCase = true) ||
                exam.shortName.contains(q, ignoreCase = true) ||
                exam.category.contains(q, ignoreCase = true)
            matchCat && matchQ
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(nk.bg)
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("exam_select_back")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = nk.textPrimary)
                }
                Text(
                    text = "Select Exams",
                    color = nk.textPrimary,
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(NkOrangeStart.copy(alpha = 0.18f))
                    .border(1.dp, NkOrangeStart.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Text(
                    text = "${draftIds.size} Selected",
                    color = NkOrangeStart,
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
            }
        }

        // Search & Category Filter Card
        NkCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search exams (RRB, SSC CGL, UP Police...)", fontSize = 13.sp) },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = nk.textMuted) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("exam_search_input")
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    categories.forEach { cat ->
                        val active = activeCategory == cat
                        val count = if (cat == "All") allExams.size else allExams.count { it.category == cat }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) NkOrangeStart else nk.recessed)
                                .border(1.dp, if (active) NkOrangeStart else nk.border, RoundedCornerShape(10.dp))
                                .clickable { activeCategory = cat }
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = "$cat ($count)",
                                color = if (active) Color.White else nk.textSecondary,
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (filtered.isEmpty()) {
                item {
                    EmptyState(
                        title = "No matching exams",
                        subtitle = "कृपया अन्य कीवर्ड या श्रेणी चुनें।",
                        actionLabel = "Show All Exams",
                        onAction = {
                            query = ""
                            activeCategory = "All"
                        }
                    )
                }
            } else {
                items(filtered, key = { it.id }) { exam ->
                    val isSelected = exam.id in draftIds
                    NkCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("exam_option_${exam.id}"),
                        elevated = isSelected,
                        borderColor = if (isSelected) NkOrangeStart else nk.border,
                        onClick = {
                            if (isSelected) draftIds.remove(exam.id) else draftIds.add(exam.id)
                        }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            ExamBadge(
                                exam = exam,
                                size = ExamBadgeSize.SM,
                                subtitle = "${exam.category} • ${exam.papersCount} Papers • ${exam.totalQuestions} Qs",
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(10.dp))
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(if (isSelected) NkOrangeStart else nk.recessed)
                                    .border(1.dp, if (isSelected) NkOrangeStart else nk.border, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isSelected) Icons.Filled.Check else Icons.Filled.Add,
                                    contentDescription = if (isSelected) "Selected" else "Add exam",
                                    tint = if (isSelected) Color.White else nk.textPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Sticky Bottom CTA
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(nk.surface)
                .border(1.dp, nk.border)
                .padding(16.dp)
        ) {
            OrangeGradientButton(
                text = "Save & Continue (${draftIds.size})",
                enabled = draftIds.isNotEmpty(),
                onClick = { onSave(draftIds.toList()) },
                modifier = Modifier.fillMaxWidth(),
                testTag = "save_selected_exams_btn"
            )
        }
    }
}
