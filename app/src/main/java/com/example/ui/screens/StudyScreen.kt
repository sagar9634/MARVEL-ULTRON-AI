package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.BookmarkAdded
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.engine.McqQuestion
import com.example.engine.StudyMode
import com.example.engine.StudySubject
import com.example.ui.components.FormattedAiText
import com.example.ui.components.HudCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.AlloySurfaceHigh
import com.example.ui.theme.CoolSteel
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.GunmetalSurface
import com.example.ui.theme.HudHairline
import com.example.ui.theme.MoltenOrange
import com.example.ui.theme.OrangeContainer
import com.example.ui.theme.PlatinumWhite
import com.example.ui.theme.ReactorAmber
import com.example.ui.theme.TelemetryGreen
import com.example.ui.theme.TelemetryGreenContainer
import com.example.ui.theme.UltronCrimson
import com.example.ui.viewmodel.UltronMainState
import com.example.ui.viewmodel.UltronViewModel

@Composable
fun StudyScreen(
    state: UltronMainState,
    viewModel: UltronViewModel,
    onVoiceAsk: () -> Unit,
    modifier: Modifier = Modifier
) {
    val st = state.studyState

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp)
    ) {
        item {
            Column {
                Text(
                    text = "STUDY ASSISTANT",
                    style = MaterialTheme.typography.headlineLarge,
                    color = PlatinumWhite
                )
                Text(
                    text = "TUTOR • MCQ • NOTES • CODE EXPLAINER",
                    style = MaterialTheme.typography.labelSmall,
                    color = MoltenOrange
                )
            }
        }

        // Subject selector
        item {
            SectionHeader(title = "Subject", icon = Icons.Filled.School)
            Spacer(modifier = Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(StudySubject.entries) { subject ->
                    val selected = st.subject == subject
                    FilterChip(
                        selected = selected,
                        onClick = { viewModel.selectStudySubject(subject) },
                        label = { Text(subject.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CrimsonContainer,
                            selectedLabelColor = PlatinumWhite,
                            containerColor = AlloySurfaceHigh,
                            labelColor = CoolSteel
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = HudHairline,
                            selectedBorderColor = UltronCrimson
                        ),
                        modifier = Modifier.testTag("subject_${subject.name.lowercase()}")
                    )
                }
            }
        }

        // Mode selector
        item {
            SectionHeader(title = "Study Mode", icon = Icons.Filled.School)
            Spacer(modifier = Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(StudyMode.entries) { mode ->
                    val selected = st.mode == mode
                    FilterChip(
                        selected = selected,
                        onClick = { viewModel.selectStudyMode(mode) },
                        label = { Text(mode.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = OrangeContainer,
                            selectedLabelColor = ReactorAmber,
                            containerColor = AlloySurfaceHigh,
                            labelColor = CoolSteel
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = HudHairline,
                            selectedBorderColor = MoltenOrange
                        ),
                        modifier = Modifier.testTag("mode_${mode.name.lowercase()}")
                    )
                }
            }
        }

        // Prompt box with Voice + Generate
        item {
            HudCard(accentBorder = true) {
                OutlinedTextField(
                    value = st.prompt,
                    onValueChange = { viewModel.updateStudyPrompt(it) },
                    label = { Text("Ask a topic, paste code, or math expression") },
                    placeholder = {
                        Text(
                            when (st.subject) {
                                StudySubject.JAVA -> "e.g. Explain Java inheritance with example"
                                StudySubject.PYTHON -> "e.g. Explain decorators in Python"
                                StudySubject.PHP_LARAVEL -> "e.g. Laravel MVC request lifecycle"
                                StudySubject.DBMS -> "e.g. Compare 2NF vs 3NF normalization"
                                StudySubject.MATHEMATICS -> "e.g. (25 * 45) + sqrt(144)"
                            }
                        )
                    },
                    minLines = 2,
                    maxLines = 4,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = UltronCrimson,
                        unfocusedBorderColor = HudHairline,
                        focusedTextColor = PlatinumWhite,
                        unfocusedTextColor = PlatinumWhite
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("study_prompt_input")
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onVoiceAsk,
                        modifier = Modifier.testTag("study_mic_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Mic,
                            contentDescription = "Ask study question by voice",
                            tint = MoltenOrange
                        )
                    }
                    Button(
                        onClick = { viewModel.runStudyQuery() },
                        enabled = !st.isLoading,
                        colors = ButtonDefaults.buttonColors(containerColor = UltronCrimson),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("study_generate_button")
                    ) {
                        if (st.isLoading) {
                            CircularProgressIndicator(
                                color = PlatinumWhite,
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text("Generate ${st.mode.label}")
                        }
                    }
                }
            }
        }

        if (!st.errorMessage.isNullOrBlank()) {
            item {
                HudCard {
                    Text(st.errorMessage, color = UltronCrimson, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }

        if (st.output.isNotBlank()) {
            item {
                HudCard(accentBorder = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = st.sourceLabel.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = ReactorAmber,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            onClick = { viewModel.saveCurrentStudyOutput() },
                            border = BorderStroke(1.dp, MoltenOrange),
                            modifier = Modifier.testTag("save_study_note_button")
                        ) {
                            Icon(
                                imageVector = if (st.savedConfirmation) {
                                    Icons.Filled.BookmarkAdded
                                } else {
                                    Icons.Filled.BookmarkAdd
                                },
                                contentDescription = null,
                                tint = MoltenOrange,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (st.savedConfirmation) "Saved" else "Save Note",
                                color = PlatinumWhite
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    FormattedAiText(rawText = st.output)
                }
            }
        }

        if (st.mcqs.isNotEmpty()) {
            item {
                val answered = st.selectedAnswers.size
                val correct = st.mcqs.indices.count { i ->
                    st.selectedAnswers[i] == st.mcqs[i].correctIndex
                }
                SectionHeader(
                    title = "Interactive Quiz",
                    icon = Icons.Filled.CheckCircle,
                    trailingText = "SCORE $correct/$answered"
                )
            }
            items(st.mcqs.size) { index ->
                McqCard(
                    index = index,
                    question = st.mcqs[index],
                    selectedOption = st.selectedAnswers[index],
                    onSelect = { opt -> viewModel.selectMcqOption(index, opt) }
                )
            }
        }
    }
}

@Composable
private fun McqCard(
    index: Int,
    question: McqQuestion,
    selectedOption: Int?,
    onSelect: (Int) -> Unit
) {
    HudCard {
        Text(
            text = "Q${index + 1}. ${question.question}",
            style = MaterialTheme.typography.titleMedium,
            color = PlatinumWhite
        )
        Spacer(modifier = Modifier.height(10.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            question.options.forEachIndexed { optIdx, option ->
                val isSelected = selectedOption == optIdx
                val isCorrect = optIdx == question.correctIndex
                val revealed = selectedOption != null

                val bgColor = when {
                    revealed && isCorrect -> TelemetryGreenContainer
                    revealed && isSelected && !isCorrect -> CrimsonContainer
                    else -> GunmetalSurface
                }
                val borderColor = when {
                    revealed && isCorrect -> TelemetryGreen
                    revealed && isSelected && !isCorrect -> UltronCrimson
                    else -> HudHairline
                }

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelect(optIdx) }
                        .testTag("mcq_${index}_opt_$optIdx"),
                    shape = RoundedCornerShape(10.dp),
                    color = bgColor,
                    border = BorderStroke(1.dp, borderColor)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${('A' + optIdx)}. $option",
                            style = MaterialTheme.typography.bodyMedium,
                            color = PlatinumWhite,
                            modifier = Modifier.weight(1f)
                        )
                        if (revealed && isCorrect) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = "Correct answer",
                                tint = TelemetryGreen,
                                modifier = Modifier.size(18.dp)
                            )
                        } else if (revealed && isSelected && !isCorrect) {
                            Icon(
                                imageVector = Icons.Outlined.Cancel,
                                contentDescription = "Incorrect answer",
                                tint = UltronCrimson,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
        if (selectedOption != null && question.explanation.isNotBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Explanation: ${question.explanation}",
                style = MaterialTheme.typography.bodySmall,
                color = ReactorAmber
            )
        }
    }
}
