package com.swpad.community

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme(colorScheme = lightColorScheme(primary = Color(0xFF5B493A), secondary = Color(0xFF736653), background = Color(0xFFFFF9F2), surface = Color(0xFFFFF9F2))) { Studio() } }
    }
}

@Composable
private fun Studio(vm: LibraryViewModel = viewModel()) {
    val library by vm.library.collectAsStateWithLifecycle()
    val status by vm.status.collectAsStateWithLifecycle()
    var bookId by rememberSaveable { mutableStateOf<String?>(null) }
    var chapterId by rememberSaveable { mutableStateOf<String?>(null) }
    val book = library?.books?.firstOrNull { it.id == bookId }
    val chapter = book?.chapters?.firstOrNull { it.id == chapterId }
    fun back() { if (chapterId != null) chapterId = null else bookId = null }
    BackHandler(bookId != null) { back() }
    Scaffold { insets ->
        Column(Modifier.fillMaxSize().padding(insets).imePadding().padding(horizontal = 14.dp, vertical = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (bookId != null) TextButton(onClick = { back() }) { Text("‹ Back") }
                Text(if (chapter != null) "Editor" else if (book != null) "Chapters" else "SW Pad Community", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(status, style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f))
                if (status.startsWith("Save failed")) TextButton(onClick = vm::retrySave) { Text("Retry") }
            }
            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            when {
                library == null -> Text(status)
                chapter != null && book != null -> key(chapter.id) {
                    Editor(chapter, onTitle = { vm.updateChapter(book.id, chapter.id, title = it) }, onBody = { vm.updateChapter(book.id, chapter.id, body = it) })
                }
                book != null -> Chapters(book, onOpen = { chapterId = it }, onAdd = { vm.addChapter(book.id, it) }, onRename = { vm.renameBook(book.id, it) }, onDelete = { vm.deleteChapter(book.id, it) })
                else -> Books(library!!.books, onOpen = { bookId = it; chapterId = null }, onAdd = vm::addBook, onDelete = vm::deleteBook)
            }
        }
    }
}

@Composable
private fun Books(books: List<Book>, onOpen: (String) -> Unit, onAdd: (String) -> Unit, onDelete: (String) -> Unit) {
    var adding by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<Book?>(null) }
    Button(onClick = { adding = true }, modifier = Modifier.fillMaxWidth()) { Text("+ New novel / புதிய நாவல்") }
    if (books.isEmpty()) Text("Your library is empty. Create your first novel.", Modifier.padding(12.dp))
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(vertical = 8.dp)) {
        items(books, key = { it.id }) { book ->
            Card(onClick = { onOpen(book.id) }, modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) { Text(book.title, style = MaterialTheme.typography.titleMedium); Text("${book.chapters.size} chapters") }
                    TextButton(onClick = { deleting = book }) { Text("Delete") }
                }
            }
        }
    }
    if (adding) NameDialog("New novel", "", { adding = false }) { onAdd(it); adding = false }
    deleting?.let { b -> ConfirmDelete("Delete ${b.title} and all chapters?", { deleting = null }) { onDelete(b.id); deleting = null } }
}

@Composable
private fun Chapters(book: Book, onOpen: (String) -> Unit, onAdd: (String) -> Unit, onRename: (String) -> Unit, onDelete: (String) -> Unit) {
    var adding by remember { mutableStateOf(false) }
    var renaming by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<Chapter?>(null) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(book.title, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
        TextButton(onClick = { renaming = true }) { Text("Rename") }
    }
    Button(onClick = { adding = true }, modifier = Modifier.fillMaxWidth()) { Text("+ New chapter / புதிய பாகம்") }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(vertical = 8.dp)) {
        items(book.chapters, key = { it.id }) { c ->
            Card(onClick = { onOpen(c.id) }, modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(c.title.ifBlank { "Untitled chapter" }, style = MaterialTheme.typography.titleMedium)
                        Text(c.body.take(90).ifBlank { "Empty chapter" }, maxLines = 2)
                    }
                    TextButton(onClick = { deleting = c }) { Text("Delete") }
                }
            }
        }
    }
    if (adding) NameDialog("New chapter", "Chapter ${book.chapters.size + 1}", { adding = false }) { onAdd(it); adding = false }
    if (renaming) NameDialog("Rename novel", book.title, { renaming = false }) { onRename(it); renaming = false }
    deleting?.let { c -> ConfirmDelete("Delete ${c.title}?", { deleting = null }) { onDelete(c.id); deleting = null } }
}

@Composable
private fun Editor(chapter: Chapter, onTitle: (String) -> Unit, onBody: (String) -> Unit) {
    var showReplace by rememberSaveable { mutableStateOf(false) }
    var readOnly by rememberSaveable { mutableStateOf(false) }
    var focus by rememberSaveable { mutableStateOf(false) }
    val count = remember(chapter.body) { WritingTools.wordCount(chapter.body) }
    val chars = remember(chapter.body) { WritingTools.characterCount(chapter.body) }
    Column(Modifier.fillMaxSize()) {
        if (!focus) OutlinedTextField(chapter.title, onTitle, label = { Text("Chapter title") }, singleLine = true, readOnly = readOnly, modifier = Modifier.fillMaxWidth())
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("$count words · $chars chars", style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f))
            TextButton(onClick = { focus = !focus }) { Text(if (focus) "Unfocus" else "Focus") }
        }
        if (!focus) Row {
            TextButton(onClick = { readOnly = !readOnly }) { Text(if (readOnly) "Edit" else "Read") }
            TextButton(onClick = { showReplace = true }, enabled = !readOnly) { Text("Find & replace") }
        }
        OutlinedTextField(chapter.body, onBody, readOnly = readOnly, placeholder = { Text("Start writing… / எழுதத் தொடங்குங்கள்…") }, modifier = Modifier.fillMaxWidth().weight(1f).padding(bottom = 4.dp))
    }
    if (showReplace) ReplaceDialog(chapter.body, onDismiss = { showReplace = false }, onReplace = { onBody(it); showReplace = false })
}

@Composable
private fun NameDialog(title: String, initial: String, onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var value by rememberSaveable { mutableStateOf(initial) }
    AlertDialog(onDismissRequest = onDismiss, title = { Text(title) }, text = {
        OutlinedTextField(value, { value = it }, singleLine = true, label = { Text("Name") }, keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done))
    }, confirmButton = { TextButton(onClick = { onConfirm(value.trim()) }, enabled = value.isNotBlank()) { Text("Save") } }, dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } })
}

@Composable
private fun ConfirmDelete(title: String, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(onDismissRequest = onDismiss, title = { Text(title) }, text = { Text("This cannot be undone.") }, confirmButton = { TextButton(onClick = onConfirm) { Text("Delete", color = MaterialTheme.colorScheme.error) } }, dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } })
}

@Composable
private fun ReplaceDialog(body: String, onDismiss: () -> Unit, onReplace: (String) -> Unit) {
    var find by rememberSaveable { mutableStateOf("") }
    var replacement by rememberSaveable { mutableStateOf("") }
    val count = remember(body, find) { WritingTools.occurrences(body, find) }
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Find & replace") }, text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(find, { find = it }, label = { Text("Find (case sensitive)") })
            OutlinedTextField(replacement, { replacement = it }, label = { Text("Replace with") })
            Text("$count matches")
        }
    }, confirmButton = { TextButton(onClick = { onReplace(WritingTools.replaceAll(body, find, replacement)) }, enabled = count > 0) { Text("Replace all") } }, dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } })
}
