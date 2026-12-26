package com.example.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.GalleryFilter
import com.example.data.GalleryItem
import com.example.data.GalleryRepository
import com.example.data.MediaType
import com.example.data.MediaUtils
import com.example.data.UiLanguage
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AppTab {
    GALLERY,
    VIDEOS,
    ADMIN,
    INFO
}

data class GalleryUiState(
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val language: UiLanguage = UiLanguage.EN,
    val selectedTab: AppTab = AppTab.GALLERY,
    val searchQuery: String = "",
    val selectedFilter: GalleryFilter = GalleryFilter.LATEST,
    val selectedCategory: String? = null,
    val allItems: List<GalleryItem> = emptyList(),
    val filteredPublicItems: List<GalleryItem> = emptyList(),
    val publicVideos: List<GalleryItem> = emptyList(),
    val featuredItem: GalleryItem? = null,
    val selectedItemId: String? = null,
    val likedIds: Set<String> = emptySet(),
    val userEmail: String = "",
    val isOwnerAdmin: Boolean = false,
    val isDownloading: Boolean = false
) {
    val selectedItem: GalleryItem?
        get() = allItems.firstOrNull { it.id == selectedItemId }
}

class GalleryViewModel(
    private val repository: GalleryRepository,
    private val appContext: Context,
    private val currentUserId: String,
    private val userEmail: String,
    private val isEmailVerified: Boolean
) : ViewModel() {

    val isOwnerAdmin: Boolean =
        isEmailVerified && userEmail.equals(GalleryRepository.AUTHORIZED_OWNER_EMAIL, ignoreCase = true)

    private val _selectedTab = MutableStateFlow(AppTab.GALLERY)
    private val _searchQuery = MutableStateFlow("")
    private val _selectedFilter = MutableStateFlow(GalleryFilter.LATEST)
    private val _selectedCategory = MutableStateFlow<String?>(null)
    private val _selectedItemId = MutableStateFlow<String?>(null)
    private val _isDownloading = MutableStateFlow(false)
    private val _errorState = MutableStateFlow<String?>(null)
    private val _hasLoadedOnce = MutableStateFlow(false)
    private val _localLanguageOverride = MutableStateFlow(UiLanguage.EN)

    private val _snackbarMessage = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarMessage = _snackbarMessage.asSharedFlow()

    private val itemsStream = repository.observeGalleryItems(isOwnerAdmin)
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            _errorState.value = (firestoreError ?: error).message ?: "Failed to load gallery"
            emit(emptyList())
        }

    private val likesStream = repository.observeLikedIds(currentUserId)
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(emptySet())
        }

    private val languageStream = repository.observeUserLanguage(currentUserId)
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(_localLanguageOverride.value)
        }

    val uiState: StateFlow<GalleryUiState> = combine(
        itemsStream,
        likesStream,
        languageStream,
        combine(
            _selectedTab,
            _searchQuery,
            _selectedFilter,
            _selectedCategory,
            _selectedItemId
        ) { tab, query, filter, cat, itemId ->
            FilterParams(tab, query, filter, cat, itemId)
        },
        combine(_isDownloading, _errorState, _hasLoadedOnce) { dl, err, loaded ->
            Triple(dl, err, loaded)
        }
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val all = values[0] as List<GalleryItem>
        @Suppress("UNCHECKED_CAST")
        val liked = values[1] as Set<String>
        val lang = values[2] as UiLanguage
        val params = values[3] as FilterParams
        @Suppress("UNCHECKED_CAST")
        val meta = values[4] as Triple<Boolean, String?, Boolean>

        if (!_hasLoadedOnce.value) _hasLoadedOnce.value = true

        val published = all.filter { it.published }
        val q = params.query.trim().lowercase()

        val filtered = published.filter { item ->
            val matchesFilter = when (params.filter) {
                GalleryFilter.LATEST, GalleryFilter.ALL -> true
                GalleryFilter.PHOTOS -> !item.isVideo
                GalleryFilter.VIDEOS -> item.isVideo
            }
            val matchesCategory = params.category == null || item.category.equals(params.category, ignoreCase = true)
            val matchesQuery = q.isEmpty() ||
                item.titleEn.lowercase().contains(q) ||
                item.titleHi.lowercase().contains(q) ||
                item.promptText.lowercase().contains(q) ||
                item.aiModel.lowercase().contains(q) ||
                item.category.lowercase().contains(q)
            matchesFilter && matchesCategory && matchesQuery
        }.let { list ->
            if (params.filter == GalleryFilter.LATEST) list.sortedByDescending { it.createdAt?.seconds ?: 0L }
            else list.sortedByDescending { it.likesCount }.sortedByDescending { it.featured }
        }

        val videos = published.filter { item ->
            item.isVideo && (q.isEmpty() ||
                item.titleEn.lowercase().contains(q) ||
                item.titleHi.lowercase().contains(q) ||
                item.promptText.lowercase().contains(q) ||
                item.aiModel.lowercase().contains(q))
        }

        GalleryUiState(
            isLoading = !meta.third && all.isEmpty() && meta.second == null,
            errorMessage = meta.second,
            language = lang,
            selectedTab = params.tab,
            searchQuery = params.query,
            selectedFilter = params.filter,
            selectedCategory = params.category,
            allItems = all,
            filteredPublicItems = filtered,
            publicVideos = videos,
            featuredItem = published.firstOrNull { it.featured } ?: published.firstOrNull(),
            selectedItemId = params.itemId,
            likedIds = liked,
            userEmail = userEmail,
            isOwnerAdmin = isOwnerAdmin,
            isDownloading = meta.first
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = GalleryUiState(
            isLoading = true,
            userEmail = userEmail,
            isOwnerAdmin = isOwnerAdmin
        )
    )

    init {
        if (isOwnerAdmin) {
            viewModelScope.launch {
                repository.seedInitialShowcaseIfEmpty()
            }
        }
    }

    fun selectTab(tab: AppTab) {
        _selectedTab.value = tab
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectFilter(filter: GalleryFilter) {
        _selectedFilter.value = filter
    }

    fun selectCategory(category: String?) {
        _selectedCategory.value = if (_selectedCategory.value == category) null else category
    }

    fun openDetail(item: GalleryItem) {
        _selectedItemId.value = item.id
    }

    fun closeDetail() {
        _selectedItemId.value = null
    }

    fun setLanguage(language: UiLanguage) {
        _localLanguageOverride.value = language
        viewModelScope.launch {
            repository.saveUserLanguage(currentUserId, language)
        }
    }

    fun toggleLanguage() {
        val next = if (uiState.value.language == UiLanguage.EN) UiLanguage.HI else UiLanguage.EN
        setLanguage(next)
    }

    fun copyPrompt(item: GalleryItem, successMessage: String) {
        MediaUtils.copyToClipboard(appContext, item.titleEn, item.promptText)
        viewModelScope.launch {
            repository.incrementCopies(item.id)
        }
        _snackbarMessage.tryEmit(successMessage)
    }

    fun toggleLike(item: GalleryItem) {
        val currentlyLiked = uiState.value.likedIds.contains(item.id)
        viewModelScope.launch {
            repository.toggleLike(currentUserId, item.id, currentlyLiked)
        }
    }

    fun downloadItem(item: GalleryItem, notAllowedMsg: String, successMsg: String, failedMsg: String) {
        if (!item.allowDownload) {
            _snackbarMessage.tryEmit(notAllowedMsg)
            return
        }
        if (_isDownloading.value) return
        _isDownloading.value = true
        viewModelScope.launch {
            val result = MediaUtils.downloadMediaToGallery(appContext, item)
            _isDownloading.value = false
            result.onSuccess { fileName ->
                _snackbarMessage.tryEmit("$successMsg • $fileName")
            }.onFailure {
                _snackbarMessage.tryEmit(failedMsg)
            }
        }
    }

    fun shareItem(item: GalleryItem) {
        viewModelScope.launch {
            MediaUtils.shareGalleryItem(appContext, item)
        }
    }

    fun saveItem(
        existing: GalleryItem?,
        titleEn: String,
        titleHi: String,
        promptText: String,
        promptHi: String,
        mediaType: MediaType,
        category: String,
        aiModel: String,
        aspectRatio: Double,
        mediaSource: String,
        thumbnailSource: String,
        published: Boolean,
        allowDownload: Boolean,
        successMsg: String,
        errorMsg: String
    ) {
        if (!isOwnerAdmin) return
        viewModelScope.launch {
            val res = if (existing == null) {
                repository.createItem(
                    titleEn = titleEn,
                    titleHi = titleHi,
                    promptText = promptText,
                    promptHi = promptHi,
                    mediaType = mediaType,
                    category = category,
                    aiModel = aiModel,
                    aspectRatio = aspectRatio,
                    mediaSource = mediaSource,
                    thumbnailSource = thumbnailSource,
                    published = published,
                    allowDownload = allowDownload
                )
            } else {
                repository.updateItem(
                    itemId = existing.id,
                    titleEn = titleEn,
                    titleHi = titleHi,
                    promptText = promptText,
                    promptHi = promptHi,
                    mediaType = mediaType,
                    category = category,
                    aiModel = aiModel,
                    aspectRatio = aspectRatio,
                    mediaSource = mediaSource,
                    thumbnailSource = thumbnailSource,
                    published = published,
                    allowDownload = allowDownload
                )
            }
            res.onSuccess {
                _snackbarMessage.tryEmit(successMsg)
            }.onFailure {
                _snackbarMessage.tryEmit(errorMsg)
            }
        }
    }

    fun togglePublished(item: GalleryItem) {
        if (!isOwnerAdmin) return
        viewModelScope.launch {
            repository.setPublished(item.id, !item.published)
        }
    }

    fun deleteItem(item: GalleryItem, deletedMsg: String) {
        if (!isOwnerAdmin) return
        viewModelScope.launch {
            if (_selectedItemId.value == item.id) {
                _selectedItemId.value = null
            }
            repository.deleteItem(item.id).onSuccess {
                _snackbarMessage.tryEmit(deletedMsg)
            }
        }
    }

    private data class FilterParams(
        val tab: AppTab,
        val query: String,
        val filter: GalleryFilter,
        val category: String?,
        val itemId: String?
    )
}
