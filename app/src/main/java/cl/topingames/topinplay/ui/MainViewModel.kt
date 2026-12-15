package cl.topingames.topinplay.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import cl.topingames.topinplay.core.MediaEntry
import cl.topingames.topinplay.core.SourceType
import cl.topingames.topinplay.data.AppDatabase
import cl.topingames.topinplay.data.SourceEntity
import cl.topingames.topinplay.sources.SourceRegistry
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ChannelsState(
    val source: SourceEntity? = null,
    val loading: Boolean = false,
    val error: String? = null,
    val items: List<MediaEntry> = emptyList(),
)

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val dao = AppDatabase.get(app).sourceDao()
    private val registry = SourceRegistry(app)

    val sources: StateFlow<List<SourceEntity>> = dao.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _channels = MutableStateFlow(ChannelsState())
    val channels: StateFlow<ChannelsState> = _channels.asStateFlow()

    fun addSource(name: String, type: SourceType, location: String) {
        viewModelScope.launch {
            dao.insert(SourceEntity(name = name, type = type.name, location = location))
        }
    }

    fun deleteSource(source: SourceEntity) {
        viewModelScope.launch { dao.delete(source) }
    }

    fun openSource(source: SourceEntity) {
        _channels.value = ChannelsState(source = source, loading = true)
        viewModelScope.launch {
            try {
                val items = registry.providerFor(source.sourceType).load(source)
                _channels.value = ChannelsState(source = source, items = items)
            } catch (e: Exception) {
                _channels.value = ChannelsState(
                    source = source,
                    error = e.message ?: e.javaClass.simpleName,
                )
            }
        }
    }

    fun closeSource() {
        _channels.value = ChannelsState()
    }
}
