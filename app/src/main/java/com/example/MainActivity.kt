package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.DashboardCustomize
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.configureAppCheck
import com.example.core.signOutUser
import com.example.data.AuraRepository
import com.example.data.UiState
import com.example.ui.screens.AiCoachScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BucketListScreen
import com.example.ui.screens.CashfreePaywallScreen
import com.example.ui.screens.AuraLegalInfo
import com.example.ui.screens.CompliancePage
import com.example.ui.screens.CompliancePageDialog
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.OnboardingQuizScreen
import com.example.ui.screens.ProfileSheet
import com.example.ui.screens.VisionBoardScreen
import com.example.ui.theme.Aura2027Theme
import com.example.viewmodel.AuraViewModel
import com.example.viewmodel.PaywallState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent before Compose UI, ViewModels, or Firebase calls.
        configureAppCheck(this, intent)

        // STEP 2: Enable full edge-to-edge layout.
        enableEdgeToEdge()

        setContent {
            Aura2027Theme {
                AuraAppRoot()
            }
        }
    }
}

private fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        trySend(firebaseAuth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

private enum class AuraTab(
    val labelRes: Int,
    val activeIcon: ImageVector,
    val inactiveIcon: ImageVector,
    val testTag: String
) {
    TODAY(R.string.tab_today, Icons.Rounded.Home, Icons.Outlined.Home, "nav_today"),
    COACH(R.string.tab_coach, Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome, "nav_coach"),
    VISION(R.string.tab_vision, Icons.Rounded.DashboardCustomize, Icons.Outlined.DashboardCustomize, "nav_vision"),
    BUCKET(R.string.tab_bucket, Icons.Rounded.Flag, Icons.Outlined.Flag, "nav_bucket")
}

@Composable
private fun AuraAppRoot(auth: FirebaseAuth = Firebase.auth) {
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser
    var activeCompliancePage by remember { mutableStateOf<CompliancePage?>(null) }

    if (user == null) {
        AuthScreen(
            onAuthSuccess = {},
            onOpenCompliance = { activeCompliancePage = it }
        )
    } else {
        // Key by uid so account switches tear down and recreate Firestore listeners cleanly.
        key(user.uid) {
            AuthenticatedAuraShell(
                user = user,
                onOpenCompliance = { activeCompliancePage = it }
            )
        }
    }

    val openPage = activeCompliancePage
    if (openPage != null) {
        CompliancePageDialog(
            page = openPage,
            onSelectPage = { activeCompliancePage = it },
            onClose = { activeCompliancePage = null }
        )
    }
}

@Composable
private fun AuthenticatedAuraShell(
    user: FirebaseUser,
    onOpenCompliance: (CompliancePage) -> Unit
) {
    val viewModel: AuraViewModel = viewModel(
        key = user.uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                AuraViewModel(
                    repository = AuraRepository(db),
                    currentUserId = user.uid
                )
            }
        }
    )

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val goalsState by viewModel.goalsState.collectAsStateWithLifecycle()
    val habitsState by viewModel.habitsState.collectAsStateWithLifecycle()
    val bucketState by viewModel.bucketState.collectAsStateWithLifecycle()
    val visionBoardsState by viewModel.visionBoardsState.collectAsStateWithLifecycle()
    val quizSaving by viewModel.quizSaving.collectAsStateWithLifecycle()
    val paywallState by viewModel.paywallState.collectAsStateWithLifecycle()

    val dailyPlanState by viewModel.dailyPlanState.collectAsStateWithLifecycle()
    val chatMessages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val chatBusy by viewModel.chatBusy.collectAsStateWithLifecycle()
    val chatError by viewModel.chatError.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(AuraTab.TODAY) }
    var showProfileSheet by remember { mutableStateOf(false) }
    var forceShowPaywall by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(toastMessage) {
        val msg = toastMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearToast()
    }

    LaunchedEffect(paywallState) {
        if (paywallState is PaywallState.Unlocked) {
            forceShowPaywall = false
            viewModel.resetPaywallState()
        }
    }

    when (val pState = profileState) {
        is UiState.Loading -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(modifier = Modifier.size(34.dp))
                    Spacer(modifier = Modifier.height(14.dp))
                    Text("Loading your 2027 space...", style = MaterialTheme.typography.bodyLarge)
                }
            }
        }

        is UiState.Error -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.errorContainer
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            "Couldn't load your profile",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            pState.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Button(onClick = { signOutUser(credentialManager, scope) }) {
                            Text("Sign out & Retry")
                        }
                    }
                }
            }
        }

        is UiState.Success -> {
            val profile = pState.data
            if (profile == null || !profile.quizCompleted) {
                OnboardingQuizScreen(
                    initialName = user.displayName.orEmpty(),
                    initialEmail = user.email.orEmpty(),
                    isSaving = quizSaving,
                    onSubmitQuiz = { name, phone, email, country, vibe, goals, habits, onError ->
                        viewModel.submitQuiz(name, phone, email, country, vibe, goals, habits, onError)
                    },
                    onOpenCompliance = onOpenCompliance
                )
            } else if (forceShowPaywall) {
                BackHandler { forceShowPaywall = false }
                CashfreePaywallScreen(
                    profile = profile,
                    cashfreeConfig = viewModel.cashfreeConfig,
                    cashfreeRepository = viewModel.cashfreeRepository,
                    paywallState = paywallState,
                    onPayClick = { currency, amount ->
                        viewModel.startCashfreeCheckout(currency, amount)
                    },
                    onVerifyOrder = { orderId ->
                        viewModel.verifyCashfreeOrder(orderId)
                    },
                    onDismissCheckout = { viewModel.dismissCheckoutToIdle() },
                    onDemoUnlock = {
                        viewModel.unlockDemoPreview()
                    },
                    onClose = { forceShowPaywall = false },
                    onOpenCompliance = onOpenCompliance
                )
            } else {
                val isLocked = !profile.hasUnlockedAccess
                val priceLabel = AuraLegalInfo.PRICE_DISPLAY
                val openPaywall: () -> Unit = {
                    viewModel.resetPaywallState()
                    forceShowPaywall = true
                }

                val goals = (goalsState as? UiState.Success)?.data.orEmpty()
                val habits = (habitsState as? UiState.Success)?.data.orEmpty()
                val bucketItems = (bucketState as? UiState.Success)?.data.orEmpty()
                val visionBoards = (visionBoardsState as? UiState.Success)?.data.orEmpty()

                if (currentTab != AuraTab.TODAY) {
                    BackHandler { currentTab = AuraTab.TODAY }
                }

                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val useRail = maxWidth >= 680.dp

                    Scaffold(
                        containerColor = MaterialTheme.colorScheme.background,
                        contentWindowInsets = WindowInsets.safeDrawing,
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                        bottomBar = {
                            if (!useRail) {
                                NavigationBar(
                                    windowInsets = WindowInsets.navigationBars,
                                    containerColor = MaterialTheme.colorScheme.surface
                                ) {
                                    AuraTab.entries.forEach { tab ->
                                        val selected = currentTab == tab
                                        val tabLocked = isLocked && tab != AuraTab.TODAY
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = { currentTab = tab },
                                            icon = {
                                                BadgedBox(
                                                    badge = {
                                                        if (tabLocked) {
                                                            Icon(
                                                                imageVector = Icons.Rounded.Lock,
                                                                contentDescription = "Locked",
                                                                tint = MaterialTheme.colorScheme.primary,
                                                                modifier = Modifier.size(12.dp)
                                                            )
                                                        }
                                                    }
                                                ) {
                                                    Icon(
                                                        if (selected) tab.activeIcon else tab.inactiveIcon,
                                                        contentDescription = stringResource(tab.labelRes)
                                                    )
                                                }
                                            },
                                            label = { Text(stringResource(tab.labelRes)) },
                                            modifier = Modifier.testTag(tab.testTag)
                                        )
                                    }
                                }
                            }
                        }
                    ) { innerPadding ->
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                        ) {
                            if (useRail) {
                                NavigationRail(
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    modifier = Modifier.fillMaxHeight()
                                ) {
                                    Spacer(modifier = Modifier.height(16.dp))
                                    AuraTab.entries.forEach { tab ->
                                        val selected = currentTab == tab
                                        val tabLocked = isLocked && tab != AuraTab.TODAY
                                        NavigationRailItem(
                                            selected = selected,
                                            onClick = { currentTab = tab },
                                            icon = {
                                                BadgedBox(
                                                    badge = {
                                                        if (tabLocked) {
                                                            Icon(
                                                                imageVector = Icons.Rounded.Lock,
                                                                contentDescription = "Locked",
                                                                tint = MaterialTheme.colorScheme.primary,
                                                                modifier = Modifier.size(12.dp)
                                                            )
                                                        }
                                                    }
                                                ) {
                                                    Icon(
                                                        if (selected) tab.activeIcon else tab.inactiveIcon,
                                                        contentDescription = stringResource(tab.labelRes)
                                                    )
                                                }
                                            },
                                            label = { Text(stringResource(tab.labelRes)) },
                                            modifier = Modifier.testTag(tab.testTag)
                                        )
                                    }
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                                contentAlignment = Alignment.TopCenter
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .widthIn(max = 720.dp)
                                ) {
                                    when (currentTab) {
                                        AuraTab.TODAY -> DashboardScreen(
                                            profile = profile,
                                            goals = goals,
                                            habits = habits,
                                            onToggleHabit = viewModel::toggleHabitToday,
                                            onAddHabit = { title, goalId, goalTitle, time ->
                                                viewModel.addHabit(title, goalId, goalTitle, time)
                                            },
                                            onDeleteHabit = viewModel::deleteHabit,
                                            onAddGoal = viewModel::addGoal,
                                            onUpdateGoalProgress = viewModel::updateGoalProgress,
                                            onDeleteGoal = viewModel::deleteGoal,
                                            onOpenAiCoach = { currentTab = AuraTab.COACH },
                                            onOpenProfile = { showProfileSheet = true },
                                            isLocked = isLocked,
                                            priceLabel = priceLabel,
                                            onUnlockClick = openPaywall,
                                            onOpenCompliance = onOpenCompliance
                                        )

                                        AuraTab.COACH -> AiCoachScreen(
                                            dailyPlanState = dailyPlanState,
                                            chatMessages = chatMessages,
                                            chatBusy = chatBusy,
                                            chatError = chatError,
                                            onGeneratePlan = viewModel::generateTodayPlan,
                                            onAddTaskToHabits = viewModel::addPlanTaskToHabits,
                                            onSendMessage = viewModel::sendCoachMessage,
                                            isLocked = isLocked,
                                            priceLabel = priceLabel,
                                            onUnlockClick = openPaywall,
                                            onBackToTimer = { currentTab = AuraTab.TODAY }
                                        )

                                        AuraTab.VISION -> VisionBoardScreen(
                                            savedBoards = visionBoards,
                                            onSaveBoardMeta = viewModel::saveVisionBoardMeta,
                                            onDeleteBoardMeta = viewModel::deleteVisionBoardMeta,
                                            onNotify = viewModel::showToast,
                                            isLocked = isLocked,
                                            priceLabel = priceLabel,
                                            onUnlockClick = openPaywall,
                                            onBackToTimer = { currentTab = AuraTab.TODAY }
                                        )

                                        AuraTab.BUCKET -> BucketListScreen(
                                            items = bucketItems,
                                            onAddItem = viewModel::addBucketItem,
                                            onToggleItem = viewModel::toggleBucketItem,
                                            onDeleteItem = viewModel::deleteBucketItem,
                                            isLocked = isLocked,
                                            priceLabel = priceLabel,
                                            onUnlockClick = openPaywall,
                                            onBackToTimer = { currentTab = AuraTab.TODAY }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (showProfileSheet) {
                        ProfileSheet(
                            profile = profile,
                            onDismiss = { showProfileSheet = false },
                            onSaveProfile = viewModel::updateProfile,
                            onOpenPaywall = openPaywall,
                            onSignOut = { signOutUser(credentialManager, scope) },
                            onOpenCompliance = onOpenCompliance
                        )
                    }
                }
            }
        }
    }
}
