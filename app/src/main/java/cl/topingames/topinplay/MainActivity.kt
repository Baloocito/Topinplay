package cl.topingames.topinplay

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.topingames.topinplay.core.MediaEntry
import cl.topingames.topinplay.ui.ChannelsScreen
import cl.topingames.topinplay.ui.MainViewModel
import cl.topingames.topinplay.ui.PlayerScreen
import cl.topingames.topinplay.ui.SourcesScreen
import cl.topingames.topinplay.ui.TopinplayTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            TopinplayTheme {
                App()
            }
        }
    }
}

@Composable
private fun App(vm: MainViewModel = viewModel()) {
    val sources by vm.sources.collectAsStateWithLifecycle()
    val channels by vm.channels.collectAsStateWithLifecycle()
    var playing by remember { mutableStateOf<MediaEntry?>(null) }

    BackHandler(enabled = playing != null) { playing = null }
    BackHandler(enabled = playing == null && channels.source != null) { vm.closeSource() }

    val current = playing
    when {
        current != null -> PlayerScreen(current)
        channels.source != null -> ChannelsScreen(
            state = channels,
            onBack = { vm.closeSource() },
            onPlay = { playing = it },
        )
        else -> SourcesScreen(
            sources = sources,
            onAdd = { name, type, location -> vm.addSource(name, type, location) },
            onDelete = { vm.deleteSource(it) },
            onOpen = { vm.openSource(it) },
        )
    }
}
