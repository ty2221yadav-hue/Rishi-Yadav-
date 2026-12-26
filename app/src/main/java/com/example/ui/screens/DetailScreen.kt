package com.example.ui.screens

import android.widget.VideoView
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import com.example.data.GalleryItem
import com.example.data.MediaUtils
import com.example.data.UiLanguage
import com.example.data.localizeCategory
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.CharcoalBorder
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.FireOrange
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.OnOrange
import com.example.ui.theme.OrangeTint
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import kotlinx.coroutines.delay

@Composable
fun DetailScreen(
    item: GalleryItem,
    language: UiLanguage,
    isLiked: Boolean,
    isDownloading: Boolean,
    onBack: () -> Unit,
    onCopyPrompt: () -> Unit,
    onDownload: () -> Unit,
    onShare: () -> Unit,
    onToggleLike: () -> Unit
) {
    val strings = LocalAppStrings.current
    val scrollState = rememberScrollState()

    BackHandler(onBack = onBack)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("detail_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = strings.cancel,
                    tint = TextPrimary
                )
            }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (item.isVideo) FireOrange else CharcoalElevated,
                border = if (item.isVideo) null else BorderStroke(1.dp, CharcoalBorder)
            ) {
                Text(
                    text = if (item.isVideo) strings.videoBadge else strings.photoBadge,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = if (item.isVideo) OnOrange else TextPrimary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onToggleLike,
                    modifier = Modifier.testTag("detail_like_button")
                ) {
                    Icon(
                        imageVector = if (isLiked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = strings.likesLabel,
                        tint = if (isLiked) FireOrange else TextPrimary
                    )
                }
                IconButton(
                    onClick = onShare,
                    modifier = Modifier.testTag("detail_share_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Share,
                        contentDescription = strings.share,
                        tint = TextPrimary
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp)
                .widthIn(max = 680.dp)
                .align(Alignment.CenterHorizontally)
        ) {
            // Media Canvas
            if (item.isVideo) {
                BuiltInVideoPlayer(
                    item = item,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                )
            } else {
                ZoomablePhotoViewer(
                    item = item,
                    language = language,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Title & Stats
            Text(
                text = item.localizedTitle(language),
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary
            )
            if (language == UiLanguage.EN && item.titleHi.isNotBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = item.titleHi,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextTertiary
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MetaBadge(
                    label = item.aiModel,
                    highlighted = true
                )
                MetaBadge(
                    label = localizeCategory(item.category, strings),
                    highlighted = false
                )
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = "${item.likesCount} ${strings.likesLabel} • ${item.copiesCount} ${strings.copiesLabel}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextTertiary
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Primary Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onCopyPrompt,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = FireOrange,
                        contentColor = OnOrange
                    ),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(vertical = 14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("detail_copy_prompt_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.ContentCopy,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = strings.copyPrompt,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                }

                OutlinedButton(
                    onClick = onDownload,
                    enabled = !isDownloading,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(
                        1.dp,
                        if (item.allowDownload) FireOrange.copy(alpha = 0.7f) else CharcoalBorder
                    ),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = if (item.allowDownload) AmberGlow else TextTertiary
                    ),
                    contentPadding = PaddingValues(vertical = 14.dp, horizontal = 14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("detail_download_button")
                ) {
                    if (isDownloading) {
                        CircularProgressIndicator(
                            color = FireOrange,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.downloading, maxLines = 1)
                    } else {
                        Icon(
                            imageVector = if (item.allowDownload) Icons.Filled.Download else Icons.Filled.Lock,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (item.isVideo) strings.downloadVideo else strings.downloadPhoto,
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Prompt Box
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = CharcoalElevated,
                border = BorderStroke(1.dp, CharcoalBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = FireOrange,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = strings.promptLabel,
                            style = MaterialTheme.typography.titleSmall,
                            color = AmberGlow
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = item.promptText,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            lineHeight = MaterialTheme.typography.bodyLarge.lineHeight
                        ),
                        color = TextPrimary,
                        modifier = Modifier.testTag("detail_prompt_text")
                    )

                    if (item.promptHi.isNotBlank()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = ObsidianBg,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = item.promptHi,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Share Full Row
            OutlinedButton(
                onClick = onShare,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, CharcoalBorder),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary),
                contentPadding = PaddingValues(vertical = 13.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("detail_share_full_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Share,
                    contentDescription = null,
                    tint = FireOrange,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "${strings.share} • ${strings.brandTitle}",
                    style = MaterialTheme.typography.labelLarge
                )
            }

            Spacer(modifier = Modifier.height(28.dp))
        }
    }
}

@Composable
private fun ZoomablePhotoViewer(
    item: GalleryItem,
    language: UiLanguage,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val model = MediaUtils.resolveCoilModel(context, item.mediaSource)
    val previewPainter = if (LocalInspectionMode.current && item.mediaSource.startsWith("res:")) {
        val resId = MediaUtils.resolveDrawableResId(context, item.mediaSource)
        if (resId != 0) painterResource(resId) else null
    } else null

    var scale by remember { mutableFloatStateOf(1f) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = modifier
            .aspectRatio(item.aspectRatioFloat())
            .background(CharcoalElevated)
            .border(1.dp, CharcoalBorder, RoundedCornerShape(24.dp))
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, zoom, _ ->
                    val newScale = (scale * zoom).coerceIn(1f, 3.2f)
                    scale = newScale
                    if (newScale > 1f) {
                        offsetX = (offsetX + pan.x).coerceIn(-300f, 300f)
                        offsetY = (offsetY + pan.y).coerceIn(-300f, 300f)
                    } else {
                        offsetX = 0f
                        offsetY = 0f
                    }
                }
            }
    ) {
        if (model != null) {
            AsyncImage(
                model = model,
                contentDescription = item.localizedTitle(language),
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer(
                        scaleX = scale,
                        scaleY = scale,
                        translationX = offsetX,
                        translationY = offsetY
                    )
            )
        }
    }
}

@Composable
private fun BuiltInVideoPlayer(
    item: GalleryItem,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val videoUri = remember(item.mediaSource) { MediaUtils.resolveVideoUri(context, item.mediaSource) }

    var videoViewRef by remember { mutableStateOf<VideoView?>(null) }
    var isPlaying by remember { mutableStateOf(true) }
    var isPrepared by remember { mutableStateOf(false) }
    var durationMs by remember { mutableIntStateOf(0) }
    var positionMs by remember { mutableIntStateOf(0) }

    LaunchedEffect(isPlaying, isPrepared) {
        while (isPlaying && isPrepared) {
            videoViewRef?.let { view ->
                positionMs = runCatching { view.currentPosition }.getOrDefault(positionMs)
                if (durationMs == 0) {
                    durationMs = runCatching { view.duration }.getOrDefault(0)
                }
            }
            delay(250)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching {
                videoViewRef?.stopPlayback()
            }
        }
    }

    Column(
        modifier = modifier
            .background(CharcoalElevated)
            .border(1.dp, FireOrange.copy(alpha = 0.45f), RoundedCornerShape(24.dp))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(item.aspectRatioFloat().coerceAtLeast(0.75f))
                .background(ObsidianBg)
                .clickable {
                    videoViewRef?.let { view ->
                        if (view.isPlaying) {
                            view.pause()
                            isPlaying = false
                        } else {
                            view.start()
                            isPlaying = true
                        }
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            if (videoUri != null) {
                AndroidView(
                    factory = { ctx ->
                        VideoView(ctx).apply {
                            setVideoURI(videoUri)
                            setOnPreparedListener { mp ->
                                mp.isLooping = true
                                isPrepared = true
                                durationMs = mp.duration
                                start()
                                isPlaying = true
                            }
                            setOnErrorListener { _, _, _ ->
                                isPlaying = false
                                true
                            }
                            videoViewRef = this
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }

            if (!isPrepared) {
                CircularProgressIndicator(color = FireOrange)
            } else if (!isPlaying) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(ObsidianBg.copy(alpha = 0.78f))
                        .border(2.dp, FireOrange, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = strings.playLabel,
                        tint = FireOrange,
                        modifier = Modifier.size(36.dp)
                    )
                }
            }
        }

        // Video Controls Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = {
                    videoViewRef?.let { view ->
                        if (view.isPlaying) {
                            view.pause()
                            isPlaying = false
                        } else {
                            view.start()
                            isPlaying = true
                        }
                    }
                },
                modifier = Modifier.testTag("video_play_pause_button")
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = if (isPlaying) strings.pauseLabel else strings.playLabel,
                    tint = FireOrange
                )
            }

            Slider(
                value = if (durationMs > 0) positionMs.toFloat().coerceIn(0f, durationMs.toFloat()) else 0f,
                onValueChange = { value ->
                    positionMs = value.toInt()
                    videoViewRef?.seekTo(positionMs)
                },
                valueRange = 0f..(if (durationMs > 0) durationMs.toFloat() else 1f),
                colors = SliderDefaults.colors(
                    thumbColor = FireOrange,
                    activeTrackColor = FireOrange,
                    inactiveTrackColor = CharcoalBorder
                ),
                modifier = Modifier.weight(1f)
            )

            Text(
                text = "${formatTime(positionMs)} / ${formatTime(durationMs)}",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
                modifier = Modifier.padding(end = 8.dp)
            )
        }
    }
}

@Composable
private fun MetaBadge(label: String, highlighted: Boolean) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (highlighted) OrangeTint else CharcoalElevated,
        border = BorderStroke(1.dp, if (highlighted) FireOrange.copy(alpha = 0.5f) else CharcoalBorder)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = if (highlighted) AmberGlow else TextSecondary,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }
}

private fun formatTime(ms: Int): String {
    val totalSeconds = (ms / 1000).coerceAtLeast(0)
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "%d:%02d".format(minutes, seconds)
}
