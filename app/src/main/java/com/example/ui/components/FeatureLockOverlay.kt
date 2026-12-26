package com.example.ui.components

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AuraDarkInk
import com.example.ui.theme.AuraRoseBright
import com.example.ui.theme.JetBrainsMonoFamily

/**
 * Wraps an in-screen card or section so that when [locked] is true the underlying content is
 * blurred (RenderEffect on API 31+, plus a frosted scrim fallback on API 24-30), interaction is
 * blocked, and a centered lock badge invites the user to unlock via payment.
 */
@Composable
fun LockedFeatureSection(
    locked: Boolean,
    title: String,
    subtitle: String = "Tap to unlock with 2027 Pass",
    shape: Shape = RoundedCornerShape(24.dp),
    testTag: String = "locked_feature_section",
    onUnlockClick: () -> Unit,
    content: @Composable () -> Unit
) {
    if (!locked) {
        content()
        return
    }

    val scrimAlpha = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) 0.56f else 0.86f
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .blur(radius = 14.dp, edgeTreatment = BlurredEdgeTreatment.Rectangle)
                .clearAndSetSemantics { }
        ) {
            content()
        }

        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF1A121C).copy(alpha = scrimAlpha * 0.92f),
                            Color(0xFF141016).copy(alpha = scrimAlpha)
                        )
                    )
                )
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onUnlockClick
                )
                .testTag(testTag),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = AuraRoseBright.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, AuraRoseBright.copy(alpha = 0.72f)),
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = "Locked feature",
                            tint = AuraRoseBright,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = AuraDarkInk,
                    textAlign = TextAlign.Center
                )
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f))
                ) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = Color(0xFFFFDCE8),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

/**
 * Wraps a full tab screen so that when [locked] is true the entire feature stays visible as a
 * blurred frosted preview beneath a lock card pointing to payment or back to the free timer.
 */
@Composable
fun LockedFullScreenOverlay(
    locked: Boolean,
    title: String,
    description: String,
    priceLabel: String,
    onUnlockClick: () -> Unit,
    onBackToTimer: () -> Unit,
    content: @Composable () -> Unit
) {
    if (!locked) {
        content()
        return
    }

    val scrimAlpha = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) 0.54f else 0.88f
    val interactionSource = remember { MutableInteractionSource() }

    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .blur(radius = 16.dp, edgeTreatment = BlurredEdgeTreatment.Rectangle)
                .clearAndSetSemantics { }
        ) {
            content()
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF141016).copy(alpha = scrimAlpha))
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onUnlockClick
                )
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = Color(0xFF1E1622).copy(alpha = 0.96f),
                border = BorderStroke(1.dp, AuraRoseBright.copy(alpha = 0.5f)),
                shadowElevation = 10.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 380.dp)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 26.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = AuraRoseBright.copy(alpha = 0.18f),
                        border = BorderStroke(1.5.dp, AuraRoseBright.copy(alpha = 0.8f)),
                        modifier = Modifier.size(64.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = "Feature locked until payment",
                                tint = AuraRoseBright,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }

                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = AuraDarkInk,
                        textAlign = TextAlign.Center
                    )

                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = AuraDarkInk.copy(alpha = 0.78f),
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Button(
                        onClick = onUnlockClick,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AuraRoseBright,
                            contentColor = Color(0xFF280513)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("overlay_unlock_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Unlock Pass • $priceLabel Once",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = JetBrainsMonoFamily
                                )
                            )
                        }
                    }

                    TextButton(
                        onClick = onBackToTimer,
                        modifier = Modifier.testTag("overlay_back_to_timer_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Timer,
                            contentDescription = null,
                            tint = AuraDarkInk.copy(alpha = 0.8f),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(
                            text = "View Free 2027 Timer",
                            color = AuraDarkInk.copy(alpha = 0.85f)
                        )
                    }
                }
            }
        }
    }
}
