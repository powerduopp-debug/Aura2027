package com.example.ui.screens

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.R
import com.example.data.CashfreeConfigState
import com.example.data.CashfreeOrderSession
import com.example.data.CashfreeRepository
import com.example.data.UserProfile
import com.example.ui.theme.AuraDarkCanvas
import com.example.ui.theme.AuraDarkInk
import com.example.ui.theme.AuraDarkMuted
import com.example.ui.theme.AuraDarkOutline
import com.example.ui.theme.AuraDarkSurface
import com.example.ui.theme.AuraRoseBright
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.viewmodel.PaywallState

@Composable
fun CashfreePaywallScreen(
    profile: UserProfile?,
    cashfreeConfig: CashfreeConfigState,
    cashfreeRepository: CashfreeRepository,
    paywallState: PaywallState,
    onPayClick: (currency: String, amount: Double) -> Unit,
    onVerifyOrder: (orderId: String) -> Unit,
    onDismissCheckout: () -> Unit,
    onDemoUnlock: () -> Unit,
    onClose: (() -> Unit)? = null,
    onOpenCompliance: (CompliancePage) -> Unit = {}
) {
    val selectedCurrency = AuraLegalInfo.PRICE_CURRENCY
    val amount = AuraLegalInfo.PRICE_AMOUNT
    val priceDisplay = AuraLegalInfo.PRICE_DISPLAY

    val previewHero = if (LocalInspectionMode.current) painterResource(R.drawable.img_paywall_hero) else null

    // Full-screen sandboxed Cashfree Web Checkout Dialog (restricted strictly to *.cashfree.com)
    val activeCheckout = (paywallState as? PaywallState.CheckoutActive)?.session
    if (activeCheckout != null) {
        CashfreeCheckoutDialog(
            session = activeCheckout,
            cashfreeRepository = cashfreeRepository,
            onVerifyAndClose = { onVerifyOrder(activeCheckout.orderId) },
            onCancel = onDismissCheckout
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF1A121C), AuraDarkCanvas, Color(0xFF120D14))
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Luxury visual hero
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(28.dp))
            ) {
                AsyncImage(
                    model = R.drawable.img_paywall_hero,
                    contentDescription = "Aura 2027 Pass",
                    placeholder = previewHero,
                    error = previewHero,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.7f))
                            )
                        )
                )
                Surface(
                    shape = CircleShape,
                    color = AuraRoseBright.copy(alpha = 0.22f),
                    border = BorderStroke(1.dp, AuraRoseBright.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(14.dp)
                ) {
                    Text(
                        text = "ONE-TIME • NO SUBSCRIPTION",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                        color = Color(0xFFFFDCE8),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
                if (onClose != null) {
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(10.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.5f))
                            .testTag("paywall_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Back to 2027 timer",
                            tint = Color.White
                        )
                    }
                }
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(18.dp)
                ) {
                    Text(
                        text = "Unlock Your 2027 Pass",
                        style = MaterialTheme.typography.displayMedium.copy(color = AuraDarkInk, fontSize = 30.sp)
                    )
                    Text(
                        text = "Hey ${profile?.name?.ifBlank { "builder" } ?: "builder"}, invest once in your whole year.",
                        style = MaterialTheme.typography.bodyMedium.copy(color = AuraDarkMuted)
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Exact one-time checkout badge (matches Pricing policy & Cashfree order amount)
            Surface(
                shape = CircleShape,
                color = AuraDarkSurface,
                border = BorderStroke(1.dp, AuraDarkOutline)
            ) {
                Text(
                    text = "Exact One-Time Price: ${AuraLegalInfo.PRICE_DISPLAY} • No Auto-Debits",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                    color = AuraDarkInk,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Price card
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = AuraDarkSurface,
                border = BorderStroke(1.dp, AuraRoseBright.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Column {
                            Text(
                                text = "AURA 2027 LIFETIME",
                                style = MaterialTheme.typography.labelSmall,
                                color = AuraRoseBright
                            )
                            Text(
                                text = "$priceDisplay",
                                style = MaterialTheme.typography.displayLarge.copy(
                                    color = AuraDarkInk,
                                    fontFamily = JetBrainsMonoFamily
                                )
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFF0F3D2D)
                        ) {
                            Text(
                                text = "Pay Once",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFF6EE7B7),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }

                    PaywallPerk(Icons.Rounded.AutoAwesome, "Unlimited AI daily game plans & 1-on-1 coaching")
                    PaywallPerk(Icons.Rounded.CheckCircle, "Goal tracking meters, habit streaks & consistency charts")
                    PaywallPerk(Icons.Rounded.Wallpaper, "Custom Pinterest vision boards & wallpaper export")
                    PaywallPerk(Icons.Rounded.VerifiedUser, "Synced 2027 bucket list & live countdown timer")
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Live Cashfree connection status banner
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (cashfreeConfig.isReadyForLiveCheckout) Color(0xFF102B22) else Color(0xFF2B1D19),
                border = BorderStroke(
                    1.dp,
                    if (cashfreeConfig.isReadyForLiveCheckout) Color(0xFF248462) else Color(0xFF8B563A)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        if (cashfreeConfig.isReadyForLiveCheckout) Icons.Rounded.VerifiedUser else Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = if (cashfreeConfig.isReadyForLiveCheckout) Color(0xFF6EE7B7) else Color(0xFFFCD34D),
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = cashfreeConfig.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = AuraDarkInk.copy(alpha = 0.9f)
                    )
                }
            }

            if (paywallState is PaywallState.Error) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFF471622),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = paywallState.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFFFD0D9),
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            val isBusy = paywallState is PaywallState.CreatingOrder || paywallState is PaywallState.Verifying
            Button(
                onClick = { onPayClick(selectedCurrency, amount) },
                enabled = !isBusy,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = AuraRoseBright,
                    contentColor = Color(0xFF280513)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .testTag("cashfree_pay_button")
            ) {
                if (isBusy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        color = Color(0xFF280513),
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        if (paywallState is PaywallState.Verifying) "Verifying payment..." else "Opening Cashfree...",
                        style = MaterialTheme.typography.labelLarge
                    )
                } else {
                    Text(
                        text = "Pay $priceDisplay Once via Cashfree",
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            TextButton(
                onClick = onDemoUnlock,
                enabled = !isBusy,
                modifier = Modifier.testTag("paywall_demo_button")
            ) {
                Text(
                    text = "Preview app without paying (Demo Mode)",
                    style = MaterialTheme.typography.labelLarge,
                    color = AuraDarkMuted
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Secured by Cashfree Payments • ${cashfreeConfig.environment} mode",
                style = MaterialTheme.typography.labelSmall,
                color = AuraDarkMuted.copy(alpha = 0.7f)
            )

            Spacer(modifier = Modifier.height(20.dp))
            PublicComplianceFooter(onOpenPage = onOpenCompliance)
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun PaywallPerk(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = AuraRoseBright,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = AuraDarkInk
        )
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun CashfreeCheckoutDialog(
    session: CashfreeOrderSession,
    cashfreeRepository: CashfreeRepository,
    onVerifyAndClose: () -> Unit,
    onCancel: () -> Unit
) {
    var handledReturn by remember(session.orderId) { mutableStateOf(false) }

    val triggerVerifyOnce: () -> Unit = {
        if (!handledReturn) {
            handledReturn = true
            onVerifyAndClose()
        }
    }

    Dialog(
        onDismissRequest = onCancel,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
            color = AuraDarkCanvas
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(AuraDarkSurface)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            "Cashfree Checkout",
                            style = MaterialTheme.typography.titleMedium,
                            color = AuraDarkInk
                        )
                        Text(
                            "Order: ${session.orderId}",
                            style = MaterialTheme.typography.labelSmall,
                            color = AuraDarkMuted
                        )
                    }
                    IconButton(onClick = onCancel) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close checkout", tint = AuraDarkInk)
                    }
                }

                AndroidView(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    factory = { ctx ->
                        WebView(ctx).apply {
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.allowFileAccess = false
                            settings.allowContentAccess = false
                            webViewClient = object : WebViewClient() {
                                override fun shouldOverrideUrlLoading(
                                    view: WebView?,
                                    request: WebResourceRequest?
                                ): Boolean {
                                    val url = request?.url?.toString().orEmpty()
                                    if (cashfreeRepository.isReturnUrl(url)) {
                                        triggerVerifyOnce()
                                        return true
                                    }
                                    // Restrict navigation strictly to HTTPS Cashfree domains.
                                    return !cashfreeRepository.isAllowedCashfreeHost(url)
                                }

                                override fun onPageStarted(
                                    view: WebView?,
                                    url: String?,
                                    favicon: Bitmap?
                                ) {
                                    if (cashfreeRepository.isReturnUrl(url)) {
                                        view?.stopLoading()
                                        triggerVerifyOnce()
                                    } else {
                                        super.onPageStarted(view, url, favicon)
                                    }
                                }
                            }
                            if (session.checkoutUrl != null && cashfreeRepository.isAllowedCashfreeHost(session.checkoutUrl)) {
                                loadUrl(session.checkoutUrl)
                            } else {
                                loadDataWithBaseURL(
                                    "https://sdk.cashfree.com",
                                    cashfreeRepository.buildHostedCheckoutHtml(session.paymentSessionId, session.environment),
                                    "text/html",
                                    "UTF-8",
                                    null
                                )
                            }
                        }
                    }
                )

                Surface(
                    color = AuraDarkSurface,
                    border = BorderStroke(1.dp, AuraDarkOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(14.dp),
                                color = AuraRoseBright,
                                strokeWidth = 2.dp
                            )
                            Text(
                                text = "Waiting for Cashfree confirmation — unlocks automatically",
                                style = MaterialTheme.typography.labelSmall,
                                color = AuraDarkMuted
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = onCancel,
                                shape = CircleShape,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Cancel", color = AuraDarkInk)
                            }
                            Button(
                                onClick = triggerVerifyOnce,
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(containerColor = AuraRoseBright, contentColor = Color(0xFF280513)),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("cashfree_verify_button")
                            ) {
                                Text("Verify Now", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}
