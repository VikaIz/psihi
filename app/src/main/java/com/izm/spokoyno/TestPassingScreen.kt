package com.izm.spokoyno

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.izm.spokoyno.data.local.AppDatabase
import com.izm.spokoyno.data.local.QuestionEntity
import com.izm.spokoyno.data.local.QuestionOptionEntity
import com.izm.spokoyno.data.local.TestResultEntity
import com.izm.spokoyno.network.InterpretationDto
import kotlinx.coroutines.launch

@Composable
fun TestPassingScreen(testId: Int, onTestFinished: (Int) -> Unit) {
    val context = LocalContext.current
    val db = AppDatabase.getDatabase(context)
    val scope = rememberCoroutineScope()

    var questions by remember { mutableStateOf<List<QuestionEntity>>(emptyList()) }
    var currentIndex by remember { mutableIntStateOf(0) }
    var options by remember { mutableStateOf<List<QuestionOptionEntity>>(emptyList()) }

    // Теперь храним ID выбранной опции для каждого вопроса
    val selectedOptions = remember { mutableStateMapOf<Int, QuestionOptionEntity>() }

    LaunchedEffect(testId) {
        questions = db.questionDao().getQuestionsForTest(testId)
        if (questions.isNotEmpty()) {
            options = db.questionOptionDao().getOptionsForQuestion(questions[0].id)
        }
    }

    fun nextQuestion() {
        if (currentIndex < questions.size - 1) {
            currentIndex++
            scope.launch {
                options = db.questionOptionDao().getOptionsForQuestion(questions[currentIndex].id)
            }
        } else {
            scope.launch {
                // 1. Считаем общий балл
                val totalScore = selectedOptions.values.sumOf { it.score }

                // 2. Считаем баллы по trait
                val scaleScores = mutableMapOf<String, Int>()
                selectedOptions.values.forEach { opt ->
                    if (opt.trait.isNotEmpty()) {
                        scaleScores[opt.trait] = (scaleScores[opt.trait] ?: 0) + opt.score
                    }
                }
                val scaleScoresJson = Gson().toJson(scaleScores)

                // 3. Подбираем интерпретацию
                val testEntity = db.testDao().getTestById(testId)
                var interpretationText = context.getString(R.string.score_label, totalScore)

                if (testEntity != null) {
                    try {
                        val type = object : TypeToken<List<InterpretationDto>>() {}.type
                        val interpretations: List<InterpretationDto> =
                            Gson().fromJson(testEntity.interpretationsJson, type)

                        val matched = interpretations.firstOrNull { totalScore in it.min..it.max }
                        if (matched != null) {
                            interpretationText = matched.text
                        }
                    } catch (_: Exception) {}
                }

                // 4. Сохраняем результат
                val result = TestResultEntity(
                    userId = 1,
                    testId = testId,
                    date = System.currentTimeMillis(),
                    totalScore = totalScore,
                    interpretation = interpretationText,
                    scaleScoresJson = scaleScoresJson
                )

                val newId = db.testResultDao().insertResult(result)
                onTestFinished(newId.toInt())
            }
        }
    }

    if (questions.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    val currentQuestion = questions[currentIndex]

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        LinearProgressIndicator(
            progress = { (currentIndex + 1).toFloat() / questions.size.toFloat() },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = stringResource(R.string.question_progress, currentIndex + 1, questions.size),
            style = MaterialTheme.typography.labelLarge
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = currentQuestion.text,
            style = MaterialTheme.typography.titleLarge
        )

        Spacer(modifier = Modifier.height(24.dp))

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(options) { option ->
                // ИСПРАВЛЕНО: сравниваем по уникальному ID, а не по баллу
                val isSelected = selectedOptions[currentQuestion.id]?.id == option.id

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            selectedOptions[currentQuestion.id] = option
                        },
                    colors = CardDefaults.cardColors(
                        containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Text(
                        text = option.text,
                        modifier = Modifier.padding(16.dp),
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        Button(
            onClick = { nextQuestion() },
            enabled = selectedOptions.containsKey(currentQuestion.id),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(stringResource(if (currentIndex < questions.size - 1) R.string.next_question else R.string.btn_finish_test))
        }
    }
}
