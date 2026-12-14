package com.vibe.charforge.ui.screens

import android.content.Intent
import android.graphics.BitmapFactory
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.navigation.NavController
import com.vibe.charforge.data.CharacterRecord
import com.vibe.charforge.data.Repository
import com.vibe.charforge.export.Exporters
import com.vibe.charforge.export.ImageStore
import com.vibe.charforge.generator.Generator
import com.vibe.charforge.generator.RaceDef
import com.vibe.charforge.generator.TextBuilder
import com.vibe.charforge.ui.DraftHolder
import com.vibe.charforge.ui.Routes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CardScreen(nav: NavController, characterId: Long) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    val isDraft = characterId == -1L

    var record by remember { mutableStateOf<CharacterRecord?>(null) }
    var races by remember { mutableStateOf<List<RaceDef>>(emptyList()) }
    var extendedPsych by remember { mutableStateOf(if (isDraft) DraftHolder.extendedPsych else true) }
    val fields = remember { mutableStateMapOf<String, String>() }
    val locks = remember { mutableStateMapOf<String, Boolean>() }
    var imagePath by remember { mutableStateOf<String?>(null) }
    var loaded by remember { mutableStateOf(!isDraft) }
    var saving by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var confirmDiscard by remember { mutableStateOf(false) }

    LaunchedEffect(characterId) {
        races = Repository.allRaces()
        if (isDraft) {
            DraftHolder.fields.forEach { (k, v) -> fields[k] = v }
            DraftHolder.locks.forEach { locks[it] = true }
            imagePath = DraftHolder.pendingImage
            extendedPsych = DraftHolder.extendedPsych
            loaded = true
        } else {
            val rec = Repository.characters.byId(characterId)
            if (rec == null) { nav.popBackStack(); return@LaunchedEffect }
            record = rec
            rec.fields().forEach { (k, v) -> fields[k] = v }
            imagePath = rec.imagePath
            extendedPsych = rec.extendedPsych
            loaded = true
        }
    }

    fun currentName(): String = fields["name"] ?: "Безымянный"

    fun regenerate(key: String) {
        scope.launch {
            val allRaces = Repository.allRaces()
            val lockedKeys = locks.filter { it.value }.keys
            Generator.regenerateOne(key, fields, allRaces, extendedPsych, lockedKeys)
            if (!isDraft) {
                val rec = record ?: return@launch
                val updated = rec.copy(
                    fieldsJson = CharacterRecord.encode(fields.toMap()),
                    name = fields["name"] ?: rec.name,
                    race = fields["race"] ?: rec.race,
                    updatedAt = System.currentTimeMillis()
                )
                Repository.characters.update(updated)
                record = updated
            } else {
                DraftHolder.fields.clear()
                DraftHolder.fields.putAll(fields)
            }
        }
    }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch(Dispatchers.IO) {
                val savedName: String? = if (isDraft) {
                    ImageStore.saveFromUri(context, uri, -1)
                } else {
                    ImageStore.deleteIn(context, imagePath)
                    ImageStore.saveFromUri(context, uri, characterId)
                }
                withContext(Dispatchers.Main) {
                    if (savedName != null) {
                        imagePath = savedName
                        if (isDraft) DraftHolder.pendingImage = savedName
                        else {
                            val rec = record ?: return@withContext
                            val updated = rec.copy(imagePath = savedName, updatedAt = System.currentTimeMillis())
                            Repository.characters.update(updated)
                            record = updated
                        }
                    } else {
                        Toast.makeText(context, "Не удалось импортировать изображение", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    fun share(file: File, mime: String) {
        val uri = FileProvider.getUriForFile(context, context.packageName + ".fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Отправить файл"))
    }

    fun doExport(kind: String) {
        scope.launch {
            val file = withContext(Dispatchers.IO) {
                val exportName = currentName()
                val created = record?.createdAt ?: System.currentTimeMillis()
                when (kind) {
                    "txt" -> Exporters.exportTxt(context, exportName, fields.toMap(), extendedPsych, created)
                    "pdf" -> Exporters.exportPdf(context, exportName, fields.toMap(), extendedPsych, created)
                    else -> Exporters.exportDocx(context, exportName, fields.toMap(), extendedPsych, created)
                }
            }
            Toast.makeText(context, "Сохранено: ${file.name}", Toast.LENGTH_LONG).show()
            val mime = when (kind) {
                "txt" -> "text/plain"
                "pdf" -> "application/pdf"
                else -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
            }
            share(file, mime)
        }
    }

    fun saveDraft() {
        scope.launch {
            saving = true
            val name = currentName()
            val id = Repository.characters.insert(
                CharacterRecord(
                    name = name,
                    race = fields["race"] ?: "",
                    fieldsJson = CharacterRecord.encode(fields.toMap()),
                    imagePath = DraftHolder.pendingImage,
                    extendedPsych = extendedPsych
                )
            )
            if (isDraft) {
                ImageStore.renameDraft(context, DraftHolder.pendingImage, id)?.let { savedName ->
                    Repository.characters.byId(id)?.let { rec ->
                        Repository.characters.update(rec.copy(imagePath = savedName))
                    }
                }
                DraftHolder.reset()
            }
            saving = false
            nav.navigate(Routes.card(id)) {
                popUpTo(Routes.CREATE) { inclusive = true }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (isDraft) "Новый персонаж" else "Карточка персонажа") },
                navigationIcon = {
                    IconButton(onClick = {
                        if (isDraft) confirmDiscard = true else nav.popBackStack()
                    }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Назад") }
                },
                actions = {
                    if (!isDraft && record != null) {
                        IconButton(onClick = {
                            scope.launch {
                                val rec = record!!.copy(favorite = !record!!.favorite)
                                Repository.characters.update(rec)
                                record = rec
                            }
                        }) {
                            Icon(
                                if (record?.favorite == true) Icons.Filled.Star else Icons.Outlined.Star,
                                "Избранное"
                            )
                        }
                        IconButton(onClick = { nav.navigate(Routes.edit(characterId)) }) {
                            Icon(Icons.Filled.Edit, "Редактировать")
                        }
                        IconButton(onClick = { confirmDelete = true }) {
                            Icon(Icons.Filled.Delete, "Удалить")
                        }
                    }
                }
            )
        }
    ) { padding ->
        if (!loaded) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }
        val scroll = rememberScrollState()
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(scroll)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ImageBlock(
                imagePath = imagePath,
                onPick = {
                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                onRemove = {
                    scope.launch {
                        ImageStore.deleteIn(context, imagePath)
                        imagePath = null
                        if (isDraft) DraftHolder.pendingImage = null
                        else {
                            val rec = record ?: return@launch
                            val updated = rec.copy(imagePath = null, updatedAt = System.currentTimeMillis())
                            Repository.characters.update(updated)
                            record = updated
                        }
                    }
                }
            )

            Text(fields["name"] ?: "Безымянный", style = MaterialTheme.typography.headlineSmall)
            Text(
                listOfNotNull(fields["race"], fields["gender"], fields["age"]).joinToString(" · "),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AssistChip(onClick = { doExport("docx") }, label = { Text("Экспорт Word") })
                AssistChip(onClick = { doExport("pdf") }, label = { Text("Экспорт PDF") })
                AssistChip(onClick = { doExport("txt") }, label = { Text("Экспорт TXT") })
            }

            OutlinedButton(
                onClick = {
                    clipboard.setText(AnnotatedString(TextBuilder.fullText(currentName(), fields.toMap(), extendedPsych)))
                    Toast.makeText(context, "Полное описание скопировано", Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Копировать полное описание") }

            if (isDraft) {
                ButtonOrProgress(saving, "Сохранить в библиотеку") { saveDraft() }
            }

            if (isDraft) {
                Text(
                    "Замок у строки фиксирует значение: при повторной генерации оно не изменится.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            for (section in TextBuilder.sections(fields.toMap(), extendedPsych)) {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(section.title, style = MaterialTheme.typography.titleMedium)
                        HorizontalDivider()
                        for (line in section.items) {
                            Row(verticalAlignment = Alignment.Top) {
                                Column(Modifier.weight(1f)) {
                                    Text(line.label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                    Text(
                                        line.value,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                                if (isDraft) {
                                    IconButton(onClick = {
                                        val nowLocked = !(locks[line.key] ?: false)
                                        locks[line.key] = nowLocked
                                        if (nowLocked) DraftHolder.locks.add(line.key) else DraftHolder.locks.remove(line.key)
                                    }) {
                                        Icon(
                                            if (locks[line.key] == true) Icons.Filled.Lock else Icons.Outlined.LockOpen,
                                            contentDescription = "Фиксировать",
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                IconButton(onClick = { regenerate(line.key) }) {
                                    Icon(Icons.Filled.Refresh, contentDescription = "Повторить характеристику", modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        if (confirmDelete) {
            AlertDialog(
                onDismissRequest = { confirmDelete = false },
                title = { Text("Удалить персонажа?") },
                text = { Text("«${currentName()}» будет удалён вместе с изображением. Действие необратимо.") },
                confirmButton = {
                    TextButton(onClick = {
                        confirmDelete = false
                        scope.launch {
                            ImageStore.deleteIn(context, imagePath)
                            record?.let { Repository.characters.delete(it) }
                            nav.popBackStack()
                        }
                    }) { Text("Удалить") }
                },
                dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Отмена") } }
            )
        }
        if (confirmDiscard) {
            AlertDialog(
                onDismissRequest = { confirmDiscard = false },
                title = { Text("Не сохранять персонажа?") },
                text = { Text("Несохранённый паспорт и его изображение будут потеряны.") },
                confirmButton = {
                    TextButton(onClick = {
                        confirmDiscard = false
                        scope.launch {
                            if (DraftHolder.pendingImage != null) {
                                ImageStore.deleteIn(context, DraftHolder.pendingImage)
                            }
                            DraftHolder.reset()
                            nav.popBackStack()
                        }
                    }) { Text("Не сохранять") }
                },
                dismissButton = { TextButton(onClick = { confirmDiscard = false }) { Text("Продолжить работу") } }
            )
        }
    }
}

@Composable
private fun ButtonOrProgress(loading: Boolean, label: String, onClick: () -> Unit) {
    if (loading) {
        CircularProgressIndicator(Modifier.size(32.dp))
    } else {
        androidx.compose.material3.Button(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
            Text(label)
        }
    }
}

@Composable
private fun ImageBlock(imagePath: String?, onPick: () -> Unit, onRemove: () -> Unit) {
    val context = LocalContext.current
    val bitmap = remember(imagePath) {
        imagePath?.let {
            ImageStore.fileFor(context, it)?.let { f ->
                BitmapFactory.decodeFile(f.absolutePath)
            }
        }
    }
    Box(
        Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = "Изображение персонажа",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
            Row(
                Modifier
                    .align(Alignment.BottomEnd)
                    .padding(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledIconButton(onClick = onPick) { Icon(Icons.Filled.AddAPhoto, "Заменить изображение") }
                FilledIconButton(onClick = onRemove) { Icon(Icons.Filled.Delete, "Удалить изображение") }
            }
        } else {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.AddAPhoto, contentDescription = null, modifier = Modifier.size(48.dp))
                Text("Изображение ещё не добавлено", style = MaterialTheme.typography.bodyMedium)
                OutlinedButton(onClick = onPick) { Text("Добавить изображение") }
            }
        }
    }
}

