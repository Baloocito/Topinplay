package cl.topingames.topinplay.ui

import android.content.ComponentName
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import androidx.media3.ui.PlayerView
import cl.topingames.topinplay.PlaybackService
import cl.topingames.topinplay.core.MediaEntry

/** Conecta con el servicio de reproducción; devuelve null mientras no está listo. */
@Composable
fun rememberMediaController(): MediaController? {
    val context = LocalContext.current
    var controller by remember { mutableStateOf<MediaController?>(null) }
    DisposableEffect(context) {
        val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        future.addListener(
            { controller = runCatching { future.get() }.getOrNull() },
            ContextCompat.getMainExecutor(context),
        )
        onDispose {
            controller = null
            MediaController.releaseFuture(future)
        }
    }
    return controller
}

@Composable
fun PlayerScreen(entry: MediaEntry) {
    val controller = rememberMediaController()
    var error by remember { mutableStateOf<String?>(null) }

    DisposableEffect(controller) {
        val c = controller
        val listener = object : Player.Listener {
            override fun onPlayerError(e: PlaybackException) {
                error = listOfNotNull(e.errorCodeName, e.cause?.message).joinToString("\n")
            }
        }
        c?.addListener(listener)
        onDispose {
            // Al salir de la pantalla (Atrás) se detiene. Con Inicio, el audio sigue sonando.
            c?.removeListener(listener)
            c?.stop()
            c?.clearMediaItems()
        }
    }

    LaunchedEffect(controller, entry.url) {
        val c = controller ?: return@LaunchedEffect
        error = null
        val metadata = MediaMetadata.Builder()
            .setTitle(entry.name)
            .setArtist(entry.group)
            .setArtworkUri(entry.logo?.let { Uri.parse(it) })
            .build()
        val item = MediaItem.Builder()
            .setUri(entry.url)
            .setMediaMetadata(metadata)
            .build()
        c.setMediaItem(item)
        c.prepare()
        c.playWhenReady = true
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black),
    ) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    keepScreenOn = true
                    setShowNextButton(false)
                    setShowPreviousButton(false)
                    isFocusable = true
                    isFocusableInTouchMode = true
                    post { requestFocus() }
                }
            },
            update = { it.player = controller },
            modifier = Modifier.fillMaxSize(),
        )
        val message = error
        if (message != null) {
            Text(
                "Error de reproducción: $message\n${entry.url}",
                color = Color.White,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp),
            )
        }
    }
}
