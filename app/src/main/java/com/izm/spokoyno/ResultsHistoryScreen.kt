package com.izm.spokoyno

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.izm.spokoyno.data.dao.TestResultWithTitle
import com.izm.spokoyno.data.local.AppDatabase
import com.izm.spokoyno.network.ScaleDto
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ResultsHistoryScreen() {
    val context = LocalContext.current
    val db = AppDatabase.getDatabase(context)
    val scope = rememberCoroutineScope()

    val results by db.testResultDao().getAllResultsWithTitles().collectAsState(initial = emptyList())

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(stringResource(R.string.screen_history_title), style = MaterialTheme.typography.titleLarge)
            if (results.isNotEmpty()) {
                TextButton(onClick = { scope.launch { db.testResultDao().clearHistory() } }) {
                    Text(stringResource(R.string.clear), color = MaterialTheme.colorScheme.error)
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        LazyColumn {
            items(results) { result ->
                HistoryCard(result = result, db = db)
            }
        }
    }
}

@Composable
fun HistoryCard(result: TestResultWithTitle, db: AppDatabase) {
    var expanded by remember { mutableStateOf(false) }
    var radarAxes by remember { mutableStateOf<List<RadarAxis>>(emptyList()) }

    LaunchedEffect(expanded) {
        if (expanded && radarAxes.isEmpty()) {
            val test = db.testDao().getTestById(result.testId)
            if (test != null) {
                val scaleType = object : TypeToken<List<ScaleDto>>() {}.type
                val scales: List<ScaleDto> = try {
                    Gson().fromJson(test.scalesJson, scaleType)
                } catch (_: Exception) { emptyList() }

                val scoreType = object : TypeToken<Map<String, Int>>() {}.type
                val scores: Map<String, Int> = try {
                    Gson().fromJson(result.scaleScoresJson, scoreType)
                } catch (_: Exception) { emptyMap() }

                radarAxes = scales.map { s ->
                    RadarAxis(
                        label = s.label,
                        value = (scores[s.key] ?: 0).toFloat(),
                        maxValue = s.max.toFloat()
                    )
                }
            }
        }
    }

    val dateStr = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()).format(Date(result.date))

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clickable { expanded = !expanded }
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Используем fallback, если название теста отсутствует
            Text(
                text = result.testTitle ?: stringResource(R.string.unknown_test),
                style = MaterialTheme.typography.titleMedium
            )
            Text(stringResource(R.string.date_label, dateStr))
            Text(stringResource(R.string.points_label, result.totalScore))
            Text(stringResource(R.string.assessment_label, result.interpretation))

            if (!expanded) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.tap_for_chart),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }

            if (expanded && radarAxes.isNotEmpty()) {
                Spacer(modifier = Modifier.height(16.dp))
                RadarChart(axes = radarAxes, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}
