package com.swpad.community

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

// The initial edition stores a single atomic library snapshot in Room.
data class Chapter(val id: String = UUID.randomUUID().toString(), val title: String, val body: String = "")
data class Book(val id: String = UUID.randomUUID().toString(), val title: String, val chapters: List<Chapter> = emptyList())
data class Library(val books: List<Book> = emptyList())

@Entity(tableName = "library_snapshot")
data class LibraryRow(@PrimaryKey val id: Int = 1, val json: String)
@Dao
interface LibraryDao {
    @Query("SELECT * FROM library_snapshot WHERE id = 1") suspend fun load(): LibraryRow?
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun save(row: LibraryRow)
}
@Database(entities = [LibraryRow::class], version = 1, exportSchema = false)
abstract class LibraryDatabase : RoomDatabase() { abstract fun dao(): LibraryDao }

private fun Library.encode(): String = JSONObject().put("books", JSONArray().apply {
    books.forEach { book -> put(JSONObject().put("id", book.id).put("title", book.title)
        .put("chapters", JSONArray().apply {
            book.chapters.forEach { chapter -> put(JSONObject().put("id", chapter.id)
                .put("title", chapter.title).put("body", chapter.body)) }
        })) }
}).toString()

private fun decode(json: String): Library {
    val books = JSONObject(json).getJSONArray("books")
    return Library(List(books.length()) { i ->
        val b = books.getJSONObject(i)
        val chapters = b.getJSONArray("chapters")
        Book(b.getString("id"), b.getString("title"), List(chapters.length()) { j ->
            val c = chapters.getJSONObject(j)
            Chapter(c.getString("id"), c.getString("title"), c.getString("body"))
        })
    })
}

class LibraryViewModel(application: Application) : AndroidViewModel(application) {
    private val db = Room.databaseBuilder(application, LibraryDatabase::class.java, "community_library.db").build()
    private val _library = MutableStateFlow<Library?>(null)
    val library = _library.asStateFlow()
    private val _status = MutableStateFlow("Loading…")
    val status = _status.asStateFlow()
    private data class Pending(val revision: Long, val library: Library)
    private var revision = 0L // Accessed only from the main dispatcher.
    private val writes = Channel<Pending>(Channel.CONFLATED)

    init {
        viewModelScope.launch {
            try {
                val row = db.dao().load()
                _library.value = if (row == null) Library() else kotlinx.coroutines.withContext(Dispatchers.Default) { decode(row.json) }
                _status.value = "Saved offline"
            } catch (e: kotlinx.coroutines.CancellationException) { throw e }
            catch (_: Exception) { _status.value = "Cannot load library. Restart to retry; existing data has not been overwritten." }
        }
        viewModelScope.launch {
            for (pending in writes) {
                try {
                    val json = kotlinx.coroutines.withContext(Dispatchers.Default) { pending.library.encode() }
                    db.dao().save(LibraryRow(json = json))
                    if (revision == pending.revision) _status.value = "Saved offline"
                } catch (e: kotlinx.coroutines.CancellationException) { throw e }
                catch (_: Exception) {
                    if (revision == pending.revision) _status.value = "Save failed — retry before leaving"
                }
            }
        }
    }
    private fun change(transform: (Library) -> Library) {
        val current = _library.value ?: return
        val next = transform(current)
        if (next == current) return
        _library.value = next
        retrySave()
    }
    fun retrySave() {
        val current = _library.value ?: return
        _status.value = "Saving…"
        writes.trySend(Pending(++revision, current))
    }
    fun addBook(title: String) {
        if (title.isBlank()) return
        change { it.copy(books = it.books + Book(title = title.trim())) }
    }
    fun renameBook(id: String, title: String) {
        if (title.isBlank()) return
        change { lib -> lib.copy(books = lib.books.map { if (it.id == id) it.copy(title = title.trim()) else it }) }
    }
    fun addChapter(bookId: String, title: String) {
        if (title.isBlank()) return
        change { lib -> lib.copy(books = lib.books.map { if (it.id == bookId) it.copy(chapters = it.chapters + Chapter(title = title.trim())) else it }) }
    }
    fun updateChapter(bookId: String, chapterId: String, title: String? = null, body: String? = null) {
        change { lib -> lib.copy(books = lib.books.map { book ->
            if (book.id != bookId) book else book.copy(chapters = book.chapters.map { c ->
                if (c.id != chapterId) c else c.copy(title = title ?: c.title, body = body ?: c.body)
            })
        }) }
    }
    fun deleteChapter(bookId: String, chapterId: String) = change { lib ->
        lib.copy(books = lib.books.map { if (it.id == bookId) it.copy(chapters = it.chapters.filterNot { c -> c.id == chapterId }) else it })
    }
    fun deleteBook(bookId: String) = change { it.copy(books = it.books.filterNot { b -> b.id == bookId }) }
    override fun onCleared() { writes.close(); super.onCleared() }
}
