package com.vibe.charforge.ui.screens

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.vibe.charforge.backup.BackupManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackupScreen(nav: NavController) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var confirmRestore by remember { mutableStateOf(false) }
    var replaceExisting by remember { mutableStateOf(true) }
    var pickedArchive by remember { mutableStateOf<Uri?>(null) }

    val archivePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            pickedArchive = uri
            confirmRestore = true
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Резервная копия") },
                navigationIcon = {
                    IconButton(onClick = { nav.popBackStack() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Назад") }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Создать копию", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "В архив войдут все персонажи с паспортами и изображениями, свои расы, папки, теги и избранное.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = {
                            scope.launch {
                                val file = withContext(Dispatchers.IO) { BackupManager.create(context) }
                                Toast.makeText(context, "Копия сохранена: ${file.absolutePath}", Toast.LENGTH_LONG).show()
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Создать резервную копию") }
                }
            }

            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Восстановить", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Перед восстановлением можно выбрать: заменить текущие данные или добавить к ним.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = { archivePicker.launch(arrayOf("application/zip", "application/octet-stream")) },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Выбрать файл копии") }
                }
            }
        }
    }

    if (confirmRestore) {
        AlertDialog(
            onDismissRequest = { confirmRestore = false },
            title = { Text("Восстановить данные?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        if (replaceExisting)
                            "Текущие персонажи и свои расы будут ЗАМЕНЕНЫ данными из копии. Это необратимо."
                        else
                            "Данные из копии будут добавлены к существующим. Возможны дубликаты."
                    )
                    Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        androidx.compose.material3.Checkbox(
                            checked = replaceExisting,
                            onCheckedChange = { replaceExisting = it }
                        )
                        Text("Заменить текущие данные")
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    confirmRestore = false
                    val uri = pickedArchive ?: return@Button
                    scope.launch {
                        val result = withContext(Dispatchers.IO) {
                            val input = context.contentResolver.openInputStream(uri)
                            val temp = java.io.File.createTempFile("restore", ".zip", context.cacheDir)
                            temp.outputStream().use { out -> input?.copyTo(out) }
                            input?.close()
                            BackupManager.restore(context, temp, replaceExisting)
                        }
                        result.fold(
                            onSuccess = { n -> Toast.makeText(context, "Восстановлено персонажей: $n", Toast.LENGTH_LONG).show() },
                            onFailure = { e -> Toast.makeText(context, "Ошибка: ${e.message}", Toast.LENGTH_LONG).show() }
                        )
                    }
                }) { Text("Восстановить") }
            },
            dismissButton = {
                OutlinedButton(onClick = { confirmRestore = false }) { Text("Отмена") }
            }
        )
    }
}
