package cl.topingames.topinplay.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import cl.topingames.topinplay.core.MediaEntry

@Composable
fun ChannelsScreen(
    state: ChannelsState,
    onBack: () -> Unit,
    onPlay: (MediaEntry) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(state.items, query) {
        if (query.isBlank()) {
            state.items
        } else {
            state.items.filter {
                it.name.contains(query, ignoreCase = true) ||
                    (it.group?.contains(query, ignoreCase = true) ?: false)
            }
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("‹ Volver") }
            Text(state.source?.name ?: "", style = MaterialTheme.typography.titleLarge)
        }
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            label = { Text("Buscar") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        when {
            state.loading -> CircularProgressIndicator(Modifier.padding(24.dp))
            state.error != null -> Text(
                "Error: ${state.error}",
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(top = 16.dp),
            )
            state.items.isEmpty() -> Text(
                "La lista no tiene elementos.",
                modifier = Modifier.padding(top = 16.dp),
            )
            else -> LazyColumn {
                items(filtered) { entry ->
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clickable { onPlay(entry) }
                            .padding(vertical = 12.dp),
                    ) {
                        Text(entry.name, style = MaterialTheme.typography.bodyLarge)
                        val group = entry.group
                        if (group != null) {
                            Text(group, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}
