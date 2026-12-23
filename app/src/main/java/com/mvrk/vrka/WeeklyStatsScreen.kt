package com.mvrk.vrka

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
internal fun WeeklyStatsScreen(
    loadStats: suspend () -> WeeklyStats,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)
    var stats by remember { mutableStateOf<WeeklyStats?>(null) }
    LaunchedEffect(Unit) {
        stats = runCatching { loadStats() }.getOrNull()
    }
    val unknown = "—"
    val formatter = remember { DateTimeFormatter.ofPattern("EEE, d MMM", Locale.getDefault()) }
    val dates = stats?.days?.map { it.date }
        ?: (WeeklyStatsPolicy.DAY_COUNT - 1 downTo 0).map { LocalDate.now().minusDays(it.toLong()) }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
        ) {
            IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                Icon(
                    painter = painterResource(R.drawable.ic_chevron_left),
                    contentDescription = stringResource(R.string.settings_back),
                    tint = VrkaTokens.AccentLight,
                    modifier = Modifier.size(24.dp),
                )
            }
            Text(
                text = stringResource(R.string.weekly_stats_title),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = VrkaTokens.TextPrimary,
                modifier = Modifier.padding(start = 4.dp),
            )
        }

        LazyColumn(
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            item(key = "weekly_total") {
                VrkaCard {
                    Text(
                        text = stringResource(R.string.weekly_stats_total),
                        style = MaterialTheme.typography.labelMedium,
                        color = VrkaTokens.TextTertiary,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(24.dp),
                    ) {
                        WeeklyMetric(
                            label = stringResource(R.string.weekly_stats_downloads),
                            value = stats?.totalDownloads?.toString() ?: unknown,
                        )
                        WeeklyMetric(
                            label = stringResource(R.string.weekly_stats_size),
                            value = stats?.totalBytes?.let { formatDownloadBytes(it) } ?: unknown,
                        )
                    }
                }
            }
            items(dates, key = { it.toString() }) { date ->
                val day = stats?.days?.firstOrNull { it.date == date }
                VrkaCard(contentPadding = 14.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = date.format(formatter),
                            style = MaterialTheme.typography.bodyLarge,
                            color = VrkaTokens.TextPrimary,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = listOf(
                                day?.downloadCount?.toString() ?: unknown,
                                day?.totalBytes?.let { formatDownloadBytes(it) } ?: unknown,
                            ).joinToString(" · "),
                            style = MaterialTheme.typography.bodyMedium,
                            color = VrkaTokens.TextSecondary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WeeklyMetric(label: String, value: String) {
    Column {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = VrkaTokens.TextPrimary,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = VrkaTokens.TextSecondary,
        )
    }
}
