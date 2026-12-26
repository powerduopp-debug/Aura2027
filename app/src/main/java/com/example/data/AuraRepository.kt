package com.example.data

import com.example.core.DateUtils
import com.example.core.OperationType
import com.example.core.handleFirestoreError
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
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class AuraRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(expectedUid: String): String {
        val current = auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to save your data.")
        check(current == expectedUid) { "Signed-in account changed. Please try again." }
        return current
    }

    private fun handleStreamError(error: Throwable, uid: String, path: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val ex = firestoreError ?: (error as? Exception)
        if (ex != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(ex, OperationType.LIST, path)
        }
        throw error
    }

    // --- Real-time Streams ---

    fun observeProfile(userId: String): Flow<UserProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error -> handleStreamError(error, userId, path) }
        )
    }

    fun observeGoals(userId: String): Flow<List<Goal2027>> = flow {
        val path = "users/$userId/goals"
        emitAll(
            db.collection("users").document(userId).collection("goals")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Goal2027::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { !it.archived }
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error -> handleStreamError(error, userId, path) }
        )
    }

    fun observeHabits(userId: String): Flow<List<HabitItem>> = flow {
        val path = "users/$userId/habits"
        emitAll(
            db.collection("users").document(userId).collection("habits")
                .snapshots()
                .map { snap ->
                    snap.toObjects(HabitItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(compareBy({ it.timeEnum.ordinal }, { it.title.lowercase() }))
                }
                .catch { error -> handleStreamError(error, userId, path) }
        )
    }

    fun observeBucketItems(userId: String): Flow<List<BucketItem>> = flow {
        val path = "users/$userId/bucket_items"
        emitAll(
            db.collection("users").document(userId).collection("bucket_items")
                .snapshots()
                .map { snap ->
                    snap.toObjects(BucketItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(compareBy({ it.completed }, { it.quarter }, { it.title.lowercase() }))
                }
                .catch { error -> handleStreamError(error, userId, path) }
        )
    }

    fun observeVisionBoards(userId: String): Flow<List<VisionBoardMeta>> = flow {
        val path = "users/$userId/vision_boards"
        emitAll(
            db.collection("users").document(userId).collection("vision_boards")
                .snapshots()
                .map { snap ->
                    snap.toObjects(VisionBoardMeta::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error -> handleStreamError(error, userId, path) }
        )
    }

    // --- Profile & Quiz Mutations ---

    suspend fun saveQuizOnboarding(
        userId: String,
        name: String,
        phone: String,
        email: String,
        country: String,
        vibe: String,
        selectedGoals: List<Goal2027>,
        starterHabits: List<HabitItem>
    ): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val safeName = name.trim().take(100)
            require(safeName.isNotEmpty()) { "Please enter your name." }
            val userRef = db.collection("users").document(uid)
            val existingSnap = userRef.get().await()

            val batch = db.batch()
            if (existingSnap.exists()) {
                batch.update(
                    userRef,
                    mapOf(
                        "name" to safeName,
                        "phone" to phone.trim().take(30),
                        "email" to email.trim().take(150),
                        "country" to country.trim().take(80),
                        "vibe" to vibe.trim().take(80),
                        "quizCompleted" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.set(
                    userRef,
                    mapOf(
                        "userId" to uid,
                        "name" to safeName,
                        "phone" to phone.trim().take(30),
                        "email" to email.trim().take(150),
                        "country" to country.trim().take(80),
                        "vibe" to vibe.trim().take(80),
                        "quizCompleted" to true,
                        "subscriptionStatus" to SubscriptionStatus.FREE.name,
                        "streakCount" to 1L,
                        "longestStreak" to 1L,
                        "lastCheckInDate" to DateUtils.todayIso(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            selectedGoals.forEach { goal ->
                val goalRef = userRef.collection("goals").document()
                val payload = mapOf(
                    "userId" to uid,
                    "title" to goal.title.trim().take(120).ifEmpty { "2027 Goal" },
                    "category" to goal.categoryEnum.name,
                    "targetValue" to goal.targetValue.coerceIn(1.0, 1_000_000_000.0),
                    "currentValue" to goal.currentValue.coerceIn(0.0, 1_000_000_000.0),
                    "unit" to goal.unit.trim().take(30).ifEmpty { "steps" },
                    "notes" to goal.notes.trim().take(500).ifEmpty { null },
                    "archived" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                batch.set(goalRef, payload)
            }

            starterHabits.forEach { habit ->
                val habitRef = userRef.collection("habits").document()
                val payload = mapOf(
                    "userId" to uid,
                    "title" to habit.title.trim().take(120).ifEmpty { "Daily win" },
                    "goalTitle" to habit.goalTitle.trim().take(120).ifEmpty { null },
                    "timeOfDay" to habit.timeEnum.name,
                    "completedDates" to emptyList<String>(),
                    "streak" to 0L,
                    "aiSuggested" to habit.aiSuggested,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                batch.set(habitRef, payload)
            }

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateProfileDetails(
        userId: String,
        name: String,
        phone: String,
        email: String,
        country: String,
        vibe: String
    ): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val safeName = name.trim().take(100)
            require(safeName.isNotEmpty()) { "Name cannot be empty." }
            db.collection("users").document(uid).update(
                mapOf(
                    "name" to safeName,
                    "phone" to phone.trim().take(30),
                    "email" to email.trim().take(150),
                    "country" to country.trim().take(80),
                    "vibe" to vibe.trim().take(80),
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

    suspend fun updateSubscriptionStatus(
        userId: String,
        status: SubscriptionStatus,
        orderId: String,
        currency: String,
        amount: Double
    ): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            db.collection("users").document(uid).update(
                mapOf(
                    "subscriptionStatus" to status.name,
                    "cashfreeOrderId" to orderId.trim().take(120),
                    "cashfreeCurrency" to currency.trim().take(10),
                    "paidAmount" to amount.coerceIn(0.0, 100_000.0),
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

    suspend fun recordDailyCheckIn(
        userId: String,
        currentProfile: UserProfile?
    ): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val today = DateUtils.todayIso()
            if (currentProfile?.lastCheckInDate == today) return Result.success(Unit)
            val yesterday = DateUtils.dateIsoDaysAgo(1)
            val nextStreak = if (currentProfile?.lastCheckInDate == yesterday) {
                (currentProfile.streakCount + 1L).coerceAtMost(10_000L)
            } else {
                1L
            }
            val nextLongest = maxOf(currentProfile?.longestStreak ?: 0L, nextStreak)
            db.collection("users").document(uid).update(
                mapOf(
                    "streakCount" to nextStreak,
                    "longestStreak" to nextLongest,
                    "lastCheckInDate" to today,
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

    // --- Goals CRUD ---

    suspend fun addGoal(
        userId: String,
        title: String,
        category: GoalCategory,
        targetValue: Double,
        currentValue: Double,
        unit: String,
        notes: String
    ): Result<Unit> {
        var docPath = "users/$userId/goals"
        return try {
            val uid = requireUserId(userId)
            val cleanTitle = title.trim().take(120)
            require(cleanTitle.isNotEmpty()) { "Goal title is required." }
            val ref = db.collection("users").document(uid).collection("goals").document()
            docPath = ref.path
            val payload = mapOf(
                "userId" to uid,
                "title" to cleanTitle,
                "category" to category.name,
                "targetValue" to targetValue.coerceIn(1.0, 1_000_000_000.0),
                "currentValue" to currentValue.coerceIn(0.0, 1_000_000_000.0),
                "unit" to unit.trim().take(30).ifEmpty { category.defaultUnit },
                "notes" to notes.trim().take(500).ifEmpty { null },
                "archived" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateGoalProgress(
        userId: String,
        goalId: String,
        newValue: Double
    ): Result<Unit> {
        val docPath = "users/$userId/goals/$goalId"
        return try {
            val uid = requireUserId(userId)
            require(goalId.isNotBlank())
            db.collection("users").document(uid).collection("goals").document(goalId).update(
                mapOf(
                    "currentValue" to newValue.coerceIn(0.0, 1_000_000_000.0),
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

    suspend fun deleteGoal(userId: String, goalId: String): Result<Unit> {
        val docPath = "users/$userId/goals/$goalId"
        return try {
            val uid = requireUserId(userId)
            db.collection("users").document(uid).collection("goals").document(goalId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- Habits CRUD ---

    suspend fun addHabit(
        userId: String,
        title: String,
        goalId: String,
        goalTitle: String,
        timeOfDay: HabitTimeOfDay,
        aiSuggested: Boolean = false
    ): Result<Unit> {
        var docPath = "users/$userId/habits"
        return try {
            val uid = requireUserId(userId)
            val cleanTitle = title.trim().take(120)
            require(cleanTitle.isNotEmpty()) { "Habit title is required." }
            val ref = db.collection("users").document(uid).collection("habits").document()
            docPath = ref.path
            val payload = mapOf(
                "userId" to uid,
                "title" to cleanTitle,
                "goalId" to goalId.trim().take(128).ifEmpty { null },
                "goalTitle" to goalTitle.trim().take(120).ifEmpty { null },
                "timeOfDay" to timeOfDay.name,
                "completedDates" to emptyList<String>(),
                "streak" to 0L,
                "aiSuggested" to aiSuggested,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleHabitForDate(
        userId: String,
        habit: HabitItem,
        dateIso: String = DateUtils.todayIso()
    ): Result<Unit> {
        val docPath = "users/$userId/habits/${habit.id}"
        return try {
            val uid = requireUserId(userId)
            require(habit.id.isNotBlank())
            val mutable = habit.completedDates.toMutableSet()
            if (mutable.contains(dateIso)) {
                mutable.remove(dateIso)
            } else {
                mutable.add(dateIso)
            }
            val updatedDates = mutable.sorted().takeLast(390)
            val newStreak = DateUtils.calculateStreak(updatedDates, DateUtils.todayIso()).toLong()
            db.collection("users").document(uid).collection("habits").document(habit.id).update(
                mapOf(
                    "completedDates" to updatedDates,
                    "streak" to newStreak,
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

    suspend fun deleteHabit(userId: String, habitId: String): Result<Unit> {
        val docPath = "users/$userId/habits/$habitId"
        return try {
            val uid = requireUserId(userId)
            db.collection("users").document(uid).collection("habits").document(habitId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- Bucket List CRUD ---

    suspend fun addBucketItem(
        userId: String,
        title: String,
        category: BucketCategory,
        quarter: String,
        notes: String
    ): Result<Unit> {
        var docPath = "users/$userId/bucket_items"
        return try {
            val uid = requireUserId(userId)
            val cleanTitle = title.trim().take(140)
            require(cleanTitle.isNotEmpty()) { "Bucket list item cannot be empty." }
            val ref = db.collection("users").document(uid).collection("bucket_items").document()
            docPath = ref.path
            val payload = mapOf(
                "userId" to uid,
                "title" to cleanTitle,
                "category" to category.name,
                "quarter" to quarter.trim().take(20).ifEmpty { "2027" },
                "notes" to notes.trim().take(500).ifEmpty { null },
                "completed" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleBucketItem(
        userId: String,
        itemId: String,
        completed: Boolean
    ): Result<Unit> {
        val docPath = "users/$userId/bucket_items/$itemId"
        return try {
            val uid = requireUserId(userId)
            db.collection("users").document(uid).collection("bucket_items").document(itemId).update(
                mapOf(
                    "completed" to completed,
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

    suspend fun deleteBucketItem(userId: String, itemId: String): Result<Unit> {
        val docPath = "users/$userId/bucket_items/$itemId"
        return try {
            val uid = requireUserId(userId)
            db.collection("users").document(uid).collection("bucket_items").document(itemId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- Vision Boards Metadata CRUD ---

    suspend fun saveVisionBoardMeta(
        userId: String,
        title: String,
        template: VisionTemplate,
        affirmations: List<String>,
        photoCount: Int,
        localImagePath: String
    ): Result<Unit> {
        var docPath = "users/$userId/vision_boards"
        return try {
            val uid = requireUserId(userId)
            val ref = db.collection("users").document(uid).collection("vision_boards").document()
            docPath = ref.path
            val payload = mapOf(
                "userId" to uid,
                "title" to title.trim().take(80).ifEmpty { "2027 Vision Board" },
                "templateId" to template.name,
                "affirmations" to affirmations.map { it.trim().take(40) }.filter { it.isNotEmpty() }.take(10),
                "photoCount" to photoCount.coerceIn(0, 30).toLong(),
                "localImagePath" to localImagePath.take(400).ifEmpty { null },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteVisionBoardMeta(userId: String, boardId: String): Result<Unit> {
        val docPath = "users/$userId/vision_boards/$boardId"
        return try {
            val uid = requireUserId(userId)
            db.collection("users").document(uid).collection("vision_boards").document(boardId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
