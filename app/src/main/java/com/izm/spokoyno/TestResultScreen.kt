package com.izm.spokoyno

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.izm.spokoyno.data.local.AppDatabase
import com.izm.spokoyno.data.local.TestResultEntity
import com.izm.spokoyno.network.ScaleDto

@Composable
fun TestResultScreen(
    resultId: Int,
    onGoToTests: () -> Unit,
    onGoToHistory: () -> Unit
) {
    val context = LocalContext.current
    val db = AppDatabase.getDatabase(context)

    var result by remember { mutableStateOf<TestResultEntity?>(null) }
    var radarAxes by remember { mutableStateOf<List<RadarAxis>>(emptyList()) }

    LaunchedEffect(resultId) {
        val r = db.testResultDao().getResultById(resultId)
        result = r
        if (r != null) {
            val test = db.testDao().getTestById(r.testId)
            if (test != null) {
                val scaleType = object : TypeToken<List<ScaleDto>>() {}.type
                val scales: List<ScaleDto> = try {
                    Gson().fromJson(test.scalesJson, scaleType)
                } catch (_: Exception) { emptyList() }

                val scoreType = object : TypeToken<Map<String, Int>>() {}.type
                val scores: Map<String, Int> = try {
                    Gson().fromJson(r.scaleScoresJson, scoreType)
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

    if (result == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(stringResource(R.string.screen_result_title), style = MaterialTheme.typography.headlineMedium)
        Spacer(modifier = Modifier.height(16.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "${result?.totalScore ?: 0}",
                    style = MaterialTheme.typography.displayLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(stringResource(R.string.points_word), style = MaterialTheme.typography.titleMedium)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (radarAxes.isNotEmpty()) {
            RadarChart(axes = radarAxes, modifier = Modifier.fillMaxWidth())
        }

        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = result?.interpretation ?: stringResource(R.string.interpretation_missing),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(24.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(onClick = onGoToTests, modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.to_tests))
            }
            OutlinedButton(onClick = onGoToHistory, modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.to_history))
            }
        }
    }
}
