package cl.topingames.topinplay.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import cl.topingames.topinplay.core.MediaEntry
import cl.topingames.topinplay.core.SourceType
import cl.topingames.topinplay.data.AppDatabase
import cl.topingames.topinplay.data.FavoriteEntity
import cl.topingames.topinplay.data.SourceEntity
import cl.topingames.topinplay.sources.SourceRegistry
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ChannelsState(
    /** null = no hay lista abierta. */
    val title: String? = null,
    val isFavorites: Boolean = false,
    val loading: Boolean = false,
    val error: String? = null,
    val items: List<MediaEntry> = emptyList(),
)

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val db = AppDatabase.get(app)
    private val sourceDao = db.sourceDao()
    private val favoriteDao = db.favoriteDao()
    private val registry = SourceRegistry(app)

    val sources: StateFlow<List<SourceEntity>> = sourceDao.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val favoriteEntries: StateFlow<List<MediaEntry>> = favoriteDao.observeAll()
        .map { list -> list.map { MediaEntry(it.name, it.url, it.logo, it.groupName) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val favoriteUrls: StateFlow<Set<String>> = favoriteEntries
        .map { list -> list.map { it.url }.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    private val _channels = MutableStateFlow(ChannelsState())
    val channels: StateFlow<ChannelsState> = _channels.asStateFlow()

    fun addSource(name: String, type: SourceType, location: String, username: String?, secret: String?) {
        viewModelScope.launch {
            sourceDao.insert(
                SourceEntity(
                    name = name,
                    type = type.name,
                    location = location,
                    username = username?.ifBlank { null },
                    secret = secret?.ifBlank { null },
                ),
            )
        }
    }

    fun deleteSource(source: SourceEntity) {
        viewModelScope.launch { sourceDao.delete(source) }
    }

    fun openSource(source: SourceEntity) {
        _channels.value = ChannelsState(title = source.name, loading = true)
        viewModelScope.launch {
            try {
                val items = registry.providerFor(source.sourceType).load(source)
                _channels.value = ChannelsState(title = source.name, items = items)
            } catch (e: Exception) {
                _channels.value = ChannelsState(
                    title = source.name,
                    error = e.message ?: e.javaClass.simpleName,
                )
            }
        }
    }

    fun openFavorites() {
        _channels.value = ChannelsState(title = "Favoritos", isFavorites = true)
    }

    fun closeSource() {
        _channels.value = ChannelsState()
    }

    fun toggleFavorite(entry: MediaEntry) {
        viewModelScope.launch {
            if (entry.url in favoriteUrls.value) {
                favoriteDao.deleteByUrl(entry.url)
            } else {
                favoriteDao.insert(FavoriteEntity(entry.url, entry.name, entry.logo, entry.group))
            }
        }
    }
}
