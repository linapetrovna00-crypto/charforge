package com.vibe.charforge.ui.screens

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.vibe.charforge.data.CharacterRecord
import com.vibe.charforge.data.Repository
import com.vibe.charforge.export.ImageStore
import com.vibe.charforge.ui.Routes
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun LibraryScreen(nav: NavController) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val all by Repository.characters.observeAll().collectAsState(initial = emptyList())

    var query by remember { mutableStateOf("") }
    var sortMode by remember { mutableStateOf(SortMode.UPDATED_DESC) }
    var sortMenuOpen by remember { mutableStateOf(false) }
    var onlyFavorites by remember { mutableStateOf(false) }
    var selectedFolder by remember { mutableStateOf<String?>(null) }
    var selectedTag by remember { mutableStateOf<String?>(null) }
    var pendingDelete by remember { mutableStateOf<CharacterRecord?>(null) }

    val folders = all.mapNotNull { it.folder?.takeIf { f -> f.isNotBlank() } }.distinct().sorted()
    val tags = all.flatMap { it.tags.split(",").map { t -> t.trim() }.filter { t -> t.isNotEmpty() } }.distinct().sorted()

    var list = all
    if (query.isNotBlank()) {
        val q = query.trim().lowercase()
        list = list.filter {
            it.name.lowercase().contains(q) || it.race.lowercase().contains(q) ||
                it.tags.lowercase().contains(q) || (it.folder ?: "").lowercase().contains(q)
        }
    }
    if (onlyFavorites) list = list.filter { it.favorite }
    if (selectedFolder != null) list = list.filter { it.folder == selectedFolder }
    if (selectedTag != null) list = list.filter { it.tags.split(",").map { t -> t.trim() }.contains(selectedTag) }
    list = when (sortMode) {
        SortMode.UPDATED_DESC -> list.sortedByDescending { it.updatedAt }
        SortMode.CREATED_DESC -> list.sortedByDescending { it.createdAt }
        SortMode.NAME_ASC -> list.sortedBy { it.name.lowercase() }
        SortMode.FAV_FIRST -> list.sortedWith(compareByDescending<CharacterRecord> { it.favorite }.thenByDescending { it.updatedAt })
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Моя библиотека") },
                navigationIcon = {
                    IconButton(onClick = { nav.popBackStack() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Назад") }
                },
                actions = {
                    TextButton(onClick = { sortMenuOpen = true }) { Text(sortMode.label) }
                    DropdownMenu(expanded = sortMenuOpen, onDismissRequest = { sortMenuOpen = false }) {
                        SortMode.entries.forEach { mode ->
                            DropdownMenuItem(
                                text = { Text(mode.label) },
                                onClick = { sortMode = mode; sortMenuOpen = false }
                            )
                        }
                    }
                }
            )
        }
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Поиск по имени, расе, тегам") },
                leadingIcon = { Icon(Icons.Filled.Search, null) },
                trailingIcon = {
                    if (query.isNotEmpty()) IconButton(onClick = { query = "" }) { Icon(Icons.Filled.Close, "Очистить") }
                },
                singleLine = true
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = onlyFavorites,
                    onClick = { onlyFavorites = !onlyFavorites },
                    label = { Text("Избранное") }
                )
                if (folders.isNotEmpty()) {
                    selectedFolder?.let { folder ->
                        AssistChip(onClick = { selectedFolder = null }, label = { Text("Папка: $folder ✕") })
                    }
                }
                if (selectedTag != null) {
                    AssistChip(onClick = { selectedTag = null }, label = { Text("Тег: $selectedTag ✕") })
                }
            }

            if (folders.size > 1 || tags.size > 1) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    folders.take(4).forEach { folder ->
                        FilterChip(
                            selected = selectedFolder == folder,
                            onClick = { selectedFolder = if (selectedFolder == folder) null else folder },
                            label = { Text(folder) }
                        )
                    }
                    tags.take(3).forEach { tag ->
                        FilterChip(
                            selected = selectedTag == tag,
                            onClick = { selectedTag = if (selectedTag == tag) null else tag },
                            label = { Text("#$tag") }
                        )
                    }
                }
            }

            if (list.isEmpty()) {
                Text(
                    "Здесь пока пусто. Создайте первого персонажа!",
                    modifier = Modifier.padding(16.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 8.dp)
            ) {
                items(list, key = { it.id }) { record ->
                    CharacterRow(
                        record = record,
                        onClick = { nav.navigate(Routes.card(record.id)) },
                        onToggleFavorite = {
                            scope.launch { Repository.characters.update(record.copy(favorite = !record.favorite)) }
                        },
                        onDelete = { pendingDelete = record }
                    )
                }
            }
        }
    }

    pendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Удалить персонажа?") },
            text = { Text("«${target.name}» будет удалён безвозвратно.") },
            confirmButton = {
                TextButton(onClick = {
                    pendingDelete = null
                    scope.launch {
                        ImageStore.deleteIn(context, target.imagePath)
                        Repository.characters.delete(target)
                    }
                }) { Text("Удалить") }
            },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text("Отмена") } }
        )
    }
}

enum class SortMode(val label: String) {
    UPDATED_DESC("По изменениям"),
    CREATED_DESC("По созданию"),
    NAME_ASC("По имени"),
    FAV_FIRST("Избранные сверху")
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CharacterRow(
    record: CharacterRecord,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onDelete: () -> Unit
) {
    val context = LocalContext.current
    val bitmap = remember(record.imagePath) {
        record.imagePath?.let { path ->
            ImageStore.fileFor(context, path)?.let { BitmapFactory.decodeFile(it.absolutePath) }
        }
    }
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onClick, onLongClick = onDelete)
    ) {
        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(64.dp)
                    .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                if (bitmap != null) {
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = null,
                        modifier = Modifier.size(64.dp),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Text("?", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Text(record.name, style = MaterialTheme.typography.titleMedium)
                Text(
                    record.race + (record.folder?.let { " · $it" } ?: ""),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onToggleFavorite) {
                Icon(
                    if (record.favorite) Icons.Filled.Star else Icons.Outlined.Star,
                    "Избранное"
                )
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Filled.Delete, "Удалить")
            }
        }
    }
}
