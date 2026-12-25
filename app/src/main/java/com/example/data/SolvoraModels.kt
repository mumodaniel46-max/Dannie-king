package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.util.Locale
import kotlin.math.roundToLong

const val ADMIN_BOOTSTRAP_EMAIL = "mumodaniel46@gmail.com"

val SOLVORA_CATEGORIES: List<String> = listOf(
    "Technology",
    "Business",
    "Agriculture",
    "Education",
    "Career",
    "Engineering",
    "Finance Info",
    "Design",
    "Home & DIY",
    "Health Info",
    "Legal Info",
    "Other"
)

val SUPPORTED_CURRENCIES: List<String> = listOf(
    "USD", "EUR", "GBP", "KES", "NGN", "SAR", "MXN", "AED", "ZAR", "TZS", "UGX", "XOF", "XAF"
)

@Keep
@IgnoreExtraProperties
data class UserAccount(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val photoUrl: String = "",
    val bio: String = "",
    val country: String = "",
    val languageCode: String = "en",
    val darkThemeEnabled: Boolean = true,
    val membershipTier: String = "FREE",
    val skills: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ExpertProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val headline: String = "",
    val bio: String = "",
    val specialties: String = "",
    val languages: String = "en",
    val timezone: String = "UTC",
    val hourlyRateCents: Long = 3500L,
    val currency: String = "USD",
    val verified: Boolean = false,
    val available: Boolean = true,
    val ratingSum: Long = 0L,
    val ratingCount: Long = 0L,
    val sessionCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val averageRating: Double
        get() = if (ratingCount > 0L) ratingSum.toDouble() / ratingCount.toDouble() else 0.0
}

@Keep
@IgnoreExtraProperties
data class Problem(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val title: String = "",
    val description: String = "",
    val category: String = "Technology",
    val language: String = "en",
    val urgency: String = "NORMAL",
    val bountyNote: String = "",
    val status: String = "OPEN",
    val visibility: String = "PUBLIC",
    val answersCount: Long = 0L,
    val upvotesCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Answer(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val body: String = "",
    val helpfulCount: Long = 0L,
    val accepted: Boolean = false,
    val visibility: String = "PUBLIC",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Guide(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val title: String = "",
    val summary: String = "",
    val previewContent: String = "",
    val freeBodyContent: String = "",
    val category: String = "Business",
    val language: String = "en",
    val readTimeMinutes: Long = 10L,
    val priceCents: Long = 0L,
    val currency: String = "USD",
    val status: String = "PUBLISHED",
    val visibility: String = "PUBLIC",
    val ratingSum: Long = 0L,
    val ratingCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val paid: Boolean get() = priceCents > 0L
    val averageRating: Double
        get() = if (ratingCount > 0L) ratingSum.toDouble() / ratingCount.toDouble() else 0.0
}

@Keep
@IgnoreExtraProperties
data class LockedGuideContent(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val bodyContent: String = "",
    val resourcesText: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Review(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val rating: Long = 5L,
    val comment: String = "",
    val visibility: String = "PUBLIC",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Entitlement(
    @DocumentId val id: String = "",
    val userId: String = "",
    val guideId: String = "",
    val status: String = "REVOKED",
    val paymentIntentId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Consultation(
    @DocumentId val id: String = "",
    val clientId: String = "",
    val clientName: String = "",
    val expertId: String = "",
    val expertName: String = "",
    val topic: String = "",
    val preferredDate: String = "",
    val preferredSlot: String = "",
    val durationMinutes: Long = 60L,
    val notes: String = "",
    val grossAmountCents: Long = 0L,
    val commissionRatePercent: Long = 20L,
    val commissionAmountCents: Long = 0L,
    val expertNetCents: Long = 0L,
    val currency: String = "USD",
    val status: String = "REQUESTED",
    val paymentStatus: String = "PENDING_PAYMENT",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PaymentIntentRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val itemType: String = "GUIDE",
    val itemId: String = "",
    val itemTitle: String = "",
    val grossAmountCents: Long = 0L,
    val commissionRatePercent: Long = 15L,
    val commissionAmountCents: Long = 0L,
    val creatorNetCents: Long = 0L,
    val creatorUid: String = "",
    val currency: String = "USD",
    val providerHint: String = "GOOGLE_PLAY_BILLING",
    val status: String = "PENDING_PAYMENT",
    val referenceCode: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SponsoredListing(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val businessName: String = "",
    val tagline: String = "",
    val category: String = "Business",
    val language: String = "en",
    val targetUrl: String = "",
    val budgetNote: String = "",
    val status: String = "PENDING_REVIEW",
    val visibility: String = "PRIVATE",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SolvoraNotification(
    @DocumentId val id: String = "",
    val recipientUid: String = "",
    val actorUid: String = "",
    val actorName: String = "",
    val title: String = "",
    val message: String = "",
    val type: String = "SYSTEM",
    val targetType: String = "",
    val targetId: String = "",
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PlatformConfig(
    @DocumentId val id: String = "global",
    val guideCommissionPercent: Long = 15L,
    val consultationCommissionPercent: Long = 20L,
    val proMonthlyPriceCents: Long = 1200L,
    val sponsoredListingPriceCents: Long = 4900L,
    val checkoutBaseUrl: String = "",
    val customLanguagesCsv: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class CommissionBreakdown(
    val grossCents: Long,
    val commissionPercent: Long,
    val commissionCents: Long,
    val netCents: Long
)

object MoneyUtils {
    fun calculateCommission(grossCents: Long, commissionPercent: Long): CommissionBreakdown {
        val safeGross = grossCents.coerceAtLeast(0L)
        val safePct = commissionPercent.coerceIn(0L, 100L)
        val fee = ((safeGross * safePct) / 100.0).roundToLong().coerceIn(0L, safeGross)
        val net = (safeGross - fee).coerceAtLeast(0L)
        return CommissionBreakdown(
            grossCents = safeGross,
            commissionPercent = safePct,
            commissionCents = fee,
            netCents = net
        )
    }

    fun format(cents: Long, currency: String = "USD"): String {
        val amount = cents / 100.0
        val symbol = when (currency.uppercase(Locale.US)) {
            "USD" -> "$"
            "EUR" -> "€"
            "GBP" -> "£"
            "KES" -> "KSh "
            "NGN" -> "₦"
            "SAR" -> "SAR "
            "AED" -> "AED "
            "ZAR" -> "R"
            "MXN" -> "MX$"
            else -> "$currency "
        }
        return "$symbol${String.format(Locale.US, "%.2f", amount)}"
    }

    fun initialsOf(name: String): String {
        val parts = name.trim().split("\\s+".toRegex()).filter { it.isNotEmpty() }
        return when {
            parts.isEmpty() -> "S"
            parts.size == 1 -> parts.first().take(2).uppercase(Locale.US)
            else -> "${parts.first().first()}${parts.last().first()}".uppercase(Locale.US)
        }
    }
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
