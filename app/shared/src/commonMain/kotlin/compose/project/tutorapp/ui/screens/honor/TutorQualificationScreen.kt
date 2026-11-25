package compose.project.tutorapp.ui.screens.honor

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import compose.project.tutorapp.domain.model.UserRole
import compose.project.tutorapp.presentation.AppState
import compose.project.tutorapp.ui.components.*

data class QualificationQuestion(
    val id: Int,
    val questionText: String,
    val requiredAnswer: Boolean
)

private val qualificationQuestions = listOf(
    QualificationQuestion(1, "Are you currently an active, enrolled student at University of Baguio?", requiredAnswer = true),
    QualificationQuestion(2, "Do you have a grade/GPA of 85% or higher in the subjects you intend to tutor?", requiredAnswer = true),
    QualificationQuestion(3, "Are you able to commit at least 2 to 4 hours per week for tutoring sessions?", requiredAnswer = true),
    QualificationQuestion(4, "Have you ever been subject to academic probation or disciplinary action at UB?", requiredAnswer = false)
)

@Composable
fun TutorQualificationScreen(
    state: AppState,
    errorMessage: String,
    onPassed: () -> Unit,
    onFailed: (String) -> Unit
) {
    val userAnswers = remember { mutableStateMapOf<Int, Boolean>() }

    PageContent {
        InfoPanel(
            title = "Peer Tutor Qualification Form",
            message = "To ensure quality tutoring at University of Baguio, please answer the screening questions below. All criteria must be satisfied to qualify as a peer tutor."
        )

        qualificationQuestions.forEach { item ->
            OutlinedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "${item.id}. ${item.questionText}",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilterChip(
                            selected = userAnswers[item.id] == true,
                            onClick = { userAnswers[item.id] = true },
                            label = { Text("YES", fontWeight = FontWeight.Bold) }
                        )
                        FilterChip(
                            selected = userAnswers[item.id] == false,
                            onClick = { userAnswers[item.id] = false },
                            label = { Text("NO", fontWeight = FontWeight.Bold) }
                        )
                    }
                }
            }
        }

        if (errorMessage.isNotBlank()) {
            ErrorText(errorMessage)
        }

        Button(
            onClick = {
                if (userAnswers.size < qualificationQuestions.size) {
                    onFailed("Please answer all 4 qualification questions before submitting.")
                    return@Button
                }

                val passedAll = qualificationQuestions.all { q ->
                    userAnswers[q.id] == q.requiredAnswer
                }

                if (passedAll) {
                    state.selectRole(UserRole.TUTOR)
                    onPassed()
                } else {
                    onFailed("Access Restricted: You do not meet the minimum qualification criteria required to become a UB Peer Tutor.")
                }
            },
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(26.dp)
        ) {
            Text("Submit Qualification Form", fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
    }
}
