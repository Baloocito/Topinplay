package cl.topingames.topinplay.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import cl.topingames.topinplay.core.MediaEntry
import coil.compose.AsyncImage

@Composable
fun ChannelsScreen(
    state: ChannelsState,
    favorites: Set<String>,
    isTv: Boolean,
    onBack: () -> Unit,
    onPlay: (MediaEntry) -> Unit,
    onToggleFavorite: (MediaEntry) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var group by remember { mutableStateOf<String?>(null) }

    val groups = remember(state.items) {
        state.items.mapNotNull { it.group }.distinct().sorted()
    }
    val filtered = remember(state.items, query, group) {
        state.items.filter {
            (group == null || it.group == group) &&
                (
                    query.isBlank() ||
                        it.name.contains(query, ignoreCase = true) ||
                        (it.group?.contains(query, ignoreCase = true) ?: false)
                    )
        }
    }
    val firstFocus = remember { FocusRequester() }

    Column(
        Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("‹ Volver") }
            Text(state.title ?: "", style = MaterialTheme.typography.titleLarge)
        }
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            label = { Text("Buscar") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        if (groups.size > 1) {
            LazyRow(
                Modifier.padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item { GroupChip("Todos", group == null) { group = null } }
                items(groups) { g ->
                    GroupChip(g, group == g) { group = if (group == g) null else g }
                }
            }
        }

        when {
            state.loading -> CircularProgressIndicator(Modifier.padding(24.dp))
            state.error != null -> Text(
                "Error: ${state.error}",
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(top = 16.dp),
            )
            state.items.isEmpty() -> Text(
                if (state.isFavorites) "Aún no tienes favoritos." else "La lista no tiene elementos.",
                modifier = Modifier.padding(top = 16.dp),
            )
            isTv -> {
                Text(
                    "Mantén presionado OK para marcar favorito",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(180.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    itemsIndexed(filtered) { index, entry ->
                        ChannelCard(
                            entry = entry,
                            favorite = entry.url in favorites,
                            modifier = if (index == 0) Modifier.focusRequester(firstFocus) else Modifier,
                            onPlay = { onPlay(entry) },
                            onToggle = { onToggleFavorite(entry) },
                        )
                    }
                }
                LaunchedEffect(filtered.isNotEmpty()) {
                    if (filtered.isNotEmpty()) runCatching { firstFocus.requestFocus() }
                }
            }
            else -> LazyColumn {
                items(filtered) { entry ->
                    ChannelRow(
                        entry = entry,
                        favorite = entry.url in favorites,
                        onPlay = { onPlay(entry) },
                        onToggle = { onToggleFavorite(entry) },
                    )
                }
            }
        }
    }
}

@Composable
private fun GroupChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(50),
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.clickable(onClick = onClick),
    ) {
        Text(
            label,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

@Composable
private fun Logo(url: String?, size: Dp) {
    if (url != null) {
        AsyncImage(
            model = url,
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(size),
        )
    } else {
        Spacer(Modifier.size(size))
    }
}

@Composable
private fun ChannelRow(
    entry: MediaEntry,
    favorite: Boolean,
    onPlay: () -> Unit,
    onToggle: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable { onPlay() }
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Logo(entry.logo, 48.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(entry.name, style = MaterialTheme.typography.bodyLarge, maxLines = 2)
            val group = entry.group
            if (group != null) {
                Text(group, style = MaterialTheme.typography.bodySmall, maxLines = 1)
            }
        }
        TextButton(onClick = onToggle) { Text(if (favorite) "★" else "☆") }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ChannelCard(
    entry: MediaEntry,
    favorite: Boolean,
    modifier: Modifier,
    onPlay: () -> Unit,
    onToggle: () -> Unit,
) {
    var focused by remember { mutableStateOf(false) }
    Card(
        modifier = modifier
            .fillMaxWidth()
            .onFocusChanged { focused = it.isFocused }
            .border(
                width = if (focused) 3.dp else 0.dp,
                color = if (focused) MaterialTheme.colorScheme.primary else Color.Transparent,
                shape = RoundedCornerShape(12.dp),
            )
            .combinedClickable(onClick = onPlay, onLongClick = onToggle),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Logo(entry.logo, 96.dp)
            Spacer(Modifier.size(8.dp))
            Text(
                entry.name,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 2,
                textAlign = TextAlign.Center,
            )
            if (favorite) Text("★", color = MaterialTheme.colorScheme.primary)
        }
    }
}
