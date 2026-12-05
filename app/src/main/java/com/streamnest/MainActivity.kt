package com.streamnest

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val ComponentActivity.dataStore by preferencesDataStore(name = "streamnest")
private val libraryKey = stringPreferencesKey("saved_items")

@Serializable
data class SavedItem(
    val id: Long,
    val title: String,
    val url: String,
    val category: String,
    val addedAt: Long = System.currentTimeMillis()
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            StreamNestApp(
                loadItems = {
                    val raw = dataStore.data.firstOrNullValue(libraryKey)
                    runCatching { Json.decodeFromString<List<SavedItem>>(raw ?: "[]") }
                        .getOrDefault(emptyList())
                },
                saveItems = { items ->
                    dataStore.edit { it[libraryKey] = Json.encodeToString(items) }
                },
                openUrl = { url ->
                    startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                }
            )
        }
    }
}

private suspend fun <T> kotlinx.coroutines.flow.Flow<androidx.datastore.preferences.core.Preferences>.firstOrNullValue(
    key: androidx.datastore.preferences.core.Preferences.Key<T>
): T? = kotlinx.coroutines.flow.first(this)[key]

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StreamNestApp(
    loadItems: suspend () -> List<SavedItem>,
    saveItems: suspend (List<SavedItem>) -> Unit,
    openUrl: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    var items by remember { mutableStateOf<List<SavedItem>>(emptyList()) }
    var ready by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    var showAdd by remember { mutableStateOf(false) }
    var title by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Video") }
    var error by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        items = loadItems()
        ready = true
    }

    fun persist(next: List<SavedItem>) {
        items = next
        scope.launch { saveItems(next) }
    }

    val categories = listOf("All", "Video", "Audio", "Article", "Reddit", "Other")
    val filtered = items.filter {
        (selectedCategory == "All" || it.category == selectedCategory) &&
            (it.title.contains(query, true) || it.url.contains(query, true))
    }

    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Color(0xFFB8A5FF),
            secondary = Color(0xFF9FE7D2),
            background = Color(0xFF0D0D13),
            surface = Color(0xFF171720),
            surfaceVariant = Color(0xFF242431)
        )
    ) {
        Scaffold(
            containerColor = Color(0xFF0D0D13),
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text("StreamNest", fontWeight = FontWeight.ExtraBold, fontSize = 24.sp)
                            Text("Your personal content space", color = Color(0xFFAAA9BC), fontSize = 12.sp)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFF0D0D13))
                )
            },
            floatingActionButton = {
                FloatingActionButton(
                    onClick = { error = ""; title = ""; url = ""; category = "Video"; showAdd = true },
                    containerColor = Color(0xFFB8A5FF),
                    contentColor = Color(0xFF171720)
                ) { Icon(Icons.Default.Add, contentDescription = "Add link") }
            }
        ) { padding ->
            Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 18.dp)) {
                Spacer(Modifier.height(12.dp))
                Row(
                    Modifier.fillMaxWidth().background(Color(0xFF171720), RoundedCornerShape(18.dp)).padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Search, null, tint = Color(0xFFAAA9BC))
                    Spacer(Modifier.width(10.dp))
                    TextField(
                        value = query, onValueChange = { query = it },
                        placeholder = { Text("Search your collection", color = Color(0xFF777789)) },
                        singleLine = true,
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(18.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Your library", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.weight(1f))
                    Text("${items.size} saved", color = Color(0xFFAAA9BC), fontSize = 12.sp)
                }
                Spacer(Modifier.height(12.dp))
                androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(categories) { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat) }
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                if (!ready) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                } else if (filtered.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.Bookmark, null, tint = Color(0xFF555568), modifier = Modifier.size(44.dp))
                            Spacer(Modifier.height(12.dp))
                            Text(if (items.isEmpty()) "Your library starts here" else "Nothing found", fontWeight = FontWeight.SemiBold)
                            Text(
                                if (items.isEmpty()) "Save videos, audio, articles and more." else "Try another search or category.",
                                color = Color(0xFFAAA9BC), fontSize = 13.sp
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 100.dp)
                    ) {
                        items(filtered, key = { it.id }) { item ->
                            LibraryCard(
                                item = item,
                                onOpen = { openUrl(item.url) },
                                onDelete = { persist(items.filterNot { it.id == item.id }) }
                            )
                        }
                    }
                }
            }
        }
        if (showAdd) {
            AlertDialog(
                onDismissRequest = { showAdd = false },
                title = { Text("Save to StreamNest") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(title, { title = it }, label = { Text("Title") }, singleLine = true)
                        OutlinedTextField(url, { url = it }, label = { Text("URL") }, singleLine = true)
                        Text("Category", fontWeight = FontWeight.Medium)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("Video", "Audio", "Article").forEach { cat ->
                                FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat) })
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("Reddit", "Other").forEach { cat ->
                                FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat) })
                            }
                        }
                        if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        val normalized = url.trim().let {
                            if (it.startsWith("http://") || it.startsWith("https://")) it else "https://$it"
                        }
                        val valid = runCatching { Uri.parse(normalized).takeIf { it.host?.contains(".") == true } }.getOrNull()
                        if (title.isBlank()) error = "Enter a title."
                        else if (valid == null) error = "Enter a valid web address."
                        else {
                            persist(listOf(SavedItem(System.currentTimeMillis(), title.trim(), normalized, category)) + items)
                            showAdd = false
                        }
                    }) { Text("Save") }
                },
                dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel") } }
            )
        }
    }
}

@Composable
private fun LibraryCard(item: SavedItem, onOpen: () -> Unit, onDelete: () -> Unit) {
    val tint = when (item.category) {
        "Video" -> Color(0xFFB8A5FF)
        "Audio" -> Color(0xFF9FE7D2)
        "Article" -> Color(0xFFFFD28A)
        "Reddit" -> Color(0xFFFFA98B)
        else -> Color(0xFFB8C5FF)
    }
    Row(
        Modifier.fillMaxWidth().background(Color(0xFF171720), RoundedCornerShape(18.dp))
            .clickable(onClick = onOpen).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(48.dp).background(tint.copy(alpha = 0.14f), RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(item.category.take(1), color = tint, fontWeight = FontWeight.Bold, fontSize = 20.sp)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(item.title, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(4.dp))
            Text(item.category.uppercase(), color = tint, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            Text(item.url, color = Color(0xFFAAA9BC), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        IconButton(onClick = onDelete) {
            Icon(Icons.Default.Delete, contentDescription = "Remove", tint = Color(0xFFAAA9BC))
        }
    }
}
