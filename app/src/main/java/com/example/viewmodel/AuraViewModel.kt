package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.DateUtils
import com.example.data.AiCoachRepository
import com.example.data.AuraRepository
import com.example.data.BucketCategory
import com.example.data.BucketItem
import com.example.data.CashfreeConfigState
import com.example.data.CashfreeOrderSession
import com.example.data.CashfreeRepository
import com.example.data.ChatMessage
import com.example.data.DailyPlanResult
import com.example.data.DailyPlanTask
import com.example.data.Goal2027
import com.example.data.GoalCategory
import com.example.data.HabitItem
import com.example.data.HabitTimeOfDay
import com.example.data.SubscriptionStatus
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.VisionBoardMeta
import com.example.data.VisionTemplate
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.UUID

sealed interface PaywallState {
    data object Idle : PaywallState
    data object CreatingOrder : PaywallState
    data class CheckoutActive(val session: CashfreeOrderSession) : PaywallState
    data object Verifying : PaywallState
    data class Error(val message: String) : PaywallState
    data object Unlocked : PaywallState
}

class AuraViewModel(
    private val repository: AuraRepository,
    val currentUserId: String,
    private val aiCoach: AiCoachRepository = AiCoachRepository(),
    val cashfreeRepository: CashfreeRepository = CashfreeRepository()
) : ViewModel() {

    private companion object {
        const val TAG = "AuraVM"
        const val STOP_TIMEOUT_MS = 5000L
    }

    // Two-tier Flow unwrapping so Firestore cancellations surface real messages cleanly.
    private fun <T> kotlinx.coroutines.flow.Flow<T>.toUiState(label: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w(TAG, "Stream error for $label", root)
                emit(UiState.Error(root.message ?: "Failed to load $label."))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading
            )

    val profileState: StateFlow<UiState<UserProfile?>> =
        repository.observeProfile(currentUserId).toUiState("profile")

    val goalsState: StateFlow<UiState<List<Goal2027>>> =
        repository.observeGoals(currentUserId).toUiState("goals")

    val habitsState: StateFlow<UiState<List<HabitItem>>> =
        repository.observeHabits(currentUserId).toUiState("habits")

    val bucketState: StateFlow<UiState<List<BucketItem>>> =
        repository.observeBucketItems(currentUserId).toUiState("bucket list")

    val visionBoardsState: StateFlow<UiState<List<VisionBoardMeta>>> =
        repository.observeVisionBoards(currentUserId).toUiState("vision boards")

    // Toast / Feedback channel
    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()
    fun clearToast() {
        _toastMessage.value = null
    }
    fun showToast(msg: String) {
        _toastMessage.value = msg
    }

    // Onboarding Quiz submission
    private val _quizSaving = MutableStateFlow(false)
    val quizSaving: StateFlow<Boolean> = _quizSaving.asStateFlow()

    fun submitQuiz(
        name: String,
        phone: String,
        email: String,
        country: String,
        vibe: String,
        goals: List<Goal2027>,
        starterHabits: List<HabitItem>,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            _quizSaving.value = true
            val result = repository.saveQuizOnboarding(
                userId = currentUserId,
                name = name,
                phone = phone,
                email = email,
                country = country,
                vibe = vibe,
                selectedGoals = goals,
                starterHabits = starterHabits
            )
            _quizSaving.value = false
            result.onFailure { e ->
                onError(e.localizedMessage ?: "Couldn't save your quiz. Please retry.")
            }
        }
    }

    fun updateProfile(
        name: String,
        phone: String,
        email: String,
        country: String,
        vibe: String
    ) {
        viewModelScope.launch {
            repository.updateProfileDetails(currentUserId, name, phone, email, country, vibe)
                .onSuccess { showToast("Profile updated ✨") }
                .onFailure { showToast(it.localizedMessage ?: "Update failed.") }
        }
    }

    // --- Cashfree Paywall ---
    val cashfreeConfig: CashfreeConfigState = cashfreeRepository.configState()

    private val _paywallState = MutableStateFlow<PaywallState>(PaywallState.Idle)
    val paywallState: StateFlow<PaywallState> = _paywallState.asStateFlow()

    private var paymentPollJob: Job? = null

    fun startCashfreeCheckout(currency: String, amount: Double) {
        val profile = (profileState.value as? UiState.Success)?.data
        paymentPollJob?.cancel()
        viewModelScope.launch {
            _paywallState.value = PaywallState.CreatingOrder
            val result = cashfreeRepository.createOrder(
                userId = currentUserId,
                customerName = profile?.name.orEmpty().ifBlank { "Aura Builder" },
                customerEmail = profile?.email.orEmpty(),
                customerPhone = profile?.phone.orEmpty(),
                amount = amount,
                currency = currency
            )
            result.onSuccess { session ->
                _paywallState.value = PaywallState.CheckoutActive(session)
                startPaymentPolling(session.orderId)
            }.onFailure { err ->
                _paywallState.value = PaywallState.Error(
                    err.localizedMessage ?: "Could not start Cashfree checkout."
                )
            }
        }
    }

    private fun startPaymentPolling(orderId: String) {
        paymentPollJob?.cancel()
        paymentPollJob = viewModelScope.launch {
            // Give the checkout dialog a moment to render before starting background checks.
            delay(3000L)
            while (isActive && _paywallState.value is PaywallState.CheckoutActive) {
                val result = cashfreeRepository.verifyOrder(orderId)
                val status = result.getOrNull()
                if (status != null) {
                    if (status.isPaid) {
                        unlockWithPaidOrder(status.orderId, status.orderCurrency, status.orderAmount)
                        return@launch
                    } else if (status.isTerminalFailure) {
                        _paywallState.value = PaywallState.Error(
                            "Order ${status.orderStatus.lowercase()}. Tap Pay to start a fresh checkout."
                        )
                        return@launch
                    }
                }
                delay(3000L)
            }
        }
    }

    private suspend fun unlockWithPaidOrder(orderId: String, currency: String, amount: Double) {
        paymentPollJob?.cancel()
        repository.updateSubscriptionStatus(
            userId = currentUserId,
            status = SubscriptionStatus.ACTIVE,
            orderId = orderId,
            currency = currency,
            amount = amount
        ).onSuccess {
            _paywallState.value = PaywallState.Unlocked
            showToast("2027 Pass unlocked! Let's cook 🚀")
        }.onFailure { e ->
            _paywallState.value = PaywallState.Error(
                e.localizedMessage ?: "Payment verified but failed to sync pass."
            )
        }
    }

    fun verifyCashfreeOrder(orderId: String) {
        if (_paywallState.value is PaywallState.Verifying) return
        paymentPollJob?.cancel()
        viewModelScope.launch {
            _paywallState.value = PaywallState.Verifying
            val result = cashfreeRepository.verifyOrder(orderId)
            result.onSuccess { status ->
                if (status.isPaid) {
                    unlockWithPaidOrder(status.orderId, status.orderCurrency, status.orderAmount)
                } else {
                    _paywallState.value = PaywallState.Error(
                        "Order status is ${status.orderStatus}. Complete payment in Cashfree to unlock."
                    )
                }
            }.onFailure { err ->
                _paywallState.value = PaywallState.Error(
                    err.localizedMessage ?: "Could not verify Cashfree payment."
                )
            }
        }
    }

    fun dismissCheckoutToIdle() {
        paymentPollJob?.cancel()
        _paywallState.value = PaywallState.Idle
    }

    fun resetPaywallState() {
        paymentPollJob?.cancel()
        _paywallState.value = PaywallState.Idle
    }

    fun unlockDemoPreview() {
        paymentPollJob?.cancel()
        viewModelScope.launch {
            repository.updateSubscriptionStatus(
                userId = currentUserId,
                status = SubscriptionStatus.DEMO,
                orderId = "demo_preview",
                currency = "USD",
                amount = 0.0
            ).onSuccess {
                _paywallState.value = PaywallState.Unlocked
                showToast("Demo Preview enabled. Add Cashfree secrets for live billing.")
            }.onFailure { e ->
                _paywallState.value = PaywallState.Error(e.localizedMessage ?: "Could not open preview.")
            }
        }
    }

    override fun onCleared() {
        paymentPollJob?.cancel()
        super.onCleared()
    }

    // --- Goals ---
    fun addGoal(
        title: String,
        category: GoalCategory,
        targetValue: Double,
        currentValue: Double,
        unit: String,
        notes: String
    ) {
        viewModelScope.launch {
            repository.addGoal(currentUserId, title, category, targetValue, currentValue, unit, notes)
                .onSuccess { showToast("Goal locked in 🎯") }
                .onFailure { showToast(it.localizedMessage ?: "Could not save goal.") }
        }
    }

    fun updateGoalProgress(goal: Goal2027, newValue: Double) {
        viewModelScope.launch {
            val clamped = newValue.coerceIn(0.0, maxOf(goal.targetValue * 2.0, 1.0))
            repository.updateGoalProgress(currentUserId, goal.id, clamped)
                .onFailure { showToast(it.localizedMessage ?: "Failed to update meter.") }
        }
    }

    fun deleteGoal(goalId: String) {
        viewModelScope.launch {
            repository.deleteGoal(currentUserId, goalId)
                .onSuccess { showToast("Goal removed") }
                .onFailure { showToast(it.localizedMessage ?: "Delete failed.") }
        }
    }

    // --- Habits & Daily Check-In ---
    fun addHabit(
        title: String,
        goalId: String = "",
        goalTitle: String = "",
        timeOfDay: HabitTimeOfDay = HabitTimeOfDay.ANYTIME,
        aiSuggested: Boolean = false
    ) {
        viewModelScope.launch {
            repository.addHabit(currentUserId, title, goalId, goalTitle, timeOfDay, aiSuggested)
                .onSuccess { showToast("Added to daily check-in ✓") }
                .onFailure { showToast(it.localizedMessage ?: "Could not add habit.") }
        }
    }

    fun toggleHabitToday(habit: HabitItem) {
        val today = DateUtils.todayIso()
        val wasDone = today in habit.completedDates
        val profile = (profileState.value as? UiState.Success)?.data
        viewModelScope.launch {
            repository.toggleHabitForDate(currentUserId, habit, today)
                .onSuccess {
                    if (!wasDone) {
                        repository.recordDailyCheckIn(currentUserId, profile)
                    }
                }
                .onFailure { showToast(it.localizedMessage ?: "Check-in failed.") }
        }
    }

    fun deleteHabit(habitId: String) {
        viewModelScope.launch {
            repository.deleteHabit(currentUserId, habitId)
                .onFailure { showToast(it.localizedMessage ?: "Could not remove habit.") }
        }
    }

    // --- Bucket List ---
    fun addBucketItem(title: String, category: BucketCategory, quarter: String, notes: String) {
        viewModelScope.launch {
            repository.addBucketItem(currentUserId, title, category, quarter, notes)
                .onSuccess { showToast("Added to bucket list ✨") }
                .onFailure { showToast(it.localizedMessage ?: "Could not save item.") }
        }
    }

    fun toggleBucketItem(item: BucketItem) {
        viewModelScope.launch {
            repository.toggleBucketItem(currentUserId, item.id, !item.completed)
                .onFailure { showToast(it.localizedMessage ?: "Update failed.") }
        }
    }

    fun deleteBucketItem(itemId: String) {
        viewModelScope.launch {
            repository.deleteBucketItem(currentUserId, itemId)
                .onFailure { showToast(it.localizedMessage ?: "Delete failed.") }
        }
    }

    // --- Vision Board Metadata ---
    fun saveVisionBoardMeta(
        title: String,
        template: VisionTemplate,
        affirmations: List<String>,
        photoCount: Int,
        localImagePath: String
    ) {
        viewModelScope.launch {
            repository.saveVisionBoardMeta(currentUserId, title, template, affirmations, photoCount, localImagePath)
                .onSuccess { showToast("Vision board saved ✨") }
                .onFailure { showToast(it.localizedMessage ?: "Could not save board metadata.") }
        }
    }

    fun deleteVisionBoardMeta(boardId: String) {
        viewModelScope.launch {
            repository.deleteVisionBoardMeta(currentUserId, boardId)
                .onFailure { showToast(it.localizedMessage ?: "Could not delete board.") }
        }
    }

    // --- AI Coach (Firebase AI Logic) ---
    private val _dailyPlanState = MutableStateFlow<UiState<DailyPlanResult>?>(null)
    val dailyPlanState: StateFlow<UiState<DailyPlanResult>?> = _dailyPlanState.asStateFlow()

    private val _chatMessages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val chatMessages: StateFlow<List<ChatMessage>> = _chatMessages.asStateFlow()

    private val _chatBusy = MutableStateFlow(false)
    val chatBusy: StateFlow<Boolean> = _chatBusy.asStateFlow()

    private val _chatError = MutableStateFlow<String?>(null)
    val chatError: StateFlow<String?> = _chatError.asStateFlow()

    fun generateTodayPlan() {
        val profile = (profileState.value as? UiState.Success)?.data
        val goals = (goalsState.value as? UiState.Success)?.data.orEmpty()
        val habits = (habitsState.value as? UiState.Success)?.data.orEmpty()

        viewModelScope.launch {
            _dailyPlanState.value = UiState.Loading
            try {
                val plan = aiCoach.generateDailyGamePlan(profile, goals, habits)
                _dailyPlanState.value = UiState.Success(plan)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Daily plan generation timed out", e)
                _dailyPlanState.value = UiState.Error("AI Coach timed out. Tap Generate to retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Daily plan generation failed", e)
                _dailyPlanState.value = UiState.Error(
                    e.localizedMessage ?: "Failed to generate today's game plan."
                )
            }
        }
    }

    fun addPlanTaskToHabits(task: DailyPlanTask) {
        addHabit(
            title = task.title,
            goalTitle = task.goalTitle,
            timeOfDay = task.timeOfDay,
            aiSuggested = true
        )
    }

    fun sendCoachMessage(userText: String) {
        val clean = userText.trim()
        if (clean.isEmpty() || _chatBusy.value) return
        val profile = (profileState.value as? UiState.Success)?.data
        val goals = (goalsState.value as? UiState.Success)?.data.orEmpty()
        val habits = (habitsState.value as? UiState.Success)?.data.orEmpty()

        val priorHistory = _chatMessages.value.filter { !it.streaming }
        val userMsg = ChatMessage(id = UUID.randomUUID().toString(), role = "user", text = clean)
        val placeholderId = UUID.randomUUID().toString()
        val placeholderMsg = ChatMessage(id = placeholderId, role = "model", text = "", streaming = true)

        _chatError.value = null
        _chatBusy.value = true
        _chatMessages.value = priorHistory + userMsg + placeholderMsg

        viewModelScope.launch {
            try {
                val finalReply = aiCoach.streamCoachReply(
                    history = priorHistory,
                    userPrompt = clean,
                    profile = profile,
                    goals = goals,
                    habits = habits,
                    onPartial = { partial ->
                        _chatMessages.value = _chatMessages.value.map { msg ->
                            if (msg.id == placeholderId) msg.copy(text = partial, streaming = true) else msg
                        }
                    }
                )
                _chatMessages.value = _chatMessages.value.map { msg ->
                    if (msg.id == placeholderId) msg.copy(text = finalReply, streaming = false) else msg
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Coach chat timed out", e)
                _chatMessages.value = _chatMessages.value.filterNot { it.id == placeholderId }
                _chatError.value = "AI Coach timed out. Please send again."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Coach chat failed", e)
                _chatMessages.value = _chatMessages.value.filterNot { it.id == placeholderId }
                _chatError.value = e.localizedMessage ?: "Couldn't reach AI Coach right now."
            } finally {
                _chatBusy.value = false
            }
        }
    }
}
