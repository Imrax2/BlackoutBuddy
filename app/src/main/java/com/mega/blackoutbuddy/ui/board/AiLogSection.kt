package com.mega.blackoutbuddy.ui.board

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mega.blackoutbuddy.AppGraph
import com.mega.blackoutbuddy.BuildConfig
import com.mega.blackoutbuddy.ai.AiLog
import com.mega.blackoutbuddy.ui.theme.BB
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Team log of every AI call: prompt, response, time. */
@Composable
internal fun AiLogList() {
    val entries by AiLog.entries.collectAsStateWithLifecycle()
    Spacer(Modifier.height(20.dp))
    Text("AI log", style = MaterialTheme.typography.titleMedium)
    Text(
        "Model ${BuildConfig.ANTHROPIC_MODEL} · ${if (AppGraph.ai.hasKey) "key set" else "no key: rule check only"}",
        style = MaterialTheme.typography.bodySmall, color = BB.textDim,
    )
    Spacer(Modifier.height(8.dp))
    if (entries.isEmpty()) Text("No AI calls yet.", style = MaterialTheme.typography.bodySmall, color = BB.textDim)
    val fmt = remember { SimpleDateFormat("HH:mm:ss", Locale.UK) }
    Column {
        entries.take(30).forEach { e ->
            var open by remember(e.at, e.needId) { mutableStateOf(false) }
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(BB.surface)
                    .clickable { open = !open }
                    .padding(10.dp),
            ) {
                Text("${fmt.format(Date(e.at))} · ${e.needId} · ${e.outcome} · ${e.ms} ms", style = MaterialTheme.typography.labelMedium)
                if (open) {
                    Text("Prompt", style = MaterialTheme.typography.labelSmall, color = BB.textDim)
                    Text(e.prompt, style = MaterialTheme.typography.bodySmall)
                    Text("Response", style = MaterialTheme.typography.labelSmall, color = BB.textDim)
                    Text(e.response, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}
