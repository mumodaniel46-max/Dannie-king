package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.Answer
import com.example.data.Consultation
import com.example.data.Entitlement
import com.example.data.ExpertProfile
import com.example.data.Guide
import com.example.data.LockedGuideContent
import com.example.data.PaymentIntentRecord
import com.example.data.PlatformConfig
import com.example.data.PreferencesStore
import com.example.data.Problem
import com.example.data.Review
import com.example.data.SolvoraNotification
import com.example.data.SolvoraRepository
import com.example.data.SponsoredListing
import com.example.data.UiState
import com.example.data.UserAccount
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class SolvoraViewModel(
    private val repository: SolvoraRepository,
    private val prefsStore: PreferencesStore,
    val currentUserId: String
) : ViewModel() {

    private companion object {
        const val STOP_TIMEOUT_MS = 5000L
    }

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events: SharedFlow<String> = _events.asSharedFlow()

    private val _isAdmin = MutableStateFlow(repository.isCurrentUserAdminEmail())
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow("All")
    val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

    private val _filterMyLanguageOnly = MutableStateFlow(false)
    val filterMyLanguageOnly: StateFlow<Boolean> = _filterMyLanguageOnly.asStateFlow()

    private val _selectedProblemId = MutableStateFlow<String?>(null)
    val selectedProblemId: StateFlow<String?> = _selectedProblemId.asStateFlow()

    private val _selectedGuideId = MutableStateFlow<String?>(null)
    val selectedGuideId: StateFlow<String?> = _selectedGuideId.asStateFlow()

    private val _lockedGuideContent = MutableStateFlow<LockedGuideContent?>(null)
    val lockedGuideContent: StateFlow<LockedGuideContent?> = _lockedGuideContent.asStateFlow()

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private fun <T> Flow<T>.toUiStateFlow(fallbackMessage: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val fe = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fe == null && error is CancellationException) throw error
                emit(UiState.Error((fe ?: error).message ?: fallbackMessage))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading
            )

    val account: StateFlow<UiState<UserAccount?>> =
        repository.observeMyAccount().toUiStateFlow("Unable to load profile.")

    val platformConfig: StateFlow<PlatformConfig> =
        repository.observePlatformConfig()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), PlatformConfig())

    val problems: StateFlow<UiState<List<Problem>>> =
        repository.observePublicProblems().toUiStateFlow("Unable to load problems.")

    val guides: StateFlow<UiState<List<Guide>>> =
        repository.observePublicGuides().toUiStateFlow("Unable to load guides.")

    val experts: StateFlow<UiState<List<ExpertProfile>>> =
        repository.observeExperts().toUiStateFlow("Unable to load experts.")

    val sponsoredListings: StateFlow<UiState<List<SponsoredListing>>> =
        repository.observePublicSponsoredListings().toUiStateFlow("Unable to load listings.")

    val entitlements: StateFlow<List<Entitlement>> =
        repository.observeMyEntitlements()
            .catch { error ->
                val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fe == null && error is CancellationException) throw error
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val myClientConsultations: StateFlow<UiState<List<Consultation>>> =
        repository.observeMyClientConsultations().toUiStateFlow("Unable to load bookings.")

    val myExpertConsultations: StateFlow<UiState<List<Consultation>>> =
        repository.observeMyExpertConsultations().toUiStateFlow("Unable to load client requests.")

    val myPaymentIntents: StateFlow<List<PaymentIntentRecord>> =
        repository.observeMyPaymentIntents()
            .catch { error ->
                val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fe == null && error is CancellationException) throw error
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val notifications: StateFlow<UiState<List<SolvoraNotification>>> =
        repository.observeMyNotifications().toUiStateFlow("Unable to load notifications.")

    val selectedAnswers: StateFlow<UiState<List<Answer>>> =
        _selectedProblemId.flatMapLatest { problemId ->
            if (problemId.isNullOrBlank()) flowOf(UiState.Success(emptyList()))
            else repository.observeAnswers(problemId)
                .map<List<Answer>, UiState<List<Answer>>> { UiState.Success(it) }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    emit(UiState.Error((fe ?: error).message ?: "Unable to load answers."))
                }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val selectedReviews: StateFlow<UiState<List<Review>>> =
        _selectedGuideId.flatMapLatest { guideId ->
            if (guideId.isNullOrBlank()) flowOf(UiState.Success(emptyList()))
            else repository.observeReviews(guideId)
                .map<List<Review>, UiState<List<Review>>> { UiState.Success(it) }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    emit(UiState.Error((fe ?: error).message ?: "Unable to load reviews."))
                }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    // Admin streams (active only when isAdmin == true)
    val adminUsers: StateFlow<List<UserAccount>> =
        _isAdmin.flatMapLatest { admin ->
            if (!admin) flowOf(emptyList())
            else repository.observeAdminUsers().catch { emit(emptyList()) }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val adminExperts: StateFlow<List<ExpertProfile>> =
        _isAdmin.flatMapLatest { admin ->
            if (!admin) flowOf(emptyList())
            else repository.observeAdminExperts().catch { emit(emptyList()) }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val adminPayments: StateFlow<List<PaymentIntentRecord>> =
        _isAdmin.flatMapLatest { admin ->
            if (!admin) flowOf(emptyList())
            else repository.observeAdminPayments().catch { emit(emptyList()) }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val adminSponsoredListings: StateFlow<List<SponsoredListing>> =
        _isAdmin.flatMapLatest { admin ->
            if (!admin) flowOf(emptyList())
            else repository.observeAdminSponsoredListings().catch { emit(emptyList()) }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    init {
        viewModelScope.launch {
            _isAdmin.value = repository.checkIsAdmin()
        }
    }

    fun initializeAccount(langCode: String, darkTheme: Boolean) {
        viewModelScope.launch {
            repository.ensureUserAccount(langCode, darkTheme)
        }
    }

    fun setSearchQuery(q: String) { _searchQuery.value = q }
    fun setSelectedCategory(c: String) { _selectedCategory.value = c }
    fun setFilterMyLanguageOnly(only: Boolean) { _filterMyLanguageOnly.value = only }

    fun selectProblem(problemId: String?) { _selectedProblemId.value = problemId }

    fun selectGuide(guide: Guide?) {
        _selectedGuideId.value = guide?.id
        _lockedGuideContent.value = null
        if (guide != null && guide.paid) {
            viewModelScope.launch {
                _lockedGuideContent.value = repository.fetchLockedGuideContent(guide.id)
            }
        }
    }

    fun setLanguage(code: String) {
        viewModelScope.launch {
            prefsStore.setLanguageCode(code)
            repository.updateLanguagePref(code)
        }
    }

    fun setDarkTheme(enabled: Boolean) {
        viewModelScope.launch {
            prefsStore.setDarkTheme(enabled)
            repository.updateThemePref(enabled)
        }
    }

    private fun emitResult(result: Result<*>, successMsg: String, onSuccess: () -> Unit = {}) {
        result.onSuccess {
            _events.tryEmit(successMsg)
            onSuccess()
        }.onFailure { e ->
            _events.tryEmit(e.message ?: "Action failed. Please try again.")
        }
    }

    fun updateProfile(
        displayName: String,
        bio: String,
        country: String,
        skills: String,
        languageCode: String,
        darkTheme: Boolean,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _busy.value = true
            val res = repository.updateMyProfile(displayName, bio, country, skills, languageCode, darkTheme)
            _busy.value = false
            emitResult(res, "Profile updated.", onDone)
        }
    }

    fun postProblem(
        title: String,
        description: String,
        category: String,
        language: String,
        urgency: String,
        bountyNote: String,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            _busy.value = true
            val res = repository.postProblem(title, description, category, language, urgency, bountyNote)
            _busy.value = false
            emitResult(res, "Problem published to SOLVORA.", onDone)
        }
    }

    fun upvoteProblem(problemId: String) {
        viewModelScope.launch {
            emitResult(repository.upvoteProblem(problemId), "Marked helpful.")
        }
    }

    fun markProblemSolved(problemId: String) {
        viewModelScope.launch {
            emitResult(repository.markProblemSolved(problemId), "Problem marked solved.")
        }
    }

    fun postAnswer(problem: Problem, body: String, onDone: () -> Unit) {
        viewModelScope.launch {
            _busy.value = true
            val res = repository.postAnswer(problem, body)
            _busy.value = false
            emitResult(res, "Solution submitted.", onDone)
        }
    }

    fun markAnswerHelpful(problemId: String, answerId: String) {
        viewModelScope.launch {
            emitResult(repository.markAnswerHelpful(problemId, answerId), "Marked helpful.")
        }
    }

    fun acceptAnswer(problemId: String, answerId: String) {
        viewModelScope.launch {
            emitResult(repository.acceptAnswer(problemId, answerId), "Solution accepted.")
        }
    }

    fun publishGuide(
        title: String,
        summary: String,
        previewContent: String,
        fullBodyContent: String,
        category: String,
        language: String,
        readTimeMinutes: Long,
        priceCents: Long,
        currency: String,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            _busy.value = true
            val res = repository.publishGuide(
                title, summary, previewContent, fullBodyContent,
                category, language, readTimeMinutes, priceCents, currency
            )
            _busy.value = false
            emitResult(res, "Guide published.", onDone)
        }
    }

    fun postReview(guide: Guide, rating: Int, comment: String, onDone: () -> Unit) {
        viewModelScope.launch {
            _busy.value = true
            val res = repository.postReview(guide, rating, comment)
            _busy.value = false
            emitResult(res, "Review published.", onDone)
        }
    }

    fun saveExpertProfile(
        headline: String,
        bio: String,
        specialties: String,
        languages: String,
        timezone: String,
        hourlyRateCents: Long,
        currency: String,
        available: Boolean,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            _busy.value = true
            val res = repository.saveMyExpertProfile(
                headline, bio, specialties, languages, timezone, hourlyRateCents, currency, available
            )
            _busy.value = false
            emitResult(res, "Expert profile saved. Pending admin verification.", onDone)
        }
    }

    fun requestConsultation(
        expert: ExpertProfile,
        topic: String,
        preferredDate: String,
        preferredSlot: String,
        durationMinutes: Long,
        notes: String,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            _busy.value = true
            val feePct = platformConfig.value.consultationCommissionPercent
            val res = repository.requestConsultation(
                expert, topic, preferredDate, preferredSlot, durationMinutes, notes, feePct
            )
            _busy.value = false
            emitResult(res, "Booking request saved (awaiting payment verification).", onDone)
        }
    }

    fun updateConsultationStatus(consultationId: String, status: String) {
        viewModelScope.launch {
            emitResult(repository.updateConsultationStatus(consultationId, status), "Booking updated to $status.")
        }
    }

    fun createPendingPaymentIntent(
        itemType: String,
        itemId: String,
        itemTitle: String,
        grossAmountCents: Long,
        commissionRatePercent: Long,
        creatorUid: String,
        currency: String,
        providerHint: String,
        onDone: (String) -> Unit
    ) {
        viewModelScope.launch {
            _busy.value = true
            val res = repository.createPaymentIntent(
                itemType, itemId, itemTitle, grossAmountCents, commissionRatePercent,
                creatorUid, currency, providerHint
            )
            _busy.value = false
            res.onSuccess { refCode ->
                _events.tryEmit("Intent $refCode saved (PENDING_PAYMENT — no charge made).")
                onDone(refCode)
            }.onFailure { e ->
                _events.tryEmit(e.message ?: "Unable to record payment intent.")
            }
        }
    }

    fun submitSponsoredListing(
        businessName: String,
        tagline: String,
        category: String,
        language: String,
        targetUrl: String,
        budgetNote: String,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            _busy.value = true
            val res = repository.submitSponsoredListing(businessName, tagline, category, language, targetUrl, budgetNote)
            _busy.value = false
            emitResult(res, "Listing submitted for admin review.", onDone)
        }
    }

    fun markNotificationRead(id: String) {
        viewModelScope.launch { repository.markNotificationRead(id) }
    }

    fun markAllNotificationsRead(ids: List<String>) {
        if (ids.isEmpty()) return
        viewModelScope.launch { repository.markAllNotificationsRead(ids) }
    }

    // --- Admin Actions ---
    fun adminVerifyExpert(uid: String, verified: Boolean) {
        viewModelScope.launch {
            emitResult(repository.adminSetExpertVerified(uid, verified), if (verified) "Expert verified." else "Verification removed.")
        }
    }

    fun adminModerateProblem(problemId: String, status: String, visibility: String) {
        viewModelScope.launch {
            emitResult(repository.adminSetProblemStatus(problemId, status, visibility), "Problem updated.")
        }
    }

    fun adminModerateGuide(guideId: String, status: String, visibility: String) {
        viewModelScope.launch {
            emitResult(repository.adminSetGuideStatus(guideId, status, visibility), "Guide updated.")
        }
    }

    fun adminModerateListing(listingId: String, status: String, visibility: String) {
        viewModelScope.launch {
            emitResult(repository.adminSetSponsoredStatus(listingId, status, visibility), "Listing updated.")
        }
    }

    fun adminSetPaymentStatus(intent: PaymentIntentRecord, status: String) {
        viewModelScope.launch {
            emitResult(repository.adminUpdatePaymentStatus(intent, status), "Transaction updated to $status.")
        }
    }

    fun adminSaveConfig(
        guidePct: Long,
        consultPct: Long,
        proCents: Long,
        sponsorCents: Long,
        checkoutUrl: String,
        customLanguagesCsv: String
    ) {
        viewModelScope.launch {
            _busy.value = true
            val res = repository.adminSavePlatformConfig(
                guidePct, consultPct, proCents, sponsorCents, checkoutUrl, customLanguagesCsv
            )
            _busy.value = false
            emitResult(res, "Platform settings saved.")
        }
    }
}
