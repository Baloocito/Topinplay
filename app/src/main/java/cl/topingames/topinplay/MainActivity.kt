package cl.topingames.topinplay

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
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
    val context = LocalContext.current
    val isTv = remember {
        context.packageManager.hasSystemFeature(PackageManager.FEATURE_LEANBACK)
    }

    // Android 13+: permiso para mostrar los controles de reproducción en la notificación.
    val notificationPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= 33) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val sources by vm.sources.collectAsStateWithLifecycle()
    val channels by vm.channels.collectAsStateWithLifecycle()
    val favoriteUrls by vm.favoriteUrls.collectAsStateWithLifecycle()
    val favoriteEntries by vm.favoriteEntries.collectAsStateWithLifecycle()
    var playing by remember { mutableStateOf<MediaEntry?>(null) }

    BackHandler(enabled = playing != null) { playing = null }
    BackHandler(enabled = playing == null && channels.title != null) { vm.closeSource() }

    val current = playing
    when {
        current != null -> PlayerScreen(current)
        channels.title != null -> {
            val state = if (channels.isFavorites) channels.copy(items = favoriteEntries) else channels
            ChannelsScreen(
                state = state,
                favorites = favoriteUrls,
                isTv = isTv,
                onBack = { vm.closeSource() },
                onPlay = { playing = it },
                onToggleFavorite = { vm.toggleFavorite(it) },
            )
        }
        else -> SourcesScreen(
            sources = sources,
            onAdd = { name, type, location, user, secret ->
                vm.addSource(name, type, location, user, secret)
            },
            onDelete = { vm.deleteSource(it) },
            onOpen = { vm.openSource(it) },
            onFavorites = { vm.openFavorites() },
        )
    }
}
