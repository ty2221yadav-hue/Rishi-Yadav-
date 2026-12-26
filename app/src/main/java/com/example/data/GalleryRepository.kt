package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class GalleryRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    companion object {
        const val COLLECTION_GALLERY = "gallery_items"
        const val COLLECTION_USERS = "users"
        const val SUBCOLLECTION_LIKES = "likes"
        const val AUTHORIZED_OWNER_EMAIL = "rishiyada490@gmail.com"
    }

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun observeGalleryItems(isOwnerAdmin: Boolean): Flow<List<GalleryItem>> {
        val uid = auth.currentUser?.uid
        val query = if (isOwnerAdmin) {
            db.collection(COLLECTION_GALLERY)
        } else {
            // Mandatory query alignment: rules are not filters
            db.collection(COLLECTION_GALLERY).whereEqualTo("published", true)
        }
        return query.snapshots()
            .map { snapshot ->
                snapshot.toObjects(GalleryItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val exToLog = firestoreError ?: (error as? Exception)
                if (exToLog != null && auth.currentUser?.uid == uid) {
                    handleFirestoreError(exToLog, OperationType.LIST, COLLECTION_GALLERY)
                }
                throw error
            }
    }

    fun observeLikedIds(userId: String): Flow<Set<String>> {
        val path = "$COLLECTION_USERS/$userId/$SUBCOLLECTION_LIKES"
        return db.collection(COLLECTION_USERS)
            .document(userId)
            .collection(SUBCOLLECTION_LIKES)
            .snapshots()
            .map { snapshot -> snapshot.documents.map { it.id }.toSet() }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val exToLog = firestoreError ?: (error as? Exception)
                if (exToLog != null && auth.currentUser?.uid == userId) {
                    handleFirestoreError(exToLog, OperationType.LIST, path)
                }
                throw error
            }
    }

    fun observeUserLanguage(userId: String): Flow<UiLanguage> {
        val path = "$COLLECTION_USERS/$userId"
        return db.collection(COLLECTION_USERS)
            .document(userId)
            .snapshots()
            .map { doc ->
                val code = doc.getString("language") ?: UiLanguage.EN.code
                if (code == UiLanguage.HI.code) UiLanguage.HI else UiLanguage.EN
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val exToLog = firestoreError ?: (error as? Exception)
                if (exToLog != null && auth.currentUser?.uid == userId) {
                    handleFirestoreError(exToLog, OperationType.GET, path)
                }
                throw error
            }
    }

    suspend fun saveUserLanguage(userId: String, language: UiLanguage): Result<Unit> {
        val path = "$COLLECTION_USERS/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val payload = mapOf(
                "userId" to uid,
                "language" to language.code,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection(COLLECTION_USERS).document(uid).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun createItem(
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
        featured: Boolean = false,
        customDocId: String? = null
    ): Result<Unit> {
        var docPath = COLLECTION_GALLERY
        return try {
            val uid = requireUserId()
            val col = db.collection(COLLECTION_GALLERY)
            val docRef = if (customDocId != null) col.document(customDocId) else col.document()
            docPath = docRef.path

            val payload = buildMap<String, Any> {
                put("ownerId", uid)
                put("titleEn", titleEn.trim().take(120))
                put("titleHi", titleHi.trim().take(120))
                put("promptText", promptText.trim().take(2000))
                if (promptHi.isNotBlank()) put("promptHi", promptHi.trim().take(2000))
                put("mediaType", mediaType.name)
                put("category", category.trim().take(40))
                put("aiModel", aiModel.trim().ifBlank { "AI Studio" }.take(80))
                put("aspectRatio", aspectRatio.coerceIn(0.5, 2.0))
                put("mediaSource", mediaSource.trim().take(1024))
                if (thumbnailSource.isNotBlank()) put("thumbnailSource", thumbnailSource.trim().take(1024))
                put("published", published)
                put("allowDownload", allowDownload)
                put("featured", featured)
                put("likesCount", 0L)
                put("copiesCount", 0L)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateItem(
        itemId: String,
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
    ): Result<Unit> {
        val docPath = "$COLLECTION_GALLERY/$itemId"
        return try {
            requireUserId()
            require(itemId.isNotBlank()) { "Item ID must not be blank" }
            val payload = buildMap<String, Any> {
                put("titleEn", titleEn.trim().take(120))
                put("titleHi", titleHi.trim().take(120))
                put("promptText", promptText.trim().take(2000))
                put("promptHi", promptHi.trim().take(2000))
                put("mediaType", mediaType.name)
                put("category", category.trim().take(40))
                put("aiModel", aiModel.trim().ifBlank { "AI Studio" }.take(80))
                put("aspectRatio", aspectRatio.coerceIn(0.5, 2.0))
                put("mediaSource", mediaSource.trim().take(1024))
                put("thumbnailSource", thumbnailSource.trim().take(1024))
                put("published", published)
                put("allowDownload", allowDownload)
                put("updatedAt", FieldValue.serverTimestamp())
            }
            db.collection(COLLECTION_GALLERY).document(itemId).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun setPublished(itemId: String, published: Boolean): Result<Unit> {
        val docPath = "$COLLECTION_GALLERY/$itemId"
        return try {
            requireUserId()
            db.collection(COLLECTION_GALLERY).document(itemId).update(
                mapOf(
                    "published" to published,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteItem(itemId: String): Result<Unit> {
        val docPath = "$COLLECTION_GALLERY/$itemId"
        return try {
            requireUserId()
            db.collection(COLLECTION_GALLERY).document(itemId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun incrementCopies(itemId: String): Result<Unit> {
        val docPath = "$COLLECTION_GALLERY/$itemId"
        return try {
            requireUserId()
            db.collection(COLLECTION_GALLERY).document(itemId).update(
                mapOf(
                    "copiesCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleLike(userId: String, itemId: String, currentlyLiked: Boolean): Result<Unit> {
        val likeRef = db.collection(COLLECTION_USERS)
            .document(userId)
            .collection(SUBCOLLECTION_LIKES)
            .document(itemId)
        val itemRef = db.collection(COLLECTION_GALLERY).document(itemId)
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val batch = db.batch()
            if (currentlyLiked) {
                batch.delete(likeRef)
                batch.update(
                    itemRef,
                    mapOf(
                        "likesCount" to FieldValue.increment(-1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.set(
                    likeRef,
                    mapOf(
                        "itemId" to itemId,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.update(
                    itemRef,
                    mapOf(
                        "likesCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "$COLLECTION_USERS/$userId/$SUBCOLLECTION_LIKES/$itemId")
            Result.failure(e)
        }
    }

    suspend fun seedInitialShowcaseIfEmpty(): Result<Unit> {
        return try {
            requireUserId()
            val existing = db.collection(COLLECTION_GALLERY).limit(1).get().await()
            if (!existing.isEmpty) return Result.success(Unit)

            val seeds = listOf(
                Triple(
                    "seed_cyber_varanasi",
                    MediaType.PHOTO,
                    mapOf(
                        "titleEn" to "Cyber Varanasi Midnight Ghats",
                        "titleHi" to "साइबर वाराणसी मध्यरात्रि घाट",
                        "promptText" to "Cinematic photorealistic wide angle of ancient Indian river ghat temple fused with subtle futuristic architecture at midnight, deep obsidian shadows, glowing warm saffron-orange floating lanterns reflecting on dark river water, volumetric mist, 35mm anamorphic lens, ultra-detailed 8k, dramatic chiaroscuro lighting --ar 3:4 --v 6.1",
                        "promptHi" to "प्राचीन भारतीय नदी घाट और फ्यूचरिस्टिक वास्तुकला का रात्रि दृश्य, काले पानी में केसरिया-नारंगी दियों का प्रतिबिंब और हल्का कोहरा।",
                        "category" to "Heritage",
                        "aiModel" to "Midjourney v6.1",
                        "aspectRatio" to 0.75,
                        "mediaSource" to "res:img_gallery_cyber_temple_1798214638686",
                        "thumbnailSource" to "",
                        "featured" to true,
                        "allowDownload" to true
                    )
                ),
                Triple(
                    "seed_royal_sherwani",
                    MediaType.PHOTO,
                    mapOf(
                        "titleEn" to "Royal Obsidian Sherwani Portrait",
                        "titleHi" to "रॉयल ब्लैक शेरवानी पोर्ट्रेट",
                        "promptText" to "Editorial high-fashion studio portrait of a regal Indian man in a matte black intricately embroidered modern sherwani jacket, intense fiery orange and warm golden amber rim light carving sharp silhouette against pure dark charcoal backdrop, shallow depth of field, medium format Hasselblad texture, hyper-realistic --ar 3:4",
                        "promptHi" to "मैट ब्लैक कढ़ाई वाली रॉयल शेरवानी में स्टूडियो पोर्ट्रेट, गहरे काले बैकग्राउंड पर तेज़ ऑरेंज रिम लाइटिंग के साथ।",
                        "category" to "Portraits",
                        "aiModel" to "Flux Pro Ultra",
                        "aspectRatio" to 0.75,
                        "mediaSource" to "res:img_gallery_royal_portrait_1798214639991",
                        "thumbnailSource" to "",
                        "featured" to true,
                        "allowDownload" to true
                    )
                ),
                Triple(
                    "seed_molten_lotus_video",
                    MediaType.VIDEO,
                    mapOf(
                        "titleEn" to "Molten Obsidian Lotus — Motion Loop",
                        "titleHi" to "मोल्‍टन ऑब्सिडियन कमल — वीडियो लूप",
                        "promptText" to "Smooth slow-motion camera push-in onto a translucent obsidian black crystal lotus flower blooming in zero gravity, glowing molten fiery orange-gold veins pulsing softly inside petals, floating ember sparks, pure dark studio void, ray-traced glass caustics, seamless 5-second cinematic loop, 4k 24fps",
                        "promptHi" to "गहरे काले बैकग्राउंड में धीमी गति से खिलता क्रिस्टल ब्लैक कमल और भीतर चमकती नारंगी-सुनहरी ऊर्जा किरणें।",
                        "category" to "Abstract",
                        "aiModel" to "Veo 2 • 4K Loop",
                        "aspectRatio" to 1.0,
                        "mediaSource" to "raw:video_cosmic_lotus",
                        "thumbnailSource" to "res:img_gallery_cosmic_lotus_1798214640473",
                        "featured" to true,
                        "allowDownload" to true
                    )
                ),
                Triple(
                    "seed_neon_superbike_video",
                    MediaType.VIDEO,
                    mapOf(
                        "titleEn" to "Neon Rain Superbike — Cine Reel",
                        "titleHi" to "नियॉन रेन सुपरबाइक — सिनेमैटिक रील",
                        "promptText" to "Low-angle tracking dolly shot of a matte black futuristic superbike resting on rain-slicked neon metropolis avenue at night, long-exposure fiery orange and amber light trails streaking past and reflecting across glossy wet asphalt, moody mist, 24fps cinematic motion",
                        "promptHi" to "बारिश से भीगी रात की सड़क पर मैट ब्लैक सुपरबाइक और तेज़ी से गुज़रती नारंगी लाइट ट्रेल्स का सिनेमैटिक वीडियो।",
                        "category" to "Automotive",
                        "aiModel" to "Runway Gen-3",
                        "aspectRatio" to 1.33,
                        "mediaSource" to "raw:video_neon_rider",
                        "thumbnailSource" to "res:img_gallery_neon_rider_1798214639768",
                        "featured" to false,
                        "allowDownload" to true
                    )
                ),
                Triple(
                    "seed_crystal_lotus_still",
                    MediaType.PHOTO,
                    mapOf(
                        "titleEn" to "Obsidian Crystal Lotus Still",
                        "titleHi" to "ऑब्सिडियन क्रिस्टल कमल कला",
                        "promptText" to "Macro 3D luxury sculpture of an obsidian glass lotus flower radiating molten amber and fiery orange bioluminescent cracks, delicate floating embers, minimalist matte black studio background, octane render, extreme glass refraction --ar 1:1",
                        "promptHi" to "काले काँच से बने कमल के भीतर पिघले नारंगी सोने की चमक — प्रीमियम 3D वॉलपेपर।",
                        "category" to "Abstract",
                        "aiModel" to "Midjourney v6.1",
                        "aspectRatio" to 1.0,
                        "mediaSource" to "res:img_gallery_cosmic_lotus_1798214640473",
                        "thumbnailSource" to "",
                        "featured" to false,
                        "allowDownload" to true
                    )
                ),
                Triple(
                    "seed_apex_hyperbike_still",
                    MediaType.PHOTO,
                    mapOf(
                        "titleEn" to "Midnight Apex Hyperbike Still",
                        "titleHi" to "मिडनाइट एपेक्स सुपरबाइक",
                        "promptText" to "Photorealistic automotive commercial shot of a stealth matte black superbike on wet city asphalt, blazing orange neon tail-light trails rushing horizontally, deep indigo-black atmosphere, crisp puddle reflections, shot on Sony A1 50mm f/1.4 --ar 4:3",
                        "promptHi" to "गीली सड़क पर खड़ी ब्लैक सुपरबाइक और नारंगी लाइट ट्रेल्स की अल्ट्रा-डिटेल फोटोग्राफी।",
                        "category" to "Automotive",
                        "aiModel" to "Flux Pro Ultra",
                        "aspectRatio" to 1.33,
                        "mediaSource" to "res:img_gallery_neon_rider_1798214639768",
                        "thumbnailSource" to "",
                        "featured" to false,
                        "allowDownload" to false
                    )
                )
            )

            seeds.forEach { (docId, type, data) ->
                createItem(
                    titleEn = data["titleEn"] as String,
                    titleHi = data["titleHi"] as String,
                    promptText = data["promptText"] as String,
                    promptHi = data["promptHi"] as String,
                    mediaType = type,
                    category = data["category"] as String,
                    aiModel = data["aiModel"] as String,
                    aspectRatio = data["aspectRatio"] as Double,
                    mediaSource = data["mediaSource"] as String,
                    thumbnailSource = data["thumbnailSource"] as String,
                    published = true,
                    allowDownload = data["allowDownload"] as Boolean,
                    featured = data["featured"] as Boolean,
                    customDocId = docId
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, COLLECTION_GALLERY)
            Result.failure(e)
        }
    }
}
