package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Goal2027
import com.example.data.GoalCategory
import com.example.data.HabitItem
import com.example.data.HabitTimeOfDay

private data class GoalPreset(
    val id: String,
    val title: String,
    val category: GoalCategory,
    val target: Double,
    val unit: String,
    val habitTitle: String,
    val timeOfDay: HabitTimeOfDay
)

private val QUIZ_GOAL_PRESETS = listOf(
    GoalPreset("gym", "Gym & Glow Up", GoalCategory.FITNESS, 180.0, "workouts", "45m workout or lift", HabitTimeOfDay.MORNING),
    GoalPreset("money", "Earn $10,000+", GoalCategory.WEALTH, 10000.0, "USD", "60m income skill sprint", HabitTimeOfDay.AFTERNOON),
    GoalPreset("career", "Become Top 1% in Craft", GoalCategory.CAREER, 12.0, "milestones", "Deep work block (90m)", HabitTimeOfDay.MORNING),
    GoalPreset("content", "Build Audience / Brand", GoalCategory.CREATIVE, 100.0, "posts", "Draft or film 1 idea", HabitTimeOfDay.AFTERNOON),
    GoalPreset("travel", "Solo Dream Trip", GoalCategory.TRAVEL, 3.0, "trips", "Save & plan trip step", HabitTimeOfDay.EVENING),
    GoalPreset("discipline", "Unbreakable Discipline", GoalCategory.MINDSET, 365.0, "days", "10m journal & 3L water", HabitTimeOfDay.EVENING),
)

private val COUNTRIES = listOf(
    "India", "United States", "United Kingdom", "Canada", "Australia",
    "UAE", "Singapore", "Germany", "Japan", "Other"
)

private val ERA_VIBES = listOf(
    "Soft Discipline" to "Calm mornings, matcha, gym & quiet execution",
    "Main Character" to "Bold moves, travel, confidence & big energy",
    "Locked In Builder" to "Revenue targets, deep work & zero excuses",
    "Rich Manifestation" to "Abundance mindset, luxury vision & consistency"
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun OnboardingQuizScreen(
    initialName: String,
    initialEmail: String,
    isSaving: Boolean,
    onSubmitQuiz: (
        name: String,
        phone: String,
        email: String,
        country: String,
        vibe: String,
        goals: List<Goal2027>,
        starterHabits: List<HabitItem>,
        onError: (String) -> Unit
    ) -> Unit,
    onOpenCompliance: (CompliancePage) -> Unit = {}
) {
    var step by remember { mutableIntStateOf(0) }
    var name by remember { mutableStateOf(initialName) }
    var phone by remember { mutableStateOf("") }
    var email by remember { mutableStateOf(initialEmail) }
    var country by remember { mutableStateOf("India") }
    var countryExpanded by remember { mutableStateOf(false) }

    val selectedIds = remember { mutableStateListOf("gym", "money", "discipline") }
    val customGoals = remember { mutableStateListOf<GoalPreset>() }
    var customTitle by remember { mutableStateOf("") }
    var customTarget by remember { mutableStateOf("50") }
    var customUnit by remember { mutableStateOf("reps") }
    var customCategory by remember { mutableStateOf(GoalCategory.CAREER) }

    var selectedVibe by remember { mutableStateOf(ERA_VIBES.first().first) }
    var validationError by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .padding(horizontal = 22.dp, vertical = 16.dp)
        ) {
            // Top step indicator
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (step > 0) {
                    IconButton(
                        onClick = { step -= 1; validationError = null },
                        modifier = Modifier.testTag("quiz_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                } else {
                    Spacer(modifier = Modifier.size(48.dp))
                }
                Text(
                    text = "STEP ${step + 1} OF 3",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.size(48.dp))
            }

            LinearProgressIndicator(
                progress = { (step + 1) / 3f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )

            Spacer(modifier = Modifier.height(22.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
            ) {
                AnimatedContent(
                    targetState = step,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "quiz_step"
                ) { currentStep ->
                    when (currentStep) {
                        0 -> Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Text(
                                text = "First, who's locking in?",
                                style = MaterialTheme.typography.displayMedium
                            )
                            Text(
                                text = "We personalize your AI coach, countdown era, and Cashfree checkout receipt.",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(4.dp))

                            OutlinedTextField(
                                value = name,
                                onValueChange = { name = it; validationError = null },
                                label = { Text("Your Name") },
                                placeholder = { Text("e.g., Aria Sharma") },
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("quiz_name_input")
                            )

                            OutlinedTextField(
                                value = phone,
                                onValueChange = { phone = it.filter { ch -> ch.isDigit() || ch == '+' || ch == ' ' }.take(20); validationError = null },
                                label = { Text("Phone Number") },
                                placeholder = { Text("+91 98765 43210") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("quiz_phone_input")
                            )

                            OutlinedTextField(
                                value = email,
                                onValueChange = { email = it; validationError = null },
                                label = { Text("Email Address") },
                                placeholder = { Text("you@gmail.com") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("quiz_email_input")
                            )

                            ExposedDropdownMenuBox(
                                expanded = countryExpanded,
                                onExpandedChange = { countryExpanded = it }
                            ) {
                                OutlinedTextField(
                                    value = country,
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("Country") },
                                    leadingIcon = { Icon(Icons.Rounded.Public, contentDescription = null) },
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = countryExpanded) },
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                        .fillMaxWidth()
                                        .testTag("quiz_country_dropdown")
                                )
                                ExposedDropdownMenu(
                                    expanded = countryExpanded,
                                    onDismissRequest = { countryExpanded = false }
                                ) {
                                    COUNTRIES.forEach { option ->
                                        DropdownMenuItem(
                                            text = { Text(option) },
                                            onClick = {
                                                country = option
                                                countryExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        1 -> Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Text(
                                text = "What are we achieving in 2027?",
                                style = MaterialTheme.typography.displayMedium
                            )
                            Text(
                                text = "Pick the goals you want tracked via meters & coached daily by AI.",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            QUIZ_GOAL_PRESETS.forEach { preset ->
                                val selected = preset.id in selectedIds
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            if (selected) selectedIds.remove(preset.id)
                                            else selectedIds.add(preset.id)
                                            validationError = null
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(16.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(preset.title, style = MaterialTheme.typography.titleMedium)
                                            Text(
                                                "${preset.category.label} • Target: ${preset.target.toInt()} ${preset.unit}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (selected) MaterialTheme.colorScheme.primary
                                                    else MaterialTheme.colorScheme.surfaceVariant
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (selected) {
                                                Icon(
                                                    Icons.Rounded.Check,
                                                    contentDescription = "Selected",
                                                    tint = MaterialTheme.colorScheme.onPrimary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // Custom goal chips added by user
                            if (customGoals.isNotEmpty()) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    customGoals.forEach { cg ->
                                        Surface(
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.secondaryContainer
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 4.dp)
                                            ) {
                                                Text(
                                                    "${cg.title} (${cg.target.toInt()} ${cg.unit})",
                                                    style = MaterialTheme.typography.labelMedium
                                                )
                                                IconButton(
                                                    onClick = { customGoals.remove(cg) }
                                                ) {
                                                    Icon(
                                                        Icons.Rounded.Close,
                                                        contentDescription = "Remove custom goal",
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Add custom goal card
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text("Add a custom 2027 goal", style = MaterialTheme.typography.labelLarge)
                                    OutlinedTextField(
                                        value = customTitle,
                                        onValueChange = { customTitle = it },
                                        placeholder = { Text("e.g., Save $25k, Become a designer") },
                                        singleLine = true,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedTextField(
                                            value = customTarget,
                                            onValueChange = { customTarget = it.filter { c -> c.isDigit() || c == '.' } },
                                            label = { Text("Target") },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            singleLine = true,
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier.weight(1f)
                                        )
                                        OutlinedTextField(
                                            value = customUnit,
                                            onValueChange = { customUnit = it.take(20) },
                                            label = { Text("Unit") },
                                            singleLine = true,
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        listOf(GoalCategory.WEALTH, GoalCategory.FITNESS, GoalCategory.CAREER, GoalCategory.TRAVEL).forEach { cat ->
                                            FilterChip(
                                                selected = customCategory == cat,
                                                onClick = { customCategory = cat },
                                                label = { Text(cat.label) }
                                            )
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            val clean = customTitle.trim()
                                            val targetVal = customTarget.toDoubleOrNull()?.coerceAtLeast(1.0) ?: 10.0
                                            if (clean.isNotEmpty()) {
                                                customGoals.add(
                                                    GoalPreset(
                                                        id = "custom_${System.nanoTime()}",
                                                        title = clean,
                                                        category = customCategory,
                                                        target = targetVal,
                                                        unit = customUnit.ifBlank { customCategory.defaultUnit },
                                                        habitTitle = "Daily step: ${clean.take(28)}",
                                                        timeOfDay = HabitTimeOfDay.ANYTIME
                                                    )
                                                )
                                                customTitle = ""
                                                validationError = null
                                            }
                                        },
                                        shape = CircleShape,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Add Goal")
                                    }
                                }
                            }
                        }

                        else -> Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Text(
                                text = "Choose your 2027 energy",
                                style = MaterialTheme.typography.displayMedium
                            )
                            Text(
                                text = "Your AI coach mirrors this tone whenever it plans your day.",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            ERA_VIBES.forEach { (title, desc) ->
                                val selected = selectedVibe == title
                                Surface(
                                    shape = RoundedCornerShape(22.dp),
                                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { selectedVibe = title }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(18.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.AutoAwesome,
                                            contentDescription = null,
                                            tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(title, style = MaterialTheme.typography.titleMedium)
                                            Text(
                                                desc,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        if (selected) {
                                            Icon(
                                                Icons.Rounded.Check,
                                                contentDescription = "Selected",
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            // Blueprint summary card
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                val totalGoals = selectedIds.size + customGoals.size
                                Column(
                                    modifier = Modifier.padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        "READY TO LOCK IN, ${name.ifBlank { "FRIEND" }.uppercase()}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                    Text(
                                        "$totalGoals trackable 2027 goals • $totalGoals starter daily habits • $selectedVibe mode",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        "Next: Activate your one-time ${AuraLegalInfo.PRICE_DISPLAY} lifetime pass via Cashfree.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(20.dp))
                PublicComplianceFooter(onOpenPage = onOpenCompliance)
                Spacer(modifier = Modifier.height(16.dp))
            }

            if (validationError != null) {
                Text(
                    text = validationError.orEmpty(),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }

            Button(
                onClick = {
                    when (step) {
                        0 -> {
                            when {
                                name.trim().isEmpty() -> validationError = "Please enter your name."
                                phone.filter { it.isDigit() }.length < 7 -> validationError = "Please enter a valid phone number."
                                !email.contains("@") -> validationError = "Please enter a valid email address."
                                else -> {
                                    validationError = null
                                    step = 1
                                }
                            }
                        }
                        1 -> {
                            if (selectedIds.isEmpty() && customGoals.isEmpty()) {
                                validationError = "Pick at least one 2027 goal to track."
                            } else {
                                validationError = null
                                step = 2
                            }
                        }
                        else -> {
                            val chosen = QUIZ_GOAL_PRESETS.filter { it.id in selectedIds } + customGoals
                            val goalModels = chosen.map { p ->
                                Goal2027(
                                    title = p.title,
                                    category = p.category.name,
                                    targetValue = p.target,
                                    currentValue = 0.0,
                                    unit = p.unit
                                )
                            }
                            val starterHabits = chosen.map { p ->
                                HabitItem(
                                    title = p.habitTitle,
                                    goalTitle = p.title,
                                    timeOfDay = p.timeOfDay.name,
                                    aiSuggested = false
                                )
                            }
                            onSubmitQuiz(
                                name.trim(),
                                phone.trim(),
                                email.trim(),
                                country,
                                selectedVibe,
                                goalModels,
                                starterHabits
                            ) { msg ->
                                validationError = msg
                            }
                        }
                    }
                },
                enabled = !isSaving,
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .testTag("quiz_continue_button")
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("Building your 2027 blueprint...")
                } else {
                    Text(
                        text = if (step < 2) "Next" else "Lock In My 2027 Plan",
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 16.sp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}
