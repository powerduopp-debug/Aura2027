package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.AuraDarkCanvas
import com.example.ui.theme.AuraDarkInk
import com.example.ui.theme.AuraDarkMuted
import com.example.ui.theme.AuraDarkOutline
import com.example.ui.theme.AuraDarkSurface
import com.example.ui.theme.AuraRoseBright
import com.example.ui.theme.JetBrainsMonoFamily

object AuraLegalInfo {
    const val APP_NAME = "Aura 2027"
    const val LEGAL_NAME = "Edgy"
    const val SUPPORT_EMAIL = "info.orabotanical@gmail.com"
    const val SUPPORT_PHONE = "8282023338"
    const val BUSINESS_ADDRESS = "229 Netaji Colony, Kolkata, West Bengal, India"
    const val SUPPORT_HOURS = "Monday to Friday, 10:00 AM–6:00 PM IST"
    const val PRICE_AMOUNT = 4.99
    const val PRICE_CURRENCY = "USD"
    const val PRICE_DISPLAY = "$4.99 USD"
    const val EFFECTIVE_DATE = "December 26, 2026"
}

enum class CompliancePage(
    val shortLabel: String,
    val title: String,
    val testTag: String
) {
    ABOUT("About Us", "About Us", "footer_link_about"),
    CONTACT("Contact Us", "Contact Us", "footer_link_contact"),
    PRICING("Pricing", "Pricing", "footer_link_pricing"),
    TERMS("Terms & Conditions", "Terms & Conditions", "footer_link_terms"),
    PRIVACY("Privacy Policy", "Privacy Policy", "footer_link_privacy"),
    REFUND("Refund & Cancellation", "Refund & Cancellation Policy", "footer_link_refund"),
    DELIVERY("Delivery Policy", "Delivery Policy (Digital Service)", "footer_link_delivery")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PublicComplianceFooter(
    onOpenPage: (CompliancePage) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = AuraDarkSurface,
        border = BorderStroke(1.dp, AuraDarkOutline),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.VerifiedUser,
                    contentDescription = null,
                    tint = AuraRoseBright,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "AURA 2027 • POLICIES & SUPPORT",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = AuraRoseBright
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                CompliancePage.entries.forEach { page ->
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.06f),
                        border = BorderStroke(1.dp, AuraDarkOutline),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable { onOpenPage(page) }
                            .testTag(page.testTag)
                    ) {
                        Text(
                            text = page.shortLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = AuraDarkInk,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                        )
                    }
                }
            }

            HorizontalDivider(color = AuraDarkOutline.copy(alpha = 0.7f))

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = "Operated by ${AuraLegalInfo.LEGAL_NAME}",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = AuraDarkInk,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = AuraLegalInfo.BUSINESS_ADDRESS,
                    style = MaterialTheme.typography.labelSmall,
                    color = AuraDarkMuted,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "${AuraLegalInfo.SUPPORT_EMAIL} • ${AuraLegalInfo.SUPPORT_PHONE}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                    color = AuraDarkMuted,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "© 2026 ${AuraLegalInfo.LEGAL_NAME} • One-time digital access ${AuraLegalInfo.PRICE_DISPLAY}",
                    style = MaterialTheme.typography.labelSmall,
                    color = AuraDarkMuted.copy(alpha = 0.75f),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
fun CompliancePageDialog(
    page: CompliancePage,
    onSelectPage: (CompliancePage) -> Unit,
    onClose: () -> Unit
) {
    val scrollState = rememberScrollState()
    val context = LocalContext.current

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = false
        )
    ) {
        BackHandler(onBack = onClose)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF1A121C), AuraDarkCanvas, Color(0xFF100C12))
                    )
                )
                .windowInsetsPadding(WindowInsets.safeDrawing),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp)
            ) {
                // Sticky Header Bar
                Surface(
                    color = AuraDarkSurface,
                    border = BorderStroke(1.dp, AuraDarkOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = onClose,
                                modifier = Modifier.testTag("compliance_back_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "Back",
                                    tint = AuraDarkInk
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "AURA 2027 • LEGAL & TRUST",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                    color = AuraRoseBright
                                )
                                Text(
                                    text = page.title,
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    color = AuraDarkInk
                                )
                            }
                        }

                        // Horizontal switcher across all 7 compliance pages
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(start = 14.dp, end = 14.dp, bottom = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CompliancePage.entries.forEach { entry ->
                                val selected = entry == page
                                FilterChip(
                                    selected = selected,
                                    onClick = { onSelectPage(entry) },
                                    label = {
                                        Text(
                                            text = entry.shortLabel,
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = AuraRoseBright.copy(alpha = 0.24f),
                                        selectedLabelColor = AuraDarkInk,
                                        labelColor = AuraDarkMuted
                                    )
                                )
                            }
                        }
                    }
                }

                // Scrollable Body
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(scrollState)
                        .padding(horizontal = 18.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    when (page) {
                        CompliancePage.ABOUT -> AboutUsContent()
                        CompliancePage.CONTACT -> ContactUsContent(context = context)
                        CompliancePage.PRICING -> PricingContent()
                        CompliancePage.TERMS -> TermsContent()
                        CompliancePage.PRIVACY -> PrivacyContent()
                        CompliancePage.REFUND -> RefundContent()
                        CompliancePage.DELIVERY -> DeliveryContent()
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    PublicComplianceFooter(
                        onOpenPage = onSelectPage
                    )

                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }
}

@Composable
private fun PolicyCard(
    heading: String,
    body: String,
    accent: Boolean = false
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = AuraDarkSurface,
        border = BorderStroke(
            1.dp,
            if (accent) AuraRoseBright.copy(alpha = 0.55f) else AuraDarkOutline
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = heading,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = if (accent) AuraRoseBright else AuraDarkInk
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                color = AuraDarkInk.copy(alpha = 0.86f)
            )
        }
    }
}

@Composable
private fun AboutUsContent() {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color(0xFF211420),
        border = BorderStroke(1.dp, AuraRoseBright.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = AuraRoseBright)
                Text(
                    text = "WHO WE ARE",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                    color = AuraRoseBright
                )
            }
            Text(
                text = "${AuraLegalInfo.APP_NAME} helps ambitious builders turn 2027 goals into daily execution.",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = AuraDarkInk
            )
            Text(
                text = "${AuraLegalInfo.APP_NAME} is a digital 2027 vision board and goal-tracking app operated by ${AuraLegalInfo.LEGAL_NAME} (${AuraLegalInfo.BUSINESS_ADDRESS}).",
                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                color = AuraDarkMuted
            )
        }
    }

    PolicyCard(
        heading = "What Aura 2027 Includes",
        body = "• Personalized onboarding quiz capturing your profile details, 2027 goals, and preferred coaching energy.\n" +
            "• Daily AI goal guidance that reads your goals, streak, and remaining time in 2027 to suggest actionable daily steps.\n" +
            "• Daily task and habit check-ins with streak tracking and visual consistency charts (7-day bars and 28-day heatmap).\n" +
            "• Goal progress tracking meters so you can log measurable progress toward fitness, wealth, career, mindset, travel, or creative targets.\n" +
            "• Custom Pinterest-style Vision Board Studio using optional photos uploaded from your device, exportable to your gallery or phone wallpaper.\n" +
            "• A synced 2027 Bucket List and a live countdown timer showing exact time remaining until the end of 2027."
    )

    PolicyCard(
        heading = "Operator Information",
        body = "Legal Operator Name: ${AuraLegalInfo.LEGAL_NAME}\n" +
            "Product Name: ${AuraLegalInfo.APP_NAME} (Digital Software Application)\n" +
            "Operating Address: ${AuraLegalInfo.BUSINESS_ADDRESS}\n" +
            "Support Email: ${AuraLegalInfo.SUPPORT_EMAIL}\n" +
            "Support Phone: ${AuraLegalInfo.SUPPORT_PHONE}\n" +
            "Support Hours: ${AuraLegalInfo.SUPPORT_HOURS}",
        accent = true
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ContactUsContent(context: Context) {
    var senderName by remember { mutableStateOf("") }
    var senderEmail by remember { mutableStateOf("") }
    var selectedTopic by remember { mutableStateOf("Payment & Unlock") }
    var message by remember { mutableStateOf("") }
    var formError by remember { mutableStateOf<String?>(null) }
    var statusNotice by remember { mutableStateOf<String?>(null) }

    val topics = listOf("Payment & Unlock", "Account & Data", "Refund Request", "General Question")

    PolicyCard(
        heading = "Operator & Support Details",
        body = "Reach ${AuraLegalInfo.LEGAL_NAME} directly using any verified support channel below for questions regarding ${AuraLegalInfo.APP_NAME}, billing, technical help, refunds, or data requests.",
        accent = true
    )

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ContactInfoRow(
            icon = Icons.Rounded.VerifiedUser,
            label = "Legal Operator",
            value = AuraLegalInfo.LEGAL_NAME,
            onClick = null
        )
        ContactInfoRow(
            icon = Icons.Rounded.Email,
            label = "Support Email",
            value = AuraLegalInfo.SUPPORT_EMAIL,
            onClick = {
                val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${AuraLegalInfo.SUPPORT_EMAIL}"))
                runCatching { context.startActivity(intent) }
            }
        )
        ContactInfoRow(
            icon = Icons.Rounded.Phone,
            label = "Support Phone",
            value = AuraLegalInfo.SUPPORT_PHONE,
            onClick = {
                val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${AuraLegalInfo.SUPPORT_PHONE}"))
                runCatching { context.startActivity(intent) }
            }
        )
        ContactInfoRow(
            icon = Icons.Rounded.LocationOn,
            label = "Operating Address",
            value = AuraLegalInfo.BUSINESS_ADDRESS,
            onClick = null
        )
        ContactInfoRow(
            icon = Icons.Rounded.Schedule,
            label = "Support Response Hours",
            value = AuraLegalInfo.SUPPORT_HOURS,
            onClick = null
        )
    }

    // Customer query form
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = AuraDarkSurface,
        border = BorderStroke(1.dp, AuraDarkOutline),
        modifier = Modifier.fillMaxWidth()
    ) {
        val textFieldColors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = AuraDarkInk,
            unfocusedTextColor = AuraDarkInk,
            focusedBorderColor = AuraRoseBright,
            unfocusedBorderColor = AuraDarkOutline,
            focusedLabelColor = AuraRoseBright,
            unfocusedLabelColor = AuraDarkMuted,
            cursorColor = AuraRoseBright
        )

        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Send a Support Query",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = AuraDarkInk
            )
            Text(
                text = "Fill out the form below to open a pre-addressed message to ${AuraLegalInfo.SUPPORT_EMAIL}.",
                style = MaterialTheme.typography.bodySmall,
                color = AuraDarkMuted
            )

            OutlinedTextField(
                value = senderName,
                onValueChange = { senderName = it; formError = null; statusNotice = null },
                label = { Text("Your Name") },
                singleLine = true,
                colors = textFieldColors,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("contact_name_input")
            )

            OutlinedTextField(
                value = senderEmail,
                onValueChange = { senderEmail = it; formError = null; statusNotice = null },
                label = { Text("Your Email Address") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                colors = textFieldColors,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("contact_email_input")
            )

            Text(
                text = "Topic",
                style = MaterialTheme.typography.labelMedium,
                color = AuraDarkMuted
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                topics.forEach { topic ->
                    FilterChip(
                        selected = selectedTopic == topic,
                        onClick = { selectedTopic = topic },
                        label = { Text(topic) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AuraRoseBright.copy(alpha = 0.24f),
                            selectedLabelColor = AuraDarkInk,
                            labelColor = AuraDarkMuted
                        )
                    )
                }
            }

            OutlinedTextField(
                value = message,
                onValueChange = { message = it; formError = null; statusNotice = null },
                label = { Text("Message (include Cashfree Order ID if applicable)") },
                minLines = 3,
                maxLines = 6,
                colors = textFieldColors,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("contact_message_input")
            )

            if (formError != null) {
                Text(
                    text = formError.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFFF9FB4)
                )
            }

            if (statusNotice != null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFF102B22),
                    border = BorderStroke(1.dp, Color(0xFF248462)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = Color(0xFF6EE7B7),
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = statusNotice.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = AuraDarkInk
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        clipboard.setPrimaryClip(ClipData.newPlainText("Support Email", AuraLegalInfo.SUPPORT_EMAIL))
                        statusNotice = "Copied ${AuraLegalInfo.SUPPORT_EMAIL} to clipboard."
                    },
                    shape = CircleShape,
                    border = BorderStroke(1.dp, AuraDarkOutline),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("contact_copy_email_button")
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = AuraDarkInk, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Copy Email", color = AuraDarkInk)
                }

                Button(
                    onClick = {
                        when {
                            senderName.isBlank() -> formError = "Please enter your name."
                            !senderEmail.contains("@") -> formError = "Please enter a valid email address."
                            message.trim().length < 8 -> formError = "Please share a short message describing your query."
                            else -> {
                                formError = null
                                val subject = Uri.encode("Aura 2027 Support: $selectedTopic")
                                val body = Uri.encode(
                                    "Name: ${senderName.trim()}\nEmail: ${senderEmail.trim()}\nTopic: $selectedTopic\n\n${message.trim()}"
                                )
                                val mailIntent = Intent(Intent.ACTION_SENDTO).apply {
                                    data = Uri.parse("mailto:${AuraLegalInfo.SUPPORT_EMAIL}?subject=$subject&body=$body")
                                }
                                val launched = runCatching { context.startActivity(mailIntent) }.isSuccess
                                statusNotice = if (launched) {
                                    "Opening your email app addressed to ${AuraLegalInfo.SUPPORT_EMAIL}."
                                } else {
                                    "No email app found on this device. Please email ${AuraLegalInfo.SUPPORT_EMAIL} or call ${AuraLegalInfo.SUPPORT_PHONE}."
                                }
                            }
                        }
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AuraRoseBright,
                        contentColor = Color(0xFF280513)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("contact_submit_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Send Query", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun ContactInfoRow(
    icon: ImageVector,
    label: String,
    value: String,
    onClick: (() -> Unit)?
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = AuraDarkSurface,
        border = BorderStroke(1.dp, AuraDarkOutline),
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = AuraRoseBright.copy(alpha = 0.16f),
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = AuraRoseBright, modifier = Modifier.size(19.dp))
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.labelSmall, color = AuraDarkMuted)
                Text(value, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium), color = AuraDarkInk)
            }
        }
    }
}

@Composable
private fun PricingContent() {
    Surface(
        shape = RoundedCornerShape(26.dp),
        color = Color(0xFF211420),
        border = BorderStroke(1.5.dp, AuraRoseBright.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "AURA 2027 LIFETIME DIGITAL PASS",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                color = AuraRoseBright
            )
            Text(
                text = AuraLegalInfo.PRICE_DISPLAY,
                style = MaterialTheme.typography.displayLarge.copy(
                    fontFamily = JetBrainsMonoFamily,
                    color = AuraDarkInk
                )
            )
            Text(
                text = "One-time payment • No recurring subscription • No auto-debits",
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = Color(0xFF6EE7B7)
            )
        }
    }

    PolicyCard(
        heading = "Checkout Amount & Currency",
        body = "The exact amount charged at Cashfree checkout is ${AuraLegalInfo.PRICE_DISPLAY} (order amount ${AuraLegalInfo.PRICE_AMOUNT}, currency ${AuraLegalInfo.PRICE_CURRENCY}). This price matches the exact order created in Cashfree Payments when you tap Pay.\n\n" +
            "There are no hidden fees, surprise renewals, or recurring auto-debits. Any applicable taxes required by law or foreign-currency conversion fees applied by your bank/card issuer (if paying from a non-USD account) are displayed prior to completing payment."
    )

    PolicyCard(
        heading = "Free vs. Paid Access",
        body = "• Free (Before Payment): Google Sign-In, onboarding quiz, and the live End-of-2027 countdown timer remain accessible.\n" +
            "• Unlocked (${AuraLegalInfo.PRICE_DISPLAY} One-Time): Full access to AI Daily Goal Coach, goal progress tracking meters, daily habit check-ins, streak & 28-day consistency analytics, custom Pinterest-style Vision Board Studio with wallpaper export, and synced 2027 Bucket List."
    )

    PolicyCard(
        heading = "Payment Processing",
        body = "All transactions are processed securely through Cashfree Payments. Operated by ${AuraLegalInfo.LEGAL_NAME}. For billing questions, contact ${AuraLegalInfo.SUPPORT_EMAIL} or ${AuraLegalInfo.SUPPORT_PHONE}."
    )
}

@Composable
private fun TermsContent() {
    PolicyCard(
        heading = "Effective Date & Operator",
        body = "Effective Date: ${AuraLegalInfo.EFFECTIVE_DATE}\n" +
            "These Terms & Conditions govern your access to and use of ${AuraLegalInfo.APP_NAME}, a digital vision board and goal-tracking application operated by ${AuraLegalInfo.LEGAL_NAME}, located at ${AuraLegalInfo.BUSINESS_ADDRESS}. By signing in, taking the onboarding quiz, or completing payment, you agree to these terms.",
        accent = true
    )

    PolicyCard(
        heading = "1. Digital Access License",
        body = "Upon verified one-time payment of ${AuraLegalInfo.PRICE_DISPLAY}, ${AuraLegalInfo.LEGAL_NAME} grants you a personal, non-exclusive, non-transferable license to access and use all unlocked features of ${AuraLegalInfo.APP_NAME} for your personal goal tracking and productivity."
    )

    PolicyCard(
        heading = "2. Account Accuracy & Acceptable Use",
        body = "You are responsible for providing accurate information (name, email, phone number, and country) during onboarding and keeping your Google account secure. You agree not to misuse the app, attempt unauthorized access, reverse-engineer payment flows, submit unlawful content to AI features, or interfere with service availability."
    )

    PolicyCard(
        heading = "3. User-Uploaded Photos & Content",
        body = "You retain ownership of the goals, habit logs, bucket list items, and optional photos you choose to upload into Vision Board Studio. You confirm you have the right to use any photos you select and that they do not infringe third-party rights or violate applicable law."
    )

    PolicyCard(
        heading = "4. Intellectual Property",
        body = "The ${AuraLegalInfo.APP_NAME} brand, interface design, collage templates, software code, and copy (excluding user-uploaded photos and user-authored notes) are owned by ${AuraLegalInfo.LEGAL_NAME} and protected by applicable intellectual property laws."
    )

    PolicyCard(
        heading = "5. Service Availability & AI Guidance",
        body = "We strive to keep ${AuraLegalInfo.APP_NAME} reliable, though occasional maintenance, cloud outages, or updates may temporarily interrupt access. AI-generated daily game plans and coaching messages are informational productivity suggestions only and do not constitute medical, legal, mental health, or financial advice."
    )

    PolicyCard(
        heading = "6. Limitation of Liability",
        body = "To the maximum extent permitted by applicable law, ${AuraLegalInfo.LEGAL_NAME} shall not be liable for indirect, incidental, or consequential damages arising from your use of ${AuraLegalInfo.APP_NAME}. Any total liability related to a paid order is limited to the ${AuraLegalInfo.PRICE_DISPLAY} purchase price paid for that order."
    )

    PolicyCard(
        heading = "7. Governing Law & Disputes",
        body = "These Terms are governed by the laws of India. Any disputes arising from these Terms or your use of ${AuraLegalInfo.APP_NAME} shall be subject to the exclusive jurisdiction of the competent courts in Kolkata, West Bengal, India."
    )
}

@Composable
private fun PrivacyContent() {
    PolicyCard(
        heading = "Effective Date & Data Controller",
        body = "Effective Date: ${AuraLegalInfo.EFFECTIVE_DATE}\n" +
            "${AuraLegalInfo.LEGAL_NAME} operates ${AuraLegalInfo.APP_NAME} and respects your privacy. This policy explains what information we collect, how it is used, how payments are secured, and how you can request deletion of your data.",
        accent = true
    )

    PolicyCard(
        heading = "1. Information We Collect",
        body = "• Account Info: Name, email address, and unique user identifier provided through Google Sign-In.\n" +
            "• Onboarding Quiz Answers: Name, phone number, email, country, chosen 2027 goals, and coaching vibe.\n" +
            "• Goal, Habit & Bucket List Logs: Progress meters, daily habit check-ins, streak history, and saved bucket list items synced to your private account.\n" +
            "• Optional Uploaded Photos: Images selected from your device via the Android Photo Picker to generate custom Pinterest-style vision board collages and wallpapers. Photos are processed locally on your device for rendering and saving."
    )

    PolicyCard(
        heading = "2. How AI Features Process Inputs",
        body = "When you request a daily AI game plan or chat with the AI Coach, relevant context (such as your goals, habits, streak summary, coaching tone, and your prompt) is processed securely through cloud AI services (Firebase AI Logic) solely to generate personalized guidance for you."
    )

    PolicyCard(
        heading = "3. Secure Payments via Cashfree",
        body = "Payments for the ${AuraLegalInfo.PRICE_DISPLAY} lifetime pass are handled securely by Cashfree Payments. ${AuraLegalInfo.APP_NAME} does NOT collect, process, or store your card numbers, CVV, bank account credentials, or UPI PINs. We store only order verification metadata (Cashfree order ID, currency, amount, and unlock status) to confirm your access."
    )

    PolicyCard(
        heading = "4. Data Security & Third-Party Services",
        body = "Your personal records are isolated per user account inside Cloud Firestore protected by Firebase Authentication and access control rules. We do not sell your personal information to advertisers or data brokers."
    )

    PolicyCard(
        heading = "5. Data Access & Deletion Requests",
        body = "You may request export, correction, or complete deletion of your ${AuraLegalInfo.APP_NAME} account data at any time by emailing ${AuraLegalInfo.SUPPORT_EMAIL} from your registered email address. Verified requests are processed during support hours (${AuraLegalInfo.SUPPORT_HOURS})."
    )
}

@Composable
private fun RefundContent() {
    PolicyCard(
        heading = "One-Time Digital Purchase Policy",
        body = "${AuraLegalInfo.APP_NAME} is offered as a single, one-time digital purchase of ${AuraLegalInfo.PRICE_DISPLAY} — it is NOT a recurring subscription. Because there are no future renewals or automatic debits, no ongoing subscription cancellation is required once purchased.",
        accent = true
    )

    PolicyCard(
        heading = "Eligible Refund Requests (Within 7 Days)",
        body = "Because full digital access unlocks instantly after payment verification, completed one-time purchases are generally non-refundable. However, ${AuraLegalInfo.LEGAL_NAME} will gladly review and refund:\n\n" +
            "• Accidental duplicate payments for the same account.\n" +
            "• Confirmed payments where app access failed to unlock and our support team cannot resolve the issue."
    )

    PolicyCard(
        heading = "How to Request a Refund",
        body = "Email ${AuraLegalInfo.SUPPORT_EMAIL} within 7 days of purchase with:\n" +
            "• Your registered Google account email.\n" +
            "• Your Cashfree Order ID / payment receipt.\n" +
            "• A brief description of the duplicate charge or unlock issue.\n\n" +
            "Support Hours: ${AuraLegalInfo.SUPPORT_HOURS} • Phone: ${AuraLegalInfo.SUPPORT_PHONE}."
    )

    PolicyCard(
        heading = "Refund Processing Timeline",
        body = "Approved refunds are initiated back to your original payment method used at Cashfree checkout and typically reflect within 5–7 business days, depending on your bank or payment provider."
    )
}

@Composable
private fun DeliveryContent() {
    PolicyCard(
        heading = "100% Digital Service — Zero Physical Shipping",
        body = "${AuraLegalInfo.APP_NAME} (operated by ${AuraLegalInfo.LEGAL_NAME}) is a 100% digital software product. No physical goods are manufactured, shipped, or delivered by courier, and there are zero shipping fees.",
        accent = true
    )

    PolicyCard(
        heading = "Instant Digital Activation",
        body = "Once you complete your one-time ${AuraLegalInfo.PRICE_DISPLAY} payment through Cashfree Checkout and payment verification confirms your order status as PAID, all locked features inside ${AuraLegalInfo.APP_NAME} (AI Daily Goal Coach, goal tracking meters, daily habit check-ins, consistency analytics, Vision Board Studio, and Bucket List) unlock immediately inside your signed-in account."
    )

    PolicyCard(
        heading = "If Access Does Not Activate Immediately",
        body = "1. Tap \"Verify Now\" inside the Cashfree checkout popup to re-check your payment confirmation.\n" +
            "2. Ensure you are connected to the internet and signed in to the same Google account used during checkout.\n" +
            "3. If your payment was debited but access still appears locked, email ${AuraLegalInfo.SUPPORT_EMAIL} or call ${AuraLegalInfo.SUPPORT_PHONE} with your Cashfree Order ID during ${AuraLegalInfo.SUPPORT_HOURS}. We will verify your transaction and activate your access promptly."
    )
}
