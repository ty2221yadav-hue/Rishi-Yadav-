package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.signOut
import com.example.data.GalleryRepository
import com.example.data.UiLanguage
import com.example.ui.AppTab
import com.example.ui.GalleryViewModel
import com.example.ui.components.RishiBottomBar
import com.example.ui.components.RishiNavigationRail
import com.example.ui.screens.AdminScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DetailScreen
import com.example.ui.screens.GalleryScreen
import com.example.ui.screens.InfoScreen
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.FireOrange
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.RishiYaduvanshiTheme
import com.example.ui.theme.TextPrimary
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.collectLatest

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(ObsidianBg.toArgb()),
            navigationBarStyle = SystemBarStyle.dark(ObsidianBg.toArgb())
        )
        super.onCreate(savedInstanceState)
        setContent {
            RishiAppGate()
        }
    }
}

@Composable
private fun RishiAppGate() {
    var currentUser by remember { mutableStateOf<FirebaseUser?>(Firebase.auth.currentUser) }
    var preAuthLanguage by remember { mutableStateOf(UiLanguage.EN) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose {
            Firebase.auth.removeAuthStateListener(listener)
        }
    }

    val user = currentUser
    if (user == null) {
        RishiYaduvanshiTheme(language = preAuthLanguage) {
            AuthScreen(
                language = preAuthLanguage,
                onToggleLanguage = {
                    preAuthLanguage = if (preAuthLanguage == UiLanguage.EN) UiLanguage.HI else UiLanguage.EN
                },
                onAuthSuccess = {
                    currentUser = Firebase.auth.currentUser
                }
            )
        }
    } else {
        val uid = user.uid
        key(uid) {
            val viewModel: GalleryViewModel = viewModel(
                key = uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY]) {
                            "APPLICATION_KEY missing from CreationExtras"
                        }
                        val databaseId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(databaseId)
                        GalleryViewModel(
                            repository = GalleryRepository(db),
                            appContext = app.applicationContext,
                            currentUserId = uid,
                            userEmail = user.email.orEmpty(),
                            isEmailVerified = user.isEmailVerified
                        )
                    }
                }
            )
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            RishiYaduvanshiTheme(language = uiState.language) {
                RishiAuthenticatedRoot(
                    viewModel = viewModel,
                    uiState = uiState
                )
            }
        }
    }
}

@Composable
private fun RishiAuthenticatedRoot(
    viewModel: GalleryViewModel,
    uiState: com.example.ui.GalleryUiState
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val strings = LocalAppStrings.current
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.snackbarMessage.collectLatest { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val handleSignOut: () -> Unit = {
        signOut(credentialManager = credentialManager, scope = scope)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        val selectedItem = uiState.selectedItem
        if (selectedItem != null) {
            DetailScreen(
                item = selectedItem,
                language = uiState.language,
                isLiked = uiState.likedIds.contains(selectedItem.id),
                isDownloading = uiState.isDownloading,
                onBack = { viewModel.closeDetail() },
                onCopyPrompt = { viewModel.copyPrompt(selectedItem, strings.promptCopied) },
                onDownload = {
                    viewModel.downloadItem(
                        item = selectedItem,
                        notAllowedMsg = strings.downloadNotAllowed,
                        successMsg = strings.downloadSuccess,
                        failedMsg = strings.downloadFailed
                    )
                },
                onShare = { viewModel.shareItem(selectedItem) },
                onToggleLike = { viewModel.toggleLike(selectedItem) }
            )
        } else {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useRail = maxWidth >= 600.dp
                val columnCount = when {
                    maxWidth >= 900.dp -> 4
                    maxWidth >= 600.dp -> 3
                    else -> 2
                }

                Scaffold(
                    containerColor = ObsidianBg,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = {
                        SnackbarHost(snackbarHostState) { data ->
                            Snackbar(
                                snackbarData = data,
                                containerColor = CharcoalElevated,
                                contentColor = TextPrimary,
                                actionColor = FireOrange
                            )
                        }
                    },
                    bottomBar = {
                        if (!useRail) {
                            RishiBottomBar(
                                selectedTab = uiState.selectedTab,
                                onSelectTab = viewModel::selectTab
                            )
                        }
                    }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        if (useRail) {
                            RishiNavigationRail(
                                selectedTab = uiState.selectedTab,
                                onSelectTab = viewModel::selectTab
                            )
                        }

                        when (uiState.selectedTab) {
                            AppTab.GALLERY -> GalleryScreen(
                                uiState = uiState,
                                columnCount = columnCount,
                                videosOnlyMode = false,
                                onToggleLanguage = viewModel::toggleLanguage,
                                onSearchChange = viewModel::updateSearchQuery,
                                onSelectFilter = viewModel::selectFilter,
                                onSelectCategory = viewModel::selectCategory,
                                onOpenDetail = viewModel::openDetail,
                                onCopyPrompt = { viewModel.copyPrompt(it, strings.promptCopied) },
                                onToggleLike = viewModel::toggleLike,
                                modifier = Modifier.weight(1f)
                            )

                            AppTab.VIDEOS -> GalleryScreen(
                                uiState = uiState,
                                columnCount = columnCount,
                                videosOnlyMode = true,
                                onToggleLanguage = viewModel::toggleLanguage,
                                onSearchChange = viewModel::updateSearchQuery,
                                onSelectFilter = viewModel::selectFilter,
                                onSelectCategory = viewModel::selectCategory,
                                onOpenDetail = viewModel::openDetail,
                                onCopyPrompt = { viewModel.copyPrompt(it, strings.promptCopied) },
                                onToggleLike = viewModel::toggleLike,
                                modifier = Modifier.weight(1f)
                            )

                            AppTab.ADMIN -> AdminScreen(
                                uiState = uiState,
                                onSignOut = handleSignOut,
                                onSaveItem = { existing, tEn, tHi, prompt, pHi, type, cat, model, ratio, src, thumb, pub, dl ->
                                    viewModel.saveItem(
                                        existing = existing,
                                        titleEn = tEn,
                                        titleHi = tHi,
                                        promptText = prompt,
                                        promptHi = pHi,
                                        mediaType = type,
                                        category = cat,
                                        aiModel = model,
                                        aspectRatio = ratio,
                                        mediaSource = src,
                                        thumbnailSource = thumb,
                                        published = pub,
                                        allowDownload = dl,
                                        successMsg = strings.savedSuccess,
                                        errorMsg = strings.downloadFailed
                                    )
                                },
                                onTogglePublished = viewModel::togglePublished,
                                onDeleteItem = { viewModel.deleteItem(it, strings.deletedSuccess) },
                                modifier = Modifier.weight(1f)
                            )

                            AppTab.INFO -> InfoScreen(
                                language = uiState.language,
                                userEmail = uiState.userEmail,
                                isOwnerAdmin = uiState.isOwnerAdmin,
                                onSelectLanguage = viewModel::setLanguage,
                                onSignOut = handleSignOut,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}
