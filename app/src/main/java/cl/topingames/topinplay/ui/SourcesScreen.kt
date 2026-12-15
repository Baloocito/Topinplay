package cl.topingames.topinplay.ui

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import cl.topingames.topinplay.core.InputKind
import cl.topingames.topinplay.core.SourceType
import cl.topingames.topinplay.data.SourceEntity

@Composable
fun SourcesScreen(
    sources: List<SourceEntity>,
    onAdd: (String, SourceType, String, String?, String?) -> Unit,
    onDelete: (SourceEntity) -> Unit,
    onOpen: (SourceEntity) -> Unit,
    onFavorites: () -> Unit,
) {
    var showDialog by remember { mutableStateOf(false) }

    Column(
        Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .padding(16.dp),
    ) {
        Text("Topinplay", style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(12.dp))
        Row {
            Button(onClick = { showDialog = true }) { Text("Agregar fuente") }
            Spacer(Modifier.width(8.dp))
            OutlinedButton(onClick = onFavorites) { Text("★ Favoritos") }
        }
        Spacer(Modifier.height(12.dp))

        if (sources.isEmpty()) {
            Text(
                "Aún no tienes fuentes. Agrega una lista M3U o un stream directo por URL.",
                style = MaterialTheme.typography.bodyMedium,
            )
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(sources, key = { it.id }) { source ->
                Card(
                    Modifier
                        .fillMaxWidth()
                        .clickable { onOpen(source) },
                ) {
                    Row(
                        Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(source.name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                source.sourceType.label,
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                        TextButton(onClick = { onDelete(source) }) { Text("Borrar") }
                    }
                }
            }
        }
    }

    if (showDialog) {
        AddSourceDialog(
            onDismiss = { showDialog = false },
            onConfirm = onAdd,
        )
    }
}

@Composable
private fun AddSourceDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, SourceType, String, String?, String?) -> Unit,
) {
    val context = LocalContext.current
    var name by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(SourceType.M3U_URL) }
    var location by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var secret by remember { mutableStateOf("") }

    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            }
            location = uri.toString()
            if (name.isBlank()) name = uri.lastPathSegment ?: "Archivo"
        }
    }
    val folderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            }
            location = uri.toString()
            if (name.isBlank()) name = "Carpeta"
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nueva fuente") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nombre") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                SourceType.entries.forEach { option ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable {
                                type = option
                                location = ""
                            },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = type == option,
                            onClick = {
                                type = option
                                location = ""
                            },
                        )
                        Text(option.label)
                    }
                }
                when (type.input) {
                    InputKind.URL -> OutlinedTextField(
                        value = location,
                        onValueChange = { location = it },
                        label = { Text(if (type.auth) "URL del servidor" else "URL") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    InputKind.FILE -> Button(onClick = { filePicker.launch(arrayOf("*/*")) }) {
                        Text("Elegir archivo")
                    }
                    InputKind.FOLDER -> Button(onClick = { folderPicker.launch(null) }) {
                        Text("Elegir carpeta")
                    }
                }
                if (type.input != InputKind.URL && location.isNotBlank()) {
                    Text(location, style = MaterialTheme.typography.bodySmall, maxLines = 2)
                }
                if (type.auth) {
                    OutlinedTextField(
                        value = username,
                        onValueChange = { username = it },
                        label = { Text("Usuario") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = secret,
                        onValueChange = { secret = it },
                        label = { Text("Contraseña") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank() && location.isNotBlank(),
                onClick = {
                    onConfirm(
                        name.trim(),
                        type,
                        location.trim(),
                        if (type.auth) username.trim() else null,
                        if (type.auth) secret else null,
                    )
                    onDismiss()
                },
            ) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}
