package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.ALL_CATEGORIES
import com.example.data.GalleryItem
import com.example.data.GalleryRepository
import com.example.data.MediaType
import com.example.data.MediaUtils
import com.example.data.UiLanguage
import com.example.data.localizeCategory
import com.example.ui.GalleryUiState
import com.example.ui.components.FilterChipPill
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.CharcoalBorder
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.DangerRed
import com.example.ui.theme.FireOrange
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.OnOrange
import com.example.ui.theme.OrangeTint
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary

private val bundledArtworkOptions = listOf(
    "Cyber Temple" to "res:img_gallery_cyber_temple_1798214638686",
    "Royal Portrait" to "res:img_gallery_royal_portrait_1798214639991",
    "Obsidian Lotus" to "res:img_gallery_cosmic_lotus_1798214640473",
    "Neon Superbike" to "res:img_gallery_neon_rider_1798214639768"
)

private val bundledVideoOptions = listOf(
    "Lotus Loop (MP4)" to "raw:video_cosmic_lotus",
    "Superbike Reel (MP4)" to "raw:video_neon_rider"
)

@Composable
fun AdminScreen(
    uiState: GalleryUiState,
    onSignOut: () -> Unit,
    onSaveItem: (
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
        allowDownload: Boolean
    ) -> Unit,
    onTogglePublished: (GalleryItem) -> Unit,
    onDeleteItem: (GalleryItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    var showEditor by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<GalleryItem?>(null) }
    var pendingDelete by remember { mutableStateOf<GalleryItem?>(null) }

    if (showEditor && uiState.isOwnerAdmin) {
        AdminEditorScreen(
            existing = editingItem,
            onCancel = {
                showEditor = false
                editingItem = null
            },
            onSave = { titleEn, titleHi, prompt, promptHi, type, cat, model, ratio, src, thumb, pub, allowDl ->
                onSaveItem(
                    editingItem, titleEn, titleHi, prompt, promptHi,
                    type, cat, model, ratio, src, thumb, pub, allowDl
                )
                showEditor = false
                editingItem = null
            }
        )
        return
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        if (!uiState.isOwnerAdmin) {
            ReadOnlyAccessPanel(
                userEmail = uiState.userEmail,
                language = uiState.language,
                onSignOut = onSignOut
            )
        } else {
            val totalCount = uiState.allItems.size
            val liveCount = uiState.allItems.count { it.published }
            val draftCount = totalCount - liveCount

            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("admin_dashboard_list")
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.adminTitle,
                                style = MaterialTheme.typography.headlineMedium,
                                color = TextPrimary
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = SuccessGreen,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = uiState.userEmail,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SuccessGreen
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = onSignOut,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, CharcoalBorder),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = TextSecondary),
                            modifier = Modifier.testTag("admin_sign_out_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Logout,
                                contentDescription = "Sign out",
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (uiState.language == UiLanguage.HI) "लॉगआउट" else "Sign out")
                        }
                    }
                }

                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = OrangeTint,
                        border = BorderStroke(1.dp, FireOrange.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (uiState.language == UiLanguage.HI) {
                                "Cloud Firestore सिंक सक्रिय है। केवल सत्यापित मालिक (${GalleryRepository.AUTHORIZED_OWNER_EMAIL}) ही सामग्री अपलोड, एडिट और डिलीट कर सकते हैं। फ़ोटो/वीडियो के लिए सुरक्षित HTTPS लिंक या इन-बिल्ट मीडिया चुनें।"
                            } else {
                                "Cloud Firestore sync active. Only the verified owner (${GalleryRepository.AUTHORIZED_OWNER_EMAIL}) can upload, edit, publish, or delete. Attach secure https:// media URLs or built-in showcase media (Firebase Storage requires Blaze billing)."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = AmberGlow,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StatCard(strings.adminStatsTotal, totalCount.toString(), TextPrimary, Modifier.weight(1f))
                        StatCard(strings.adminStatsPublished, liveCount.toString(), SuccessGreen, Modifier.weight(1f))
                        StatCard(strings.adminStatsDrafts, draftCount.toString(), AmberGlow, Modifier.weight(1f))
                    }
                }

                item {
                    Button(
                        onClick = {
                            editingItem = null
                            showEditor = true
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = FireOrange,
                            contentColor = OnOrange
                        ),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(vertical = 14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_new_upload_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = strings.newUpload,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }

                items(uiState.allItems, key = { it.id }) { item ->
                    AdminItemRow(
                        item = item,
                        onEdit = {
                            editingItem = item
                            showEditor = true
                        },
                        onTogglePublish = { onTogglePublished(item) },
                        onDelete = { pendingDelete = item }
                    )
                }

                item { Spacer(modifier = Modifier.height(24.dp)) }
            }
        }
    }

    pendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            containerColor = CharcoalElevated,
            title = { Text(strings.deleteConfirmTitle, color = TextPrimary) },
            text = { Text(strings.deleteConfirmBody, color = TextSecondary) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteItem(target)
                        pendingDelete = null
                    },
                    modifier = Modifier.testTag("confirm_delete_button")
                ) {
                    Text(strings.delete, color = DangerRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text(strings.cancel, color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun ReadOnlyAccessPanel(
    userEmail: String,
    language: UiLanguage,
    onSignOut: () -> Unit
) {
    val strings = LocalAppStrings.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp)
            .widthIn(max = 460.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(68.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(OrangeTint)
                .border(1.dp, FireOrange.copy(alpha = 0.6f), RoundedCornerShape(20.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.Lock,
                contentDescription = null,
                tint = FireOrange,
                modifier = Modifier.size(32.dp)
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = strings.ownerBadge,
            style = MaterialTheme.typography.headlineMedium,
            color = TextPrimary,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = if (language == UiLanguage.HI) {
                "केवल सत्यापित मालिक (${GalleryRepository.AUTHORIZED_OWNER_EMAIL}) ही सामग्री अपलोड, एडिट, पब्लिश और डिलीट कर सकते हैं।"
            } else {
                "Only the verified Google account (${GalleryRepository.AUTHORIZED_OWNER_EMAIL}) can upload, edit, publish, or delete gallery items."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(16.dp))
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = CharcoalElevated,
            border = BorderStroke(1.dp, CharcoalBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = if (language == UiLanguage.HI) "आपका वर्तमान अकाउंट" else "Signed in as",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextTertiary
                )
                Text(
                    text = userEmail.ifBlank { "Google User" },
                    style = MaterialTheme.typography.titleSmall,
                    color = AmberGlow
                )
            }
        }
        Spacer(modifier = Modifier.height(20.dp))
        OutlinedButton(
            onClick = onSignOut,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, FireOrange.copy(alpha = 0.7f)),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = AmberGlow),
            contentPadding = PaddingValues(vertical = 12.dp, horizontal = 20.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("switch_account_sign_out_button")
        ) {
            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(if (language == UiLanguage.HI) "अकाउंट बदलें / लॉगआउट" else "Switch Account / Sign Out")
        }
    }
}

@Composable
private fun AdminItemRow(
    item: GalleryItem,
    onEdit: () -> Unit,
    onTogglePublish: () -> Unit,
    onDelete: () -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val model = MediaUtils.resolveCoilModel(context, item.effectiveThumbnail())

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = CharcoalElevated,
        border = BorderStroke(1.dp, CharcoalBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(68.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(ObsidianBg)
            ) {
                if (model != null) {
                    AsyncImage(
                        model = model,
                        contentDescription = item.titleEn,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (item.published) SuccessGreen.copy(alpha = 0.2f) else AmberGlow.copy(alpha = 0.2f)
                    ) {
                        Text(
                            text = if (item.published) strings.statusPublished else strings.statusDraft,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (item.published) SuccessGreen else AmberGlow,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        text = if (item.isVideo) strings.videoBadge else strings.photoBadge,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextTertiary
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = item.titleEn,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${item.aiModel} • ${localizeCategory(item.category, strings)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextTertiary,
                    maxLines = 1
                )
            }
            IconButton(
                onClick = onTogglePublish,
                modifier = Modifier.testTag("admin_publish_toggle_${item.id}")
            ) {
                Icon(
                    imageVector = if (item.published) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                    contentDescription = strings.publishToggle,
                    tint = if (item.published) SuccessGreen else TextTertiary
                )
            }
            IconButton(
                onClick = onEdit,
                modifier = Modifier.testTag("admin_edit_${item.id}")
            ) {
                Icon(
                    imageVector = Icons.Filled.Edit,
                    contentDescription = strings.editItem,
                    tint = AmberGlow
                )
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("admin_delete_${item.id}")
            ) {
                Icon(
                    imageVector = Icons.Filled.Delete,
                    contentDescription = strings.delete,
                    tint = DangerRed
                )
            }
        }
    }
}

@Composable
private fun AdminEditorScreen(
    existing: GalleryItem?,
    onCancel: () -> Unit,
    onSave: (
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
        allowDownload: Boolean
    ) -> Unit
) {
    val strings = LocalAppStrings.current

    var titleEn by remember { mutableStateOf(existing?.titleEn.orEmpty()) }
    var titleHi by remember { mutableStateOf(existing?.titleHi.orEmpty()) }
    var promptText by remember { mutableStateOf(existing?.promptText.orEmpty()) }
    var promptHi by remember { mutableStateOf(existing?.promptHi.orEmpty()) }
    var mediaType by remember {
        mutableStateOf(if (existing?.isVideo == true) MediaType.VIDEO else MediaType.PHOTO)
    }
    var category by remember { mutableStateOf(existing?.category ?: ALL_CATEGORIES.first()) }
    var aiModel by remember { mutableStateOf(existing?.aiModel ?: "Midjourney v6.1") }
    var aspectRatio by remember { mutableDoubleStateOf(existing?.aspectRatio ?: 0.75) }
    var mediaSource by remember { mutableStateOf(existing?.mediaSource.orEmpty()) }
    var thumbnailSource by remember { mutableStateOf(existing?.thumbnailSource.orEmpty()) }
    var urlInput by remember {
        mutableStateOf(if (existing?.mediaSource?.startsWith("https://") == true) existing.mediaSource else "")
    }
    var thumbUrlInput by remember {
        mutableStateOf(if (existing?.thumbnailSource?.startsWith("https://") == true) existing.thumbnailSource else "")
    }
    var published by remember { mutableStateOf(existing?.published ?: true) }
    var allowDownload by remember { mutableStateOf(existing?.allowDownload ?: true) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    BackHandler(onBack = onCancel)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onCancel, modifier = Modifier.testTag("editor_back_button")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.cancel, tint = TextPrimary)
            }
            Text(
                text = if (existing == null) strings.newUpload else strings.editItem,
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FilterChipPill(
                    label = strings.photoBadge,
                    selected = mediaType == MediaType.PHOTO,
                    onClick = { mediaType = MediaType.PHOTO },
                    testTag = "editor_type_photo",
                    modifier = Modifier.weight(1f)
                )
                FilterChipPill(
                    label = strings.videoBadge,
                    selected = mediaType == MediaType.VIDEO,
                    onClick = { mediaType = MediaType.VIDEO },
                    testTag = "editor_type_video",
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedTextField(
                value = urlInput,
                onValueChange = {
                    urlInput = it
                    errorMsg = null
                },
                label = { Text(strings.orHttpsUrl) },
                placeholder = { Text(strings.urlHint) },
                singleLine = true,
                colors = adminTextFieldColors(),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("editor_url_input")
            )

            Text("Or pick built-in showcase media:", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val options = if (mediaType == MediaType.VIDEO) bundledVideoOptions else bundledArtworkOptions
                items(options) { (label, key) ->
                    FilterChipPill(
                        label = label,
                        selected = urlInput.isBlank() && mediaSource == key,
                        onClick = {
                            mediaSource = key
                            urlInput = ""
                            errorMsg = null
                        },
                        testTag = "editor_preset_${label.lowercase().replace(" ", "_")}"
                    )
                }
            }

            if (mediaType == MediaType.VIDEO) {
                OutlinedTextField(
                    value = thumbUrlInput,
                    onValueChange = { thumbUrlInput = it },
                    label = { Text("Cover Thumbnail HTTPS URL (optional)") },
                    singleLine = true,
                    colors = adminTextFieldColors(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(bundledArtworkOptions) { (label, key) ->
                        FilterChipPill(
                            label = label,
                            selected = thumbUrlInput.isBlank() && thumbnailSource == key,
                            onClick = {
                                thumbnailSource = key
                                thumbUrlInput = ""
                            },
                            testTag = "editor_thumb_${label.lowercase().replace(" ", "_")}"
                        )
                    }
                }
            }

            OutlinedTextField(
                value = titleEn,
                onValueChange = { titleEn = it; errorMsg = null },
                label = { Text(strings.titleEnLabel) },
                singleLine = true,
                colors = adminTextFieldColors(),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("editor_title_en_input")
            )

            OutlinedTextField(
                value = titleHi,
                onValueChange = { titleHi = it },
                label = { Text(strings.titleHiLabel) },
                singleLine = true,
                colors = adminTextFieldColors(),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = promptText,
                onValueChange = { promptText = it; errorMsg = null },
                label = { Text(strings.promptInputLabel) },
                minLines = 3,
                maxLines = 6,
                colors = adminTextFieldColors(),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("editor_prompt_input")
            )

            OutlinedTextField(
                value = promptHi,
                onValueChange = { promptHi = it },
                label = { Text(strings.promptHiInputLabel) },
                minLines = 2,
                maxLines = 4,
                colors = adminTextFieldColors(),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = aiModel,
                onValueChange = { aiModel = it },
                label = { Text(strings.aiModelLabel) },
                singleLine = true,
                colors = adminTextFieldColors(),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Text(strings.categoryLabel, style = MaterialTheme.typography.labelLarge, color = TextSecondary)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(ALL_CATEGORIES) { cat ->
                    FilterChipPill(
                        label = localizeCategory(cat, strings),
                        selected = category == cat,
                        onClick = { category = cat },
                        testTag = "editor_cat_${cat.lowercase()}"
                    )
                }
            }

            Text(strings.aspectRatioLabel, style = MaterialTheme.typography.labelLarge, color = TextSecondary)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("3:4" to 0.75, "1:1" to 1.0, "4:3" to 1.33).forEach { (label, ratio) ->
                    FilterChipPill(
                        label = label,
                        selected = kotlin.math.abs(aspectRatio - ratio) < 0.05,
                        onClick = { aspectRatio = ratio },
                        testTag = "editor_ratio_$label",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            ToggleOptionRow(
                label = strings.publishToggle,
                checked = published,
                onCheckedChange = { published = it }
            )
            ToggleOptionRow(
                label = strings.allowDownloadToggle,
                checked = allowDownload,
                onCheckedChange = { allowDownload = it }
            )

            errorMsg?.let { err ->
                Text(err, style = MaterialTheme.typography.bodySmall, color = DangerRed)
            }

            Button(
                onClick = {
                    val finalSource = if (urlInput.isNotBlank()) urlInput.trim() else mediaSource.trim()
                    val finalThumb = if (thumbUrlInput.isNotBlank()) thumbUrlInput.trim() else thumbnailSource.trim()
                    when {
                        titleEn.isBlank() || promptText.isBlank() || finalSource.isBlank() -> {
                            errorMsg = strings.requiredFieldsError
                        }
                        urlInput.isNotBlank() && !MediaUtils.isValidHttpsUrl(urlInput) -> {
                            errorMsg = strings.invalidUrlError
                        }
                        thumbUrlInput.isNotBlank() && !MediaUtils.isValidHttpsUrl(thumbUrlInput) -> {
                            errorMsg = strings.invalidUrlError
                        }
                        else -> {
                            onSave(
                                titleEn,
                                titleHi,
                                promptText,
                                promptHi,
                                mediaType,
                                category,
                                aiModel,
                                aspectRatio,
                                finalSource,
                                finalThumb,
                                published,
                                allowDownload
                            )
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = FireOrange, contentColor = OnOrange),
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(vertical = 14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("editor_save_button")
            ) {
                Text(
                    text = strings.saveItem,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun ToggleOptionRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = CharcoalElevated,
        border = BorderStroke(1.dp, CharcoalBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = OnOrange,
                    checkedTrackColor = FireOrange
                )
            )
        }
    }
}

@Composable
private fun StatCard(label: String, value: String, valueColor: Color, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = CharcoalElevated,
        border = BorderStroke(1.dp, CharcoalBorder),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 14.dp, horizontal = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = valueColor
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextTertiary
            )
        }
    }
}

@Composable
private fun adminTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = FireOrange,
    unfocusedBorderColor = CharcoalBorder,
    focusedLabelColor = AmberGlow,
    unfocusedLabelColor = TextTertiary,
    cursorColor = FireOrange,
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary
)
