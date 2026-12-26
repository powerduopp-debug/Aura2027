package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.CountdownParts
import com.example.core.DateUtils
import com.example.data.Goal2027
import com.example.data.GoalCategory
import com.example.data.HabitItem
import com.example.data.HabitTimeOfDay
import com.example.data.UserProfile
import com.example.ui.components.LockedFeatureSection
import com.example.ui.theme.AuraDarkInk
import com.example.ui.theme.AuraGold
import com.example.ui.theme.AuraMatcha
import com.example.ui.theme.AuraRoseBright
import com.example.ui.theme.JetBrainsMonoFamily
import kotlinx.coroutines.delay

@Composable
fun DashboardScreen(
    profile: UserProfile?,
    goals: List<Goal2027>,
    habits: List<HabitItem>,
    onToggleHabit: (HabitItem) -> Unit,
    onAddHabit: (String, String, String, HabitTimeOfDay) -> Unit,
    onDeleteHabit: (String) -> Unit,
    onAddGoal: (String, GoalCategory, Double, Double, String, String) -> Unit,
    onUpdateGoalProgress: (Goal2027, Double) -> Unit,
    onDeleteGoal: (String) -> Unit,
    onOpenAiCoach: () -> Unit,
    onOpenProfile: () -> Unit,
    isLocked: Boolean = false,
    priceLabel: String = AuraLegalInfo.PRICE_DISPLAY,
    onUnlockClick: () -> Unit = {},
    onOpenCompliance: (CompliancePage) -> Unit = {}
) {
    var countdown by remember { mutableStateOf(DateUtils.countdownToEndOf2027()) }
    LaunchedEffect(Unit) {
        while (true) {
            countdown = DateUtils.countdownToEndOf2027()
            delay(1000L)
        }
    }

    var showAddGoalDialog by remember { mutableStateOf(false) }
    var showAddHabitDialog by remember { mutableStateOf(false) }
    var progressGoalTarget by remember { mutableStateOf<Goal2027?>(null) }

    val today = remember { DateUtils.todayIso() }
    val doneToday = remember(habits, today) { habits.count { today in it.completedDates } }
    val last7 = remember { DateUtils.lastNDates(7) }
    val last28 = remember { DateUtils.lastNDates(28) }

    val weeklyRates = remember(habits, last7) {
        last7.map { date ->
            if (habits.isEmpty()) 0f
            else habits.count { date in it.completedDates }.toFloat() / habits.size.toFloat()
        }
    }
    val consistencyPct = remember(weeklyRates) {
        if (weeklyRates.isEmpty()) 0 else (weeklyRates.average() * 100).toInt()
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Hey, ${profile?.name?.substringBefore(" ")?.ifBlank { "Builder" } ?: "Builder"}",
                        style = MaterialTheme.typography.headlineLarge
                    )
                    Text(
                        text = if (isLocked) {
                            "Free 2027 timer active • Unlock full access once"
                        } else {
                            "${profile?.vibe ?: "Soft Discipline"} • $doneToday/${habits.size} done today"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = if (isLocked) {
                            Modifier
                                .clickable(onClick = onUnlockClick)
                                .testTag("locked_streak_pill")
                        } else {
                            Modifier
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                if (isLocked) Icons.Rounded.Lock else Icons.Rounded.LocalFireDepartment,
                                contentDescription = if (isLocked) "Streak locked" else "Streak",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (isLocked) "Locked" else "${profile?.streakCount ?: 0}d",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                    IconButton(
                        onClick = onOpenProfile,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surface)
                            .testTag("profile_button")
                    ) {
                        Icon(Icons.Rounded.Person, contentDescription = "Profile & Settings")
                    }
                }
            }
        }

        // Live 2027 Countdown Timer Card (ALWAYS unlocked & sharp)
        item {
            CountdownHeroCard(
                countdown = countdown,
                isLocked = isLocked,
                onAskAi = if (isLocked) onUnlockClick else onOpenAiCoach
            )
        }

        // Subtle unlock prompt banner right below the timer when unpaid
        if (isLocked) {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color(0xFF211420),
                    border = BorderStroke(1.dp, AuraRoseBright.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onUnlockClick)
                        .testTag("dashboard_unlock_banner")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = AuraRoseBright.copy(alpha = 0.2f),
                                modifier = Modifier.size(36.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Rounded.Lock,
                                        contentDescription = null,
                                        tint = AuraRoseBright,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Column {
                                Text(
                                    "All other features are locked",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = AuraDarkInk
                                )
                                Text(
                                    "Pay $priceLabel once to unlock AI Coach, meters & vision boards",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AuraDarkInk.copy(alpha = 0.72f)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = CircleShape,
                            color = AuraRoseBright
                        ) {
                            Text(
                                text = "Unlock",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color(0xFF280513),
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }

        // Consistency Data Analytics Card (7-day bars + 28-day heatmap)
        item {
            LockedFeatureSection(
                locked = isLocked,
                title = "Consistency Analytics",
                subtitle = "Unlock 7-day charts & 28-day heatmap",
                shape = RoundedCornerShape(24.dp),
                testTag = "locked_consistency_card",
                onUnlockClick = onUnlockClick
            ) {
                ConsistencyCard(
                    weeklyRates = weeklyRates,
                    consistencyPct = consistencyPct,
                    streak = profile?.streakCount ?: 0L,
                    longestStreak = profile?.longestStreak ?: 0L,
                    habits = habits,
                    last28 = last28
                )
            }
        }

        // Goal Tracking Meters Section
        if (isLocked) {
            item {
                LockedFeatureSection(
                    locked = true,
                    title = "2027 Goal Meters",
                    subtitle = "Unlock goal tracking & progress logs",
                    shape = RoundedCornerShape(24.dp),
                    testTag = "locked_goals_section",
                    onUnlockClick = onUnlockClick
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("2027 Goal Meters", style = MaterialTheme.typography.titleLarge)
                                Text(
                                    "${goals.size} active goals tracked",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (goals.isEmpty()) {
                            GoalMeterCard(
                                goal = Goal2027(
                                    id = "preview_goal_1",
                                    title = "Build 2027 savings fund",
                                    category = GoalCategory.WEALTH.name,
                                    targetValue = 10000.0,
                                    currentValue = 3200.0,
                                    unit = "USD"
                                ),
                                onLogClick = {},
                                onDeleteClick = {}
                            )
                        } else {
                            goals.take(2).forEach { goal ->
                                GoalMeterCard(goal = goal, onLogClick = {}, onDeleteClick = {})
                            }
                        }
                    }
                }
            }
        } else {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("2027 Goal Meters", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "${goals.size} active goals tracked",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TextButton(
                        onClick = { showAddGoalDialog = true },
                        modifier = Modifier.testTag("add_goal_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add Goal")
                    }
                }
            }

            if (goals.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "No 2027 goals yet. Tap + Add Goal to create your first tracking meter.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(20.dp)
                        )
                    }
                }
            } else {
                items(goals, key = { it.id }) { goal ->
                    GoalMeterCard(
                        goal = goal,
                        onLogClick = { progressGoalTarget = goal },
                        onDeleteClick = { onDeleteGoal(goal.id) }
                    )
                }
            }
        }

        // Daily Check-In Section
        if (isLocked) {
            item {
                LockedFeatureSection(
                    locked = true,
                    title = "Daily Check-In & Habits",
                    subtitle = "Unlock daily ticks & streaks",
                    shape = RoundedCornerShape(24.dp),
                    testTag = "locked_habits_section",
                    onUnlockClick = onUnlockClick
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Column {
                            Text("Daily Check-In", style = MaterialTheme.typography.titleLarge)
                            Text(
                                "Tick what you finished today to keep your streak",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (habits.isEmpty()) {
                            HabitCheckCard(
                                habit = HabitItem(
                                    id = "preview_habit_1",
                                    title = "45 min gym + 10k steps",
                                    timeOfDay = HabitTimeOfDay.MORNING.name,
                                    streak = 4
                                ),
                                doneToday = true,
                                onToggle = {},
                                onDelete = {}
                            )
                            HabitCheckCard(
                                habit = HabitItem(
                                    id = "preview_habit_2",
                                    title = "Deep focus block for top goal",
                                    timeOfDay = HabitTimeOfDay.AFTERNOON.name,
                                    streak = 2
                                ),
                                doneToday = false,
                                onToggle = {},
                                onDelete = {}
                            )
                        } else {
                            habits.take(3).forEach { habit ->
                                HabitCheckCard(
                                    habit = habit,
                                    doneToday = today in habit.completedDates,
                                    onToggle = {},
                                    onDelete = {}
                                )
                            }
                        }
                    }
                }
            }
        } else {
            item {
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Daily Check-In", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "Tick what you finished today to keep your streak",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TextButton(
                        onClick = { showAddHabitDialog = true },
                        modifier = Modifier.testTag("add_habit_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add")
                    }
                }
            }

            if (habits.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Add your first daily habit or generate an AI Daily Game Plan.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(20.dp)
                        )
                    }
                }
            } else {
                items(habits, key = { it.id }) { habit ->
                    HabitCheckCard(
                        habit = habit,
                        doneToday = today in habit.completedDates,
                        onToggle = { onToggleHabit(habit) },
                        onDelete = { onDeleteHabit(habit.id) }
                    )
                }
            }
        }

        // Public compliance & trust footer
        item {
            Spacer(modifier = Modifier.height(8.dp))
            PublicComplianceFooter(onOpenPage = onOpenCompliance)
        }
    }

    if (showAddGoalDialog) {
        AddGoalDialog(
            onDismiss = { showAddGoalDialog = false },
            onSave = { title, cat, target, current, unit, notes ->
                onAddGoal(title, cat, target, current, unit, notes)
                showAddGoalDialog = false
            }
        )
    }

    if (showAddHabitDialog) {
        AddHabitDialog(
            goals = goals,
            onDismiss = { showAddHabitDialog = false },
            onSave = { title, goalId, goalTitle, time ->
                onAddHabit(title, goalId, goalTitle, time)
                showAddHabitDialog = false
            }
        )
    }

    val editingGoal = progressGoalTarget
    if (editingGoal != null) {
        UpdateGoalMeterDialog(
            goal = editingGoal,
            onDismiss = { progressGoalTarget = null },
            onSave = { newVal ->
                onUpdateGoalProgress(editingGoal, newVal)
                progressGoalTarget = null
            }
        )
    }
}

@Composable
private fun CountdownHeroCard(
    countdown: CountdownParts,
    isLocked: Boolean,
    onAskAi: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = Color(0xFF1A141C),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xFF2B1826), Color(0xFF1A141C), Color(0xFF1E1A2E))
                    )
                )
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        Icons.Rounded.Timer,
                        contentDescription = null,
                        tint = Color(0xFFFF8AB1),
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "COUNTDOWN TO END OF 2027",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFFFC2D6)
                    )
                }
                Text(
                    text = "${(countdown.percentRemaining * 100).toInt()}% left",
                    style = MaterialTheme.typography.labelSmall,
                    color = AuraGold
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                CountdownUnit(value = countdown.days.toString(), label = "DAYS")
                CountdownUnit(value = countdown.hours.toString().padStart(2, '0'), label = "HRS")
                CountdownUnit(value = countdown.minutes.toString().padStart(2, '0'), label = "MIN")
                CountdownUnit(value = countdown.seconds.toString().padStart(2, '0'), label = "SEC")
            }

            LinearProgressIndicator(
                progress = { countdown.percentRemaining },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape),
                color = Color(0xFFFF75A0),
                trackColor = Color.White.copy(alpha = 0.14f)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = countdown.label,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.78f),
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = CircleShape,
                    color = Color(0xFFFF75A0),
                    modifier = Modifier
                        .clickable(onClick = onAskAi)
                        .testTag("hero_ask_ai_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            if (isLocked) Icons.Rounded.Lock else Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = Color(0xFF280513),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (isLocked) "Unlock AI Plan" else "Today's Plan",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color(0xFF280513)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CountdownUnit(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.displayMedium.copy(
                fontFamily = JetBrainsMonoFamily,
                fontSize = 32.sp,
                color = Color.White
            )
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.58f)
        )
    }
}

@Composable
private fun ConsistencyCard(
    weeklyRates: List<Float>,
    consistencyPct: Int,
    streak: Long,
    longestStreak: Long,
    habits: List<HabitItem>,
    last28: List<String>
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val secondaryColor = MaterialTheme.colorScheme.tertiary

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Consistency", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "7-day completion rate & 28-day heatmap",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = "$consistencyPct%",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontFamily = JetBrainsMonoFamily,
                        color = primaryColor
                    )
                )
            }

            // 7-day bar chart via Compose Canvas
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                weeklyRates.forEachIndexed { idx, rate ->
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom
                    ) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(68.dp)
                        ) {
                            val radius = CornerRadius(12f, 12f)
                            drawRoundRect(
                                color = trackColor,
                                topLeft = Offset.Zero,
                                size = size,
                                cornerRadius = radius
                            )
                            val h = (size.height * rate.coerceIn(0f, 1f)).coerceAtLeast(if (rate > 0f) 10f else 0f)
                            if (h > 0f) {
                                drawRoundRect(
                                    color = if (rate >= 0.8f) secondaryColor else primaryColor,
                                    topLeft = Offset(0f, size.height - h),
                                    size = Size(size.width, h),
                                    cornerRadius = radius
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = DateUtils.shortDayLabel(6 - idx),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // 28-day mini heatmap
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                last28.chunked(7).forEach { week ->
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        week.forEach { iso ->
                            val ratio = if (habits.isEmpty()) 0f
                            else habits.count { iso in it.completedDates }.toFloat() / habits.size
                            val tileColor = when {
                                ratio >= 0.9f -> secondaryColor
                                ratio >= 0.5f -> primaryColor
                                ratio > 0f -> primaryColor.copy(alpha = 0.45f)
                                else -> trackColor
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(tileColor)
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "Current Streak: ${streak}d",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    "Best Streak: ${longestStreak}d",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun GoalMeterCard(
    goal: Goal2027,
    onLogClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = goal.categoryEnum.label.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(goal.title, style = MaterialTheme.typography.titleMedium)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier
                            .clickable(onClick = onLogClick)
                            .testTag("goal_log_button")
                    ) {
                        Text(
                            text = "+ Log",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                    IconButton(onClick = onDeleteClick) {
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete goal",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            LinearProgressIndicator(
                progress = { goal.progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(CircleShape),
                color = if (goal.progress >= 1f) AuraMatcha else MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${DateUtils.formatCompactNumber(goal.currentValue)} / ${DateUtils.formatCompactNumber(goal.targetValue)} ${goal.unit}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${(goal.progress * 100).toInt()}%",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = if (goal.progress >= 1f) AuraMatcha else MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun HabitCheckCard(
    habit: HabitItem,
    doneToday: Boolean,
    onToggle: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (doneToday) MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f) else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (doneToday) MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle)
            .testTag("habit_item_card")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(
                        if (doneToday) MaterialTheme.colorScheme.tertiary
                        else MaterialTheme.colorScheme.surfaceVariant
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (doneToday) {
                    Icon(
                        Icons.Rounded.Check,
                        contentDescription = "Done",
                        tint = MaterialTheme.colorScheme.onTertiary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = habit.title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        textDecoration = if (doneToday) TextDecoration.LineThrough else TextDecoration.None
                    )
                )
                val meta = buildString {
                    append(habit.timeEnum.label)
                    if (habit.streak > 0) append(" • ${habit.streak}d streak")
                    if (habit.aiSuggested) append(" • AI pick")
                }
                Text(
                    text = meta,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    Icons.Rounded.DeleteOutline,
                    contentDescription = "Delete habit",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddGoalDialog(
    onDismiss: () -> Unit,
    onSave: (String, GoalCategory, Double, Double, String, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var target by remember { mutableStateOf("100") }
    var current by remember { mutableStateOf("0") }
    var unit by remember { mutableStateOf("steps") }
    var notes by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(GoalCategory.FITNESS) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New 2027 Goal") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Goal title") },
                    placeholder = { Text("e.g., Earn $15,000") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    GoalCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = {
                                category = cat
                                unit = cat.defaultUnit
                            },
                            label = { Text(cat.label) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = current,
                        onValueChange = { current = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("Current") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = target,
                        onValueChange = { target = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("Target") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = unit,
                    onValueChange = { unit = it.take(24) },
                    label = { Text("Unit (USD, workouts, days...)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it.take(300) },
                    label = { Text("Why this matters (optional)") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val t = title.trim()
                    if (t.isNotEmpty()) {
                        onSave(
                            t,
                            category,
                            target.toDoubleOrNull()?.coerceAtLeast(1.0) ?: 100.0,
                            current.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
                            unit.ifBlank { category.defaultUnit },
                            notes
                        )
                    }
                }
            ) {
                Text("Save Goal")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun UpdateGoalMeterDialog(
    goal: Goal2027,
    onDismiss: () -> Unit,
    onSave: (Double) -> Unit
) {
    var valueText by remember { mutableStateOf(DateUtils.formatCompactNumber(goal.currentValue)) }
    val step = remember(goal) {
        when {
            goal.targetValue >= 10000 -> 500.0
            goal.targetValue >= 1000 -> 100.0
            goal.targetValue >= 100 -> 5.0
            else -> 1.0
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Update Progress") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "${goal.title} • Target ${DateUtils.formatCompactNumber(goal.targetValue)} ${goal.unit}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = valueText,
                    onValueChange = { valueText = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text("New value (${goal.unit})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = false,
                        onClick = {
                            val v = (valueText.toDoubleOrNull() ?: goal.currentValue) + step
                            valueText = if (v % 1.0 == 0.0) v.toLong().toString() else v.toString()
                        },
                        label = { Text("+${step.toInt()}") }
                    )
                    FilterChip(
                        selected = false,
                        onClick = {
                            val v = (valueText.toDoubleOrNull() ?: goal.currentValue) + (step * 2)
                            valueText = if (v % 1.0 == 0.0) v.toLong().toString() else v.toString()
                        },
                        label = { Text("+${(step * 2).toInt()}") }
                    )
                    FilterChip(
                        selected = false,
                        onClick = {
                            valueText = if (goal.targetValue % 1.0 == 0.0) goal.targetValue.toLong().toString() else goal.targetValue.toString()
                        },
                        label = { Text("100%") }
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val v = valueText.toDoubleOrNull() ?: goal.currentValue
                    onSave(v)
                }
            ) {
                Text("Update Meter")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddHabitDialog(
    goals: List<Goal2027>,
    onDismiss: () -> Unit,
    onSave: (String, String, String, HabitTimeOfDay) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var timeOfDay by remember { mutableStateOf(HabitTimeOfDay.MORNING) }
    var selectedGoal by remember { mutableStateOf(goals.firstOrNull()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Daily Habit") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Habit title") },
                    placeholder = { Text("e.g., 10k steps + 3L water") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Best time", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    HabitTimeOfDay.entries.forEach { slot ->
                        FilterChip(
                            selected = timeOfDay == slot,
                            onClick = { timeOfDay = slot },
                            label = { Text(slot.label) }
                        )
                    }
                }
                if (goals.isNotEmpty()) {
                    Text("Link to goal", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        goals.take(4).forEach { g ->
                            FilterChip(
                                selected = selectedGoal?.id == g.id,
                                onClick = { selectedGoal = g },
                                label = { Text(g.title.take(18)) }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val t = title.trim()
                    if (t.isNotEmpty()) {
                        onSave(t, selectedGoal?.id.orEmpty(), selectedGoal?.title.orEmpty(), timeOfDay)
                    }
                }
            ) {
                Text("Save Habit")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
