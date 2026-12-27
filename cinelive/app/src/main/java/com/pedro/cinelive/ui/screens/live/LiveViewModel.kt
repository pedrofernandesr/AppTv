package com.pedro.cinelive.ui.screens.live

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pedro.cinelive.data.api.ReiDosCanaisRepository
import com.pedro.cinelive.data.local.ChannelPreferences
import com.pedro.cinelive.data.model.CategoryItem
import com.pedro.cinelive.data.model.ChannelItem
import com.pedro.cinelive.data.model.ResolvedStream
import com.pedro.cinelive.data.model.SportsEvent
import com.pedro.cinelive.util.AppLog
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

class LiveViewModel(
    private val repository: ReiDosCanaisRepository = ReiDosCanaisRepository.getInstance()
) : ViewModel() {

    companion object {
        private const val TAG = "LiveViewModel"
        private const val ALL_CHANNELS_CAT = "Todos os Canais"
        const val SPORTS_CATEGORY_ID = -1
        const val SPORTS_CATEGORY_NAME = "Esportes Ao Vivo"
    }

    private val _allChannels = MutableStateFlow<List<ChannelItem>>(emptyList())

    private val _categories = MutableStateFlow<List<CategoryItem>>(emptyList())
    val categories: StateFlow<List<CategoryItem>> = _categories.asStateFlow()

    private val _selectedCategory = MutableStateFlow<CategoryItem?>(null)
    val selectedCategory: StateFlow<CategoryItem?> = _selectedCategory.asStateFlow()

    private val _channels = MutableStateFlow<List<ChannelItem>>(emptyList())
    val channels: StateFlow<List<ChannelItem>> = _channels.asStateFlow()

    private val _currentChannel = MutableStateFlow<ChannelItem?>(null)
    val currentChannel: StateFlow<ChannelItem?> = _currentChannel.asStateFlow()

    private val _currentEmbedIndex = MutableStateFlow(0)
    val currentEmbedIndex: StateFlow<Int> = _currentEmbedIndex.asStateFlow()

    private val _sportsEvents = MutableStateFlow<List<SportsEvent>>(emptyList())
    val sportsEvents: StateFlow<List<SportsEvent>> = _sportsEvents.asStateFlow()

    private val _currentStream = MutableStateFlow<ResolvedStream?>(null)
    val currentStream: StateFlow<ResolvedStream?> = _currentStream.asStateFlow()

    private val _isDrawerOpen = MutableStateFlow(false)
    val isDrawerOpen: StateFlow<Boolean> = _isDrawerOpen.asStateFlow()

    private val _isCatalogGridOpen = MutableStateFlow(false)
    val isCatalogGridOpen: StateFlow<Boolean> = _isCatalogGridOpen.asStateFlow()

    private val _isEpgBannerVisible = MutableStateFlow(false)
    val isEpgBannerVisible: StateFlow<Boolean> = _isEpgBannerVisible.asStateFlow()

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private var epgTimerJob: Job? = null
    private var streamResolveJob: Job? = null

    @Volatile
    private var pendingDeepTuneId: String? = null

    init {
        loadInitialData()
    }

    fun loadInitialData() {
        viewModelScope.launch {
            _isLoading.value = true
            AppLog.d(TAG, "isLoading: true (iniciando carga de dados)")
            _errorMessage.value = null

            // 1. Busca catálogo completo, categorias e eventos esportivos em paralelo para acelerar o boot na TV
            val (chanResult, catResult, sportsResult) = coroutineScope {
                val chanDef = async { repository.fetchChannels(null) }
                val catDef = async { repository.fetchCategories() }
                val sportsDef = async { repository.fetchSports(null) }
                Triple(chanDef.await(), catDef.await(), sportsDef.await())
            }
            val allChans = chanResult.getOrDefault(emptyList())
            _allChannels.value = allChans

            val loadedSports = sportsResult.getOrDefault(emptyList())
            _sportsEvents.value = loadedSports

            if (chanResult.isFailure && allChans.isEmpty()) {
                _errorMessage.value = "Falha ao carregar lista de canais. Verifique sua conexão."
                _isLoading.value = false
                AppLog.d(TAG, "isLoading: false (falha ao carregar catálogo de canais)")
                return@launch
            }

            // 2. Categorias retornadas em paralelo
            val rawCategories = if (catResult.isSuccess) catResult.getOrDefault(emptyList()) else emptyList()

            // 3. Monta lista de categorias com "Todos os Canais", "Esportes Ao Vivo" (se houver jogos) e "Filmes e Séries"
            val orderedCategories = mutableListOf<CategoryItem>()
            orderedCategories.add(CategoryItem(id = 0, name = ALL_CHANNELS_CAT))
            if (loadedSports.isNotEmpty()) {
                orderedCategories.add(CategoryItem(id = SPORTS_CATEGORY_ID, name = SPORTS_CATEGORY_NAME))
            }

            val priorityOrder = listOf(
                "Filmes e Séries",
                "Canais Abertos",
                "Infantil",
                "Esportes",
                "Documentários",
                "Notícias",
                "Entretenimento"
            )

            for (name in priorityOrder) {
                val found = rawCategories.find { it.name.equals(name, ignoreCase = true) }
                if (found != null && orderedCategories.none { it.id == found.id }) {
                    orderedCategories.add(found)
                }
            }

            for (cat in rawCategories) {
                if (orderedCategories.none { it.id == cat.id }) {
                    orderedCategories.add(cat)
                }
            }

            _categories.value = orderedCategories

            // Categoria padrão selecionada: "Todos os Canais"
            val defaultCat = orderedCategories.firstOrNull()
            _selectedCategory.value = defaultCat
            _channels.value = allChans
            _isLoading.value = false
            AppLog.d(TAG, "isLoading: false (catálogo carregado: ${allChans.size} canais)")

            // Seleciona canal inicial: prioriza deep-tune pendente, depois último assistido
            if (allChans.isNotEmpty() && _currentChannel.value == null) {
                val deepId = pendingDeepTuneId
                pendingDeepTuneId = null
                val deepChannel = if (!deepId.isNullOrBlank()) {
                    allChans.find { it.id.equals(deepId, ignoreCase = true) }
                        ?: allChans.find { it.name.contains(deepId, ignoreCase = true) }
                } else null

                val lastWatchedId = ChannelPreferences.getLastChannelId()
                val lastChannel = if (deepChannel == null && !lastWatchedId.isNullOrBlank()) {
                    allChans.find { it.id.equals(lastWatchedId, ignoreCase = true) }
                } else null

                val preferred = deepChannel
                    ?: lastChannel
                    ?: allChans.find { it.id.equals("sbt", ignoreCase = true) }
                    ?: allChans.find { it.id.equals("tvcultura", ignoreCase = true) }
                    ?: allChans.find { it.id.startsWith("globo", ignoreCase = true) }
                    ?: allChans.first()

                AppLog.d(TAG, "Iniciando reproducao com canal: ${preferred.name} (deepId=$deepId, ultimo salvo: $lastWatchedId)")
                selectChannel(preferred)
            }
        }
    }

    fun selectCategory(category: CategoryItem) {
        if (_selectedCategory.value?.id == category.id) return
        _selectedCategory.value = category

        val all = _allChannels.value
        _channels.value = when (category.id) {
            0 -> all
            SPORTS_CATEGORY_ID -> _sportsEvents.value.map { it.toChannelItem() }
            else -> all.filter { it.category.equals(category.name, ignoreCase = true) }
        }
    }

    fun selectSportsEvent(event: SportsEvent) {
        selectChannel(event.toChannelItem(), embedIndex = 0)
    }

    fun selectChannel(channel: ChannelItem, embedIndex: Int = 0, forceReload: Boolean = false) {
        // Persiste imediatamente o último canal assistido (ignora eventos temporários de esporte)
        if (!channel.id.startsWith("sport_")) {
            ChannelPreferences.saveLastChannelId(channel.id)
        }

        if (!forceReload && _currentChannel.value?.id == channel.id && _currentEmbedIndex.value == embedIndex && _currentStream.value != null) {
            _isDrawerOpen.value = false
            _isCatalogGridOpen.value = false
            showEpgBanner(5000L)
            return
        }
        _currentChannel.value = channel
        _currentEmbedIndex.value = embedIndex
        if (forceReload) {
            _currentStream.value = null
        }
        _errorMessage.value = null
        _isDrawerOpen.value = false
        _isCatalogGridOpen.value = false
        _isLoading.value = true
        AppLog.d(TAG, "isLoading: true (sintonizando: ${channel.name}, embedIndex=$embedIndex, forceReload=$forceReload)")
        showEpgBanner(5000L)

        // Cancela resolução anterior e inicia a nova com tratamento seguro de concorrência
        streamResolveJob?.cancel()
        streamResolveJob = viewModelScope.launch {
            try {
                val stream = repository.resolveStream(channel, embedIndex)
                _currentStream.value = stream
                _errorMessage.value = null
            } catch (e: CancellationException) {
                // Relança para manter o cancelamento cooperativo de coroutines intacto
                throw e
            } catch (e: Exception) {
                AppLog.e(TAG, "Falha ao resolver stream para canal ${channel.name}", e)
                _currentStream.value = null
                _errorMessage.value = "Não foi possível sintonizar ${channel.name}"
            } finally {
                if (isActive) {
                    _isLoading.value = false
                    AppLog.d(TAG, "isLoading: false (finalizada resolução de: ${channel.name})")
                }
            }
        }
    }

    fun retryCurrentChannel() {
        val channel = _currentChannel.value
        if (channel == null) {
            loadInitialData()
            return
        }
        AppLog.d(TAG, "Tentando sintonizar novamente ${channel.name} (embedIndex=${_currentEmbedIndex.value})")
        selectChannel(channel, embedIndex = _currentEmbedIndex.value, forceReload = true)
    }

    fun tryNextEmbed(): Boolean {
        val channel = _currentChannel.value ?: return false
        val nextIndex = _currentEmbedIndex.value + 1
        if (nextIndex < channel.embeds.size) {
            AppLog.d(TAG, "Tentando servidor alternativo ${nextIndex + 1}/${channel.embeds.size} para ${channel.name}")
            selectChannel(channel, embedIndex = nextIndex, forceReload = true)
            return true
        }
        return false
    }

    fun switchToNextEmbed(): Boolean {
        val channel = _currentChannel.value ?: return false
        if (channel.embeds.size <= 1) return false
        val nextIndex = (_currentEmbedIndex.value + 1) % channel.embeds.size
        AppLog.d(TAG, "Alternando manualmente para servidor ${nextIndex + 1}/${channel.embeds.size} em ${channel.name}")
        selectChannel(channel, embedIndex = nextIndex, forceReload = true)
        return true
    }

    fun nextChannel() {
        val list = _channels.value
        if (list.isEmpty()) return
        val current = _currentChannel.value
        val currentIndex = list.indexOfFirst { it.id == current?.id }
        val nextIndex = if (currentIndex == -1 || currentIndex + 1 >= list.size) 0 else currentIndex + 1
        selectChannel(list[nextIndex])
    }

    fun previousChannel() {
        val list = _channels.value
        if (list.isEmpty()) return
        val current = _currentChannel.value
        val currentIndex = list.indexOfFirst { it.id == current?.id }
        val prevIndex = if (currentIndex <= 0) list.size - 1 else currentIndex - 1
        selectChannel(list[prevIndex])
    }

    fun toggleDrawer() {
        _isDrawerOpen.value = !_isDrawerOpen.value
        if (_isDrawerOpen.value) {
            _isCatalogGridOpen.value = false
        }
    }

    fun openDrawer() {
        _isDrawerOpen.value = true
        _isCatalogGridOpen.value = false
    }

    fun closeDrawer() {
        _isDrawerOpen.value = false
    }

    fun openCatalogGrid() {
        _isCatalogGridOpen.value = true
        _isDrawerOpen.value = false
    }

    fun closeCatalogGrid() {
        _isCatalogGridOpen.value = false
    }

    fun toggleCatalogGrid() {
        _isCatalogGridOpen.value = !_isCatalogGridOpen.value
        if (_isCatalogGridOpen.value) {
            _isDrawerOpen.value = false
        }
    }

    fun tuneChannelById(channelId: String) {
        closeCatalogGrid()
        closeDrawer()
        val all = _allChannels.value
        if (all.isEmpty()) {
            AppLog.d(TAG, "Catálogo ainda carregando; armazenando pendingDeepTuneId=$channelId")
            pendingDeepTuneId = channelId
            return
        }
        pendingDeepTuneId = null
        val found = all.find { it.id.equals(channelId, ignoreCase = true) }
            ?: all.find { it.name.contains(channelId, ignoreCase = true) }
        if (found != null) {
            selectChannel(found)
        } else {
            AppLog.w(TAG, "Deep-tune: canal não encontrado para id=$channelId", debugOnly = true)
        }
    }

    fun showEpgBanner(durationMs: Long = 5000L) {
        _isEpgBannerVisible.value = true
        epgTimerJob?.cancel()
        epgTimerJob = viewModelScope.launch {
            delay(durationMs)
            _isEpgBannerVisible.value = false
        }
    }

    fun hideEpgBanner() {
        epgTimerJob?.cancel()
        _isEpgBannerVisible.value = false
    }
}
