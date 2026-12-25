package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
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
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class SolvoraRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val estimate = DocumentSnapshot.ServerTimestampBehavior.ESTIMATE

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun requireUserName(): String =
        auth.currentUser?.displayName?.takeIf { it.isNotBlank() }
            ?: auth.currentUser?.email?.substringBefore("@")?.takeIf { it.isNotBlank() }
            ?: "SOLVORA Member"

    fun isCurrentUserAdminEmail(): Boolean {
        val user = auth.currentUser ?: return false
        return user.email.equals(ADMIN_BOOTSTRAP_EMAIL, ignoreCase = true) && user.isEmailVerified
    }

    private fun <T> Flow<T>.logFirestoreErrors(uid: String, op: OperationType, path: String): Flow<T> =
        this.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val ex = firestoreError ?: (error as? Exception)
            if (ex != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(ex, op, path)
            }
            throw error
        }

    // --- USER ACCOUNT ---

    suspend fun ensureUserAccount(preferredLanguage: String, darkTheme: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val path = "users/$uid"
        return try {
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to requireUserName().take(80),
                    "email" to auth.currentUser?.email?.take(160),
                    "photoUrl" to auth.currentUser?.photoUrl?.toString()?.take(500),
                    "bio" to "",
                    "country" to "",
                    "languageCode" to preferredLanguage.ifBlank { "en" }.take(12),
                    "darkThemeEnabled" to darkTheme,
                    "membershipTier" to "FREE",
                    "skills" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeMyAccount(): Flow<UserAccount?> = flow {
        val uid = requireUserId()
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { it.toObject(UserAccount::class.java, estimate) }
                .logFirestoreErrors(uid, OperationType.GET, path)
        )
    }

    suspend fun updateMyProfile(
        displayName: String,
        bio: String,
        country: String,
        skills: String,
        languageCode: String,
        darkThemeEnabled: Boolean
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val path = "users/$uid"
        return try {
            require(displayName.trim().length in 1..80) { "Display name must be 1–80 characters." }
            db.collection("users").document(uid).update(
                mapOf(
                    "displayName" to displayName.trim().take(80),
                    "bio" to bio.trim().take(500),
                    "country" to country.trim().take(80),
                    "skills" to skills.trim().take(300),
                    "languageCode" to languageCode.trim().ifBlank { "en" }.take(12),
                    "darkThemeEnabled" to darkThemeEnabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateLanguagePref(code: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        return try {
            db.collection("users").document(uid).update(
                mapOf("languageCode" to code.take(12), "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun updateThemePref(darkEnabled: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        return try {
            db.collection("users").document(uid).update(
                mapOf("darkThemeEnabled" to darkEnabled, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }

    // --- PLATFORM CONFIG ---

    fun observePlatformConfig(): Flow<PlatformConfig> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("platform_config").document("global")
                .snapshots()
                .map { snap -> snap.toObject(PlatformConfig::class.java, estimate) ?: PlatformConfig() }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    emit(PlatformConfig())
                }
        )
    }

    suspend fun checkIsAdmin(): Boolean {
        if (isCurrentUserAdminEmail()) return true
        val uid = auth.currentUser?.uid ?: return false
        return try {
            db.collection("admins").document(uid).get().await().exists()
        } catch (_: Exception) {
            false
        }
    }

    // --- PROBLEMS & ANSWERS ---

    fun observePublicProblems(): Flow<List<Problem>> = flow {
        val uid = requireUserId()
        val path = "problems"
        emitAll(
            db.collection("problems")
                .whereEqualTo("visibility", "PUBLIC")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Problem::class.java, estimate)
                        .filter { it.status != "REMOVED" }
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun postProblem(
        title: String,
        description: String,
        category: String,
        language: String,
        urgency: String,
        bountyNote: String
    ): Result<String> {
        val path = "problems"
        return try {
            val uid = requireUserId()
            require(title.trim().length in 5..160) { "Title must be 5–160 characters." }
            require(description.trim().length in 10..4000) { "Description must be at least 10 characters." }
            val docRef = db.collection("problems").document()
            val payload = mapOf(
                "authorId" to uid,
                "authorName" to requireUserName().take(80),
                "title" to title.trim().take(160),
                "description" to description.trim().take(4000),
                "category" to category.ifBlank { "Other" }.take(60),
                "language" to language.ifBlank { "en" }.take(12),
                "urgency" to urgency.takeIf { it in listOf("LOW", "NORMAL", "URGENT") }.orEmpty().ifBlank { "NORMAL" },
                "bountyNote" to bountyNote.trim().take(120).ifBlank { null },
                "status" to "OPEN",
                "visibility" to "PUBLIC",
                "answersCount" to 0L,
                "upvotesCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun upvoteProblem(problemId: String): Result<Unit> {
        val path = "problems/$problemId"
        return try {
            requireUserId()
            db.collection("problems").document(problemId).update(
                mapOf(
                    "upvotesCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun markProblemSolved(problemId: String): Result<Unit> {
        val path = "problems/$problemId"
        return try {
            requireUserId()
            db.collection("problems").document(problemId).update(
                mapOf(
                    "status" to "SOLVED",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeAnswers(problemId: String): Flow<List<Answer>> = flow {
        val uid = requireUserId()
        val path = "problems/$problemId/answers"
        emitAll(
            db.collection("problems").document(problemId).collection("answers")
                .whereEqualTo("visibility", "PUBLIC")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Answer::class.java, estimate)
                        .sortedWith(
                            compareByDescending<Answer> { it.accepted }
                                .thenByDescending { it.helpfulCount }
                                .thenByDescending { it.createdAt ?: Timestamp(0, 0) }
                        )
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun postAnswer(problem: Problem, body: String): Result<Unit> {
        val path = "problems/${problem.id}/answers"
        return try {
            val uid = requireUserId()
            require(body.trim().length in 5..4000) { "Solution must be at least 5 characters." }
            val answerRef = db.collection("problems").document(problem.id).collection("answers").document()
            val payload = mapOf(
                "authorId" to uid,
                "authorName" to requireUserName().take(80),
                "body" to body.trim().take(4000),
                "helpfulCount" to 0L,
                "accepted" to false,
                "visibility" to "PUBLIC",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            answerRef.set(payload).await()
            db.collection("problems").document(problem.id).update(
                mapOf(
                    "answersCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            if (problem.authorId != uid) {
                createNotification(
                    recipientUid = problem.authorId,
                    title = "New solution posted",
                    message = "${requireUserName()} answered \"${problem.title.take(60)}\".",
                    type = "ANSWER",
                    targetType = "PROBLEM",
                    targetId = problem.id
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun markAnswerHelpful(problemId: String, answerId: String): Result<Unit> {
        val path = "problems/$problemId/answers/$answerId"
        return try {
            requireUserId()
            db.collection("problems").document(problemId)
                .collection("answers").document(answerId)
                .update(
                    mapOf(
                        "helpfulCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun acceptAnswer(problemId: String, answerId: String): Result<Unit> {
        val path = "problems/$problemId/answers/$answerId"
        return try {
            requireUserId()
            db.collection("problems").document(problemId)
                .collection("answers").document(answerId)
                .update(mapOf("accepted" to true, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            db.collection("problems").document(problemId)
                .update(mapOf("status" to "SOLVED", "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- GUIDES, LOCKED CONTENT & REVIEWS ---

    fun observePublicGuides(): Flow<List<Guide>> = flow {
        val uid = requireUserId()
        val path = "guides"
        emitAll(
            db.collection("guides")
                .whereEqualTo("visibility", "PUBLIC")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Guide::class.java, estimate)
                        .filter { it.status != "REMOVED" }
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun publishGuide(
        title: String,
        summary: String,
        previewContent: String,
        fullBodyContent: String,
        category: String,
        language: String,
        readTimeMinutes: Long,
        priceCents: Long,
        currency: String
    ): Result<String> {
        val path = "guides"
        return try {
            val uid = requireUserId()
            require(title.trim().length in 5..160) { "Title must be 5–160 characters." }
            require(summary.trim().length in 10..500) { "Summary must be 10–500 characters." }
            require(previewContent.trim().length >= 10) { "Preview must be at least 10 characters." }
            require(fullBodyContent.trim().length >= 10) { "Full content must be at least 10 characters." }
            val safePrice = priceCents.coerceIn(0L, 200000L)
            val safeCurrency = if (currency in SUPPORTED_CURRENCIES) currency else "USD"
            val docRef = db.collection("guides").document()
            val payload = mapOf(
                "authorId" to uid,
                "authorName" to requireUserName().take(80),
                "title" to title.trim().take(160),
                "summary" to summary.trim().take(500),
                "previewContent" to previewContent.trim().take(2000),
                "freeBodyContent" to if (safePrice == 0L) fullBodyContent.trim().take(12000) else null,
                "category" to category.ifBlank { "Business" }.take(60),
                "language" to language.ifBlank { "en" }.take(12),
                "readTimeMinutes" to readTimeMinutes.coerceIn(1L, 240L),
                "priceCents" to safePrice,
                "currency" to safeCurrency,
                "status" to "PUBLISHED",
                "visibility" to "PUBLIC",
                "ratingSum" to 0L,
                "ratingCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(payload).await()
            if (safePrice > 0L) {
                docRef.collection("locked").document("content").set(
                    mapOf(
                        "authorId" to uid,
                        "bodyContent" to fullBodyContent.trim().take(20000),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun fetchLockedGuideContent(guideId: String): LockedGuideContent? {
        return try {
            requireUserId()
            val snap = db.collection("guides").document(guideId)
                .collection("locked").document("content")
                .get().await()
            snap.toObject(LockedGuideContent::class.java, estimate)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }

    fun observeMyEntitlements(): Flow<List<Entitlement>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("entitlements")
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { it.toObjects(Entitlement::class.java, estimate) }
                .logFirestoreErrors(uid, OperationType.LIST, "entitlements")
        )
    }

    fun observeReviews(guideId: String): Flow<List<Review>> = flow {
        val uid = requireUserId()
        val path = "guides/$guideId/reviews"
        emitAll(
            db.collection("guides").document(guideId).collection("reviews")
                .whereEqualTo("visibility", "PUBLIC")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Review::class.java, estimate)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun postReview(guide: Guide, rating: Int, comment: String): Result<Unit> {
        val path = "guides/${guide.id}/reviews"
        return try {
            val uid = requireUserId()
            val safeRating = rating.coerceIn(1, 5).toLong()
            require(comment.trim().length in 3..1000) { "Review must be 3–1000 characters." }
            val reviewRef = db.collection("guides").document(guide.id).collection("reviews").document()
            reviewRef.set(
                mapOf(
                    "authorId" to uid,
                    "authorName" to requireUserName().take(80),
                    "rating" to safeRating,
                    "comment" to comment.trim().take(1000),
                    "visibility" to "PUBLIC",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            db.collection("guides").document(guide.id).update(
                mapOf(
                    "ratingSum" to FieldValue.increment(safeRating),
                    "ratingCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            if (guide.authorId != uid) {
                createNotification(
                    recipientUid = guide.authorId,
                    title = "New $safeRating-star guide review",
                    message = "${requireUserName()} reviewed \"${guide.title.take(60)}\".",
                    type = "REVIEW",
                    targetType = "GUIDE",
                    targetId = guide.id
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- EXPERTS & CONSULTATIONS ---

    fun observeExperts(): Flow<List<ExpertProfile>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("experts")
                .whereEqualTo("available", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ExpertProfile::class.java, estimate)
                        .sortedWith(compareByDescending<ExpertProfile> { it.verified }.thenByDescending { it.sessionCount })
                }
                .logFirestoreErrors(uid, OperationType.LIST, "experts")
        )
    }

    suspend fun saveMyExpertProfile(
        headline: String,
        bio: String,
        specialties: String,
        languages: String,
        timezone: String,
        hourlyRateCents: Long,
        currency: String,
        available: Boolean
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val path = "experts/$uid"
        return try {
            require(headline.trim().length in 3..120) { "Headline must be 3–120 characters." }
            require(specialties.trim().length >= 2) { "Please enter your specialties." }
            val safeRate = hourlyRateCents.coerceIn(500L, 500000L)
            val safeCurrency = if (currency in SUPPORTED_CURRENCIES) currency else "USD"
            val docRef = db.collection("experts").document(uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to requireUserName().take(80),
                        "headline" to headline.trim().take(120),
                        "bio" to bio.trim().take(800),
                        "specialties" to specialties.trim().take(200),
                        "languages" to languages.trim().ifBlank { "en" }.take(120),
                        "timezone" to timezone.trim().ifBlank { "UTC" }.take(60),
                        "hourlyRateCents" to safeRate,
                        "currency" to safeCurrency,
                        "verified" to false,
                        "available" to available,
                        "ratingSum" to 0L,
                        "ratingCount" to 0L,
                        "sessionCount" to 0L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "displayName" to requireUserName().take(80),
                        "headline" to headline.trim().take(120),
                        "bio" to bio.trim().take(800),
                        "specialties" to specialties.trim().take(200),
                        "languages" to languages.trim().ifBlank { "en" }.take(120),
                        "timezone" to timezone.trim().ifBlank { "UTC" }.take(60),
                        "hourlyRateCents" to safeRate,
                        "currency" to safeCurrency,
                        "available" to available,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeMyClientConsultations(): Flow<List<Consultation>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("consultations")
                .whereEqualTo("clientId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Consultation::class.java, estimate)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(uid, OperationType.LIST, "consultations")
        )
    }

    fun observeMyExpertConsultations(): Flow<List<Consultation>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("consultations")
                .whereEqualTo("expertId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Consultation::class.java, estimate)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(uid, OperationType.LIST, "consultations")
        )
    }

    suspend fun requestConsultation(
        expert: ExpertProfile,
        topic: String,
        preferredDate: String,
        preferredSlot: String,
        durationMinutes: Long,
        notes: String,
        commissionPercent: Long
    ): Result<String> {
        val path = "consultations"
        return try {
            val uid = requireUserId()
            require(topic.trim().length in 4..160) { "Topic must be 4–160 characters." }
            val safeDuration = durationMinutes.takeIf { it in listOf(30L, 60L, 90L, 120L) } ?: 60L
            val gross = ((expert.hourlyRateCents * safeDuration) / 60L).coerceAtLeast(100L)
            val split = MoneyUtils.calculateCommission(gross, commissionPercent)
            val docRef = db.collection("consultations").document()
            docRef.set(
                mapOf(
                    "clientId" to uid,
                    "clientName" to requireUserName().take(80),
                    "expertId" to expert.userId,
                    "expertName" to expert.displayName.take(80),
                    "topic" to topic.trim().take(160),
                    "preferredDate" to preferredDate.trim().take(40),
                    "preferredSlot" to preferredSlot.trim().take(40),
                    "durationMinutes" to safeDuration,
                    "notes" to notes.trim().take(1000).ifBlank { null },
                    "grossAmountCents" to split.grossCents,
                    "commissionRatePercent" to split.commissionPercent,
                    "commissionAmountCents" to split.commissionCents,
                    "expertNetCents" to split.netCents,
                    "currency" to expert.currency,
                    "status" to "REQUESTED",
                    "paymentStatus" to "PENDING_PAYMENT",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
            ).await()

            // Also record honest PENDING_PAYMENT intent (never simulated as paid!)
            createPaymentIntent(
                itemType = "CONSULTATION",
                itemId = docRef.id,
                itemTitle = "Consultation: ${topic.trim().take(100)}",
                grossAmountCents = split.grossCents,
                commissionRatePercent = split.commissionPercent,
                creatorUid = expert.userId,
                currency = expert.currency,
                providerHint = "STRIPE_CONNECT"
            )

            if (expert.userId != uid) {
                createNotification(
                    recipientUid = expert.userId,
                    title = "New consultation request",
                    message = "${requireUserName()} requested $safeDuration min on \"${topic.trim().take(50)}\".",
                    type = "CONSULTATION",
                    targetType = "CONSULTATION",
                    targetId = docRef.id
                )
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateConsultationStatus(consultationId: String, newStatus: String): Result<Unit> {
        val path = "consultations/$consultationId"
        return try {
            requireUserId()
            require(newStatus in listOf("ACCEPTED", "COMPLETED", "CANCELLED"))
            db.collection("consultations").document(consultationId).update(
                mapOf("status" to newStatus, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- PAYMENT INTENTS (HONEST, NON-SIMULATED) ---

    suspend fun createPaymentIntent(
        itemType: String,
        itemId: String,
        itemTitle: String,
        grossAmountCents: Long,
        commissionRatePercent: Long,
        creatorUid: String,
        currency: String,
        providerHint: String
    ): Result<String> {
        val path = "payment_intents"
        return try {
            val uid = requireUserId()
            val safeGross = grossAmountCents.coerceIn(100L, 5000000L)
            val split = MoneyUtils.calculateCommission(safeGross, commissionRatePercent)
            val safeCurrency = if (currency in SUPPORTED_CURRENCIES) currency else "USD"
            val refCode = "SLV-${UUID.randomUUID().toString().take(8).uppercase()}"
            val docRef = db.collection("payment_intents").document()
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "userName" to requireUserName().take(80),
                    "itemType" to itemType,
                    "itemId" to itemId.take(128),
                    "itemTitle" to itemTitle.trim().take(160),
                    "grossAmountCents" to split.grossCents,
                    "commissionRatePercent" to split.commissionPercent,
                    "commissionAmountCents" to split.commissionCents,
                    "creatorNetCents" to split.netCents,
                    "creatorUid" to creatorUid.ifBlank { "platform" }.take(128),
                    "currency" to safeCurrency,
                    "providerHint" to providerHint,
                    "status" to "PENDING_PAYMENT",
                    "referenceCode" to refCode,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(refCode)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observeMyPaymentIntents(): Flow<List<PaymentIntentRecord>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("payment_intents")
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(PaymentIntentRecord::class.java, estimate)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(uid, OperationType.LIST, "payment_intents")
        )
    }

    // --- SPONSORED BUSINESS LISTINGS ---

    fun observePublicSponsoredListings(): Flow<List<SponsoredListing>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("sponsored_listings")
                .whereEqualTo("visibility", "PUBLIC")
                .snapshots()
                .map { snap ->
                    snap.toObjects(SponsoredListing::class.java, estimate)
                        .filter { it.status == "ACTIVE" }
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(uid, OperationType.LIST, "sponsored_listings")
        )
    }

    suspend fun submitSponsoredListing(
        businessName: String,
        tagline: String,
        category: String,
        language: String,
        targetUrl: String,
        budgetNote: String
    ): Result<Unit> {
        val path = "sponsored_listings"
        return try {
            val uid = requireUserId()
            require(businessName.trim().length in 2..80) { "Business name must be 2–80 characters." }
            require(tagline.trim().length in 5..160) { "Tagline must be 5–160 characters." }
            val normalizedUrl = targetUrl.trim().let {
                if (it.startsWith("http://") || it.startsWith("https://")) it else "https://$it"
            }
            require(normalizedUrl.length in 8..300) { "Please provide a valid website URL." }
            val docRef = db.collection("sponsored_listings").document()
            docRef.set(
                mapOf(
                    "ownerId" to uid,
                    "businessName" to businessName.trim().take(80),
                    "tagline" to tagline.trim().take(160),
                    "category" to category.ifBlank { "Business" }.take(60),
                    "language" to language.ifBlank { "en" }.take(12),
                    "targetUrl" to normalizedUrl.take(300),
                    "budgetNote" to budgetNote.trim().take(120).ifBlank { null },
                    "status" to "PENDING_REVIEW",
                    "visibility" to "PRIVATE",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- NOTIFICATIONS ---

    fun observeMyNotifications(): Flow<List<SolvoraNotification>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("notifications")
                .whereEqualTo("recipientUid", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(SolvoraNotification::class.java, estimate)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(uid, OperationType.LIST, "notifications")
        )
    }

    private suspend fun createNotification(
        recipientUid: String,
        title: String,
        message: String,
        type: String,
        targetType: String,
        targetId: String
    ) {
        try {
            val uid = auth.currentUser?.uid ?: return
            db.collection("notifications").document().set(
                mapOf(
                    "recipientUid" to recipientUid.take(128),
                    "actorUid" to uid,
                    "actorName" to requireUserName().take(80),
                    "title" to title.take(120),
                    "message" to message.take(400),
                    "type" to type,
                    "targetType" to targetType.take(40),
                    "targetId" to targetId.take(128),
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "notifications")
        }
    }

    suspend fun markNotificationRead(notificationId: String): Result<Unit> {
        return try {
            requireUserId()
            db.collection("notifications").document(notificationId).update(
                mapOf("read" to true, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "notifications/$notificationId")
            Result.failure(e)
        }
    }

    suspend fun markAllNotificationsRead(ids: List<String>): Result<Unit> {
        return try {
            requireUserId()
            val batch = db.batch()
            ids.take(400).forEach { id ->
                batch.update(
                    db.collection("notifications").document(id),
                    mapOf("read" to true, "updatedAt" to FieldValue.serverTimestamp())
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "notifications")
            Result.failure(e)
        }
    }

    // --- ADMIN OPERATIONS (Strictly guarded by Firestore isAdmin() rules) ---

    fun observeAdminUsers(): Flow<List<UserAccount>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("users").snapshots()
                .map { it.toObjects(UserAccount::class.java, estimate) }
                .logFirestoreErrors(uid, OperationType.LIST, "users")
        )
    }

    fun observeAdminExperts(): Flow<List<ExpertProfile>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("experts").snapshots()
                .map { it.toObjects(ExpertProfile::class.java, estimate) }
                .logFirestoreErrors(uid, OperationType.LIST, "experts")
        )
    }

    fun observeAdminPayments(): Flow<List<PaymentIntentRecord>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("payment_intents").snapshots()
                .map { snap ->
                    snap.toObjects(PaymentIntentRecord::class.java, estimate)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(uid, OperationType.LIST, "payment_intents")
        )
    }

    fun observeAdminSponsoredListings(): Flow<List<SponsoredListing>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("sponsored_listings").snapshots()
                .map { snap ->
                    snap.toObjects(SponsoredListing::class.java, estimate)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(uid, OperationType.LIST, "sponsored_listings")
        )
    }

    suspend fun adminSetExpertVerified(expertUid: String, verified: Boolean): Result<Unit> {
        return try {
            requireUserId()
            db.collection("experts").document(expertUid).update(
                mapOf("verified" to verified, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "experts/$expertUid")
            Result.failure(e)
        }
    }

    suspend fun adminSetProblemStatus(problemId: String, status: String, visibility: String): Result<Unit> {
        return try {
            requireUserId()
            db.collection("problems").document(problemId).update(
                mapOf("status" to status, "visibility" to visibility, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "problems/$problemId")
            Result.failure(e)
        }
    }

    suspend fun adminSetGuideStatus(guideId: String, status: String, visibility: String): Result<Unit> {
        return try {
            requireUserId()
            db.collection("guides").document(guideId).update(
                mapOf("status" to status, "visibility" to visibility, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "guides/$guideId")
            Result.failure(e)
        }
    }

    suspend fun adminSetSponsoredStatus(listingId: String, status: String, visibility: String): Result<Unit> {
        return try {
            requireUserId()
            db.collection("sponsored_listings").document(listingId).update(
                mapOf("status" to status, "visibility" to visibility, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "sponsored_listings/$listingId")
            Result.failure(e)
        }
    }

    suspend fun adminUpdatePaymentStatus(intent: PaymentIntentRecord, newStatus: String): Result<Unit> {
        return try {
            requireUserId()
            db.collection("payment_intents").document(intent.id).update(
                mapOf("status" to newStatus, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            // Grant verified entitlement ONLY when admin verifies real external payment settlement
            if (newStatus == "VERIFIED_PAID" && intent.itemType == "GUIDE") {
                val entId = "${intent.userId}_${intent.itemId}"
                db.collection("entitlements").document(entId).set(
                    mapOf(
                        "userId" to intent.userId,
                        "guideId" to intent.itemId,
                        "status" to "VERIFIED_PAID",
                        "paymentIntentId" to intent.id,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else if (newStatus == "VERIFIED_PAID" && intent.itemType == "MEMBERSHIP") {
                db.collection("users").document(intent.userId).update(
                    mapOf("membershipTier" to "PRO", "updatedAt" to FieldValue.serverTimestamp())
                ).await()
            } else if (newStatus == "VERIFIED_PAID" && intent.itemType == "CONSULTATION") {
                db.collection("consultations").document(intent.itemId).update(
                    mapOf("paymentStatus" to "VERIFIED_PAID", "updatedAt" to FieldValue.serverTimestamp())
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "payment_intents/${intent.id}")
            Result.failure(e)
        }
    }

    suspend fun adminSavePlatformConfig(
        guideCommissionPercent: Long,
        consultationCommissionPercent: Long,
        proMonthlyPriceCents: Long,
        sponsoredListingPriceCents: Long,
        checkoutBaseUrl: String,
        customLanguagesCsv: String
    ): Result<Unit> {
        return try {
            requireUserId()
            db.collection("platform_config").document("global").set(
                mapOf(
                    "guideCommissionPercent" to guideCommissionPercent.coerceIn(0L, 50L),
                    "consultationCommissionPercent" to consultationCommissionPercent.coerceIn(0L, 50L),
                    "proMonthlyPriceCents" to proMonthlyPriceCents.coerceIn(100L, 50000L),
                    "sponsoredListingPriceCents" to sponsoredListingPriceCents.coerceIn(100L, 500000L),
                    "checkoutBaseUrl" to checkoutBaseUrl.trim().take(300),
                    "customLanguagesCsv" to customLanguagesCsv.trim().take(500),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "platform_config/global")
            Result.failure(e)
        }
    }
}
