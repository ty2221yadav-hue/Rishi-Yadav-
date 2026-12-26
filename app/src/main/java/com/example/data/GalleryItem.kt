package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class MediaType {
    PHOTO,
    VIDEO
}

enum class GalleryFilter {
    LATEST,
    ALL,
    PHOTOS,
    VIDEOS
}

@Keep
@IgnoreExtraProperties
data class GalleryItem(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val titleEn: String = "",
    val titleHi: String = "",
    val promptText: String = "",
    val promptHi: String = "",
    val mediaType: String = MediaType.PHOTO.name,
    val category: String = "Portraits",
    val aiModel: String = "Midjourney v6.1",
    val aspectRatio: Double = 0.75,
    val mediaSource: String = "",
    val thumbnailSource: String = "",
    val published: Boolean = true,
    val allowDownload: Boolean = true,
    val featured: Boolean = false,
    val likesCount: Long = 0L,
    val copiesCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val isVideo: Boolean get() = mediaType == MediaType.VIDEO.name

    fun aspectRatioFloat(): Float = aspectRatio.toFloat().coerceIn(0.65f, 1.55f)

    fun localizedTitle(language: UiLanguage): String =
        if (language == UiLanguage.HI && titleHi.isNotBlank()) titleHi else titleEn

    fun effectiveThumbnail(): String =
        if (thumbnailSource.isNotBlank()) thumbnailSource else mediaSource
}
