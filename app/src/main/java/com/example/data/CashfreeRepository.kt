package com.example.data

import android.net.Uri
import android.util.Log
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.UUID
import java.util.concurrent.TimeUnit

data class CashfreeConfigState(
    val mode: Mode,
    val environment: String,
    val description: String
) {
    enum class Mode {
        CONFIGURED,
        UNCONFIGURED
    }

    val isReadyForLiveCheckout: Boolean
        get() = mode == Mode.CONFIGURED
}

data class CashfreeOrderSession(
    val orderId: String,
    val paymentSessionId: String,
    val amount: Double,
    val currency: String,
    val environment: String,
    val checkoutUrl: String? = null
)

data class CashfreeOrderStatus(
    val orderId: String,
    val orderStatus: String, // "PAID", "ACTIVE", "EXPIRED", "TERMINATED", etc.
    val orderAmount: Double,
    val orderCurrency: String
) {
    val isPaid: Boolean
        get() = orderStatus.equals("PAID", ignoreCase = true)

    val isTerminalFailure: Boolean
        get() = orderStatus.equals("EXPIRED", ignoreCase = true) ||
            orderStatus.equals("TERMINATED", ignoreCase = true)
}

class CashfreeRepository {
    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val apiVersion = "2025-01-01"

    private val clientId: String
        get() = BuildConfig.CASHFREE_CLIENT_ID.trim()

    private val clientSecret: String
        get() = BuildConfig.CASHFREE_CLIENT_SECRET.trim()

    private val envName: String
        get() = BuildConfig.CASHFREE_ENV.trim().uppercase().let {
            if (it == "PRODUCTION" || it == "PROD") "PRODUCTION" else "SANDBOX"
        }

    private val baseUrl: String
        get() = if (envName == "PRODUCTION") {
            "https://api.cashfree.com/pg"
        } else {
            "https://sandbox.cashfree.com/pg"
        }

    fun configState(): CashfreeConfigState {
        val idValid = clientId.isNotBlank() && !clientId.startsWith("YOUR_")
        val secretValid = clientSecret.isNotBlank() && !clientSecret.startsWith("YOUR_")
        return if (idValid && secretValid) {
            CashfreeConfigState(
                mode = CashfreeConfigState.Mode.CONFIGURED,
                environment = envName,
                description = "Cashfree $envName ready • Auto-verifies payment on completion"
            )
        } else {
            CashfreeConfigState(
                mode = CashfreeConfigState.Mode.UNCONFIGURED,
                environment = envName,
                description = "Add CASHFREE_ENV, CASHFREE_CLIENT_ID, and CASHFREE_CLIENT_SECRET in Settings → Secrets."
            )
        }
    }

    fun isAllowedCashfreeHost(url: String?): Boolean {
        if (url.isNullOrBlank()) return false
        val uri = runCatching { Uri.parse(url) }.getOrNull() ?: return false
        if (uri.scheme != "https") return false
        val host = uri.host?.lowercase() ?: return false
        return host == "cashfree.com" || host.endsWith(".cashfree.com")
    }

    fun isReturnUrl(url: String?): Boolean {
        return !url.isNullOrBlank() && url.startsWith(RETURN_URL_PREFIX)
    }

    fun buildHostedCheckoutHtml(paymentSessionId: String, environment: String): String {
        val mode = if (environment.equals("PRODUCTION", ignoreCase = true)) "production" else "sandbox"
        val safeSession = JSONObject.quote(paymentSessionId)
        return """
            <!DOCTYPE html>
            <html>
            <head>
              <meta charset="utf-8"/>
              <meta name="viewport" content="width=device-width, initial-scale=1.0"/>
              <title>Aura 2027 Checkout</title>
              <script src="https://sdk.cashfree.com/js/v3/cashfree.js"></script>
              <style>
                body {
                  margin: 0; padding: 24px;
                  background: #141016; color: #FAF6F1;
                  font-family: -apple-system, BlinkMacSystemFont, sans-serif;
                  display: flex; flex-direction: column; align-items: center; justify-content: center;
                  min-height: 90vh; text-align: center;
                }
                .pill { background: #E84A7F; color: #fff; padding: 12px 24px; border-radius: 999px; border: none; font-size: 16px; font-weight: 600; margin-top: 16px; }
                .sub { color: #C7B9C3; font-size: 14px; margin-top: 12px; max-width: 320px; line-height: 1.4; }
              </style>
            </head>
            <body>
              <h2>Opening Cashfree Checkout...</h2>
              <p class="sub" id="statusMsg">Complete your one-time Aura 2027 unlock safely. This screen closes automatically once confirmed.</p>
              <button class="pill" id="payBtn" style="display:none;" onclick="launch()">Open Checkout</button>
              <script>
                function showRetry(message) {
                  document.getElementById("statusMsg").textContent = message;
                  document.getElementById("payBtn").style.display = "inline-block";
                }
                function launch() {
                  if (typeof Cashfree !== "function") {
                    showRetry("Could not load Cashfree SDK. Check your connection and tap Open Checkout.");
                    return;
                  }
                  try {
                    const cashfree = Cashfree({ mode: "$mode" });
                    cashfree.checkout({
                      paymentSessionId: $safeSession,
                      redirectTarget: "_self"
                    }).then(function(result) {
                      if (result && result.error) {
                        showRetry(result.error.message || "Checkout closed before completion. Tap below to retry.");
                      }
                    }).catch(function() {
                      showRetry("Could not start Cashfree checkout. Tap below to retry.");
                    });
                  } catch (e) {
                    showRetry("Checkout error. Tap below to retry.");
                  }
                }
                window.addEventListener("load", launch);
              </script>
            </body>
            </html>
        """.trimIndent()
    }

    suspend fun createOrder(
        userId: String,
        customerName: String,
        customerEmail: String,
        customerPhone: String,
        amount: Double,
        currency: String
    ): Result<CashfreeOrderSession> = withContext(Dispatchers.IO) {
        val state = configState()
        if (!state.isReadyForLiveCheckout) {
            return@withContext Result.failure(
                IllegalStateException(
                    "Cashfree is not configured yet. Add CASHFREE_ENV, CASHFREE_CLIENT_ID, and CASHFREE_CLIENT_SECRET in AI Studio Settings → Secrets."
                )
            )
        }

        val orderId = "aura_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}"
        val sanitizedPhone = customerPhone.filter { it.isDigit() }.takeLast(10).ifBlank { "9999999999" }
        val safeEmail = customerEmail.trim().ifBlank { "member@aura2027.app" }
        val safeName = customerName.trim().ifBlank { "Aura Member" }.take(60)
        val safeCustomerId = userId.filter { it.isLetterOrDigit() || it == '_' || it == '-' }.take(45).ifBlank { "aura_user" }

        val bodyJson = JSONObject().apply {
            put("order_id", orderId)
            put("order_amount", amount)
            put("order_currency", currency.uppercase())
            put("order_note", "Aura 2027 Lifetime Pass")
            put("customer_details", JSONObject().apply {
                put("customer_id", safeCustomerId)
                put("customer_name", safeName)
                put("customer_email", safeEmail)
                put("customer_phone", sanitizedPhone)
            })
            put("order_meta", JSONObject().apply {
                put("return_url", "$RETURN_URL_PREFIX?order_id={order_id}")
            })
        }

        val request = Request.Builder()
            .url("$baseUrl/orders")
            .post(bodyJson.toString().toRequestBody(jsonMediaType))
            .header("x-client-id", clientId)
            .header("x-client-secret", clientSecret)
            .header("x-api-version", apiVersion)
            .header("Content-Type", "application/json")
            .header("Accept", "application/json")
            .build()

        try {
            client.newCall(request).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val msg = runCatching {
                        JSONObject(raw).optString("message").ifBlank { "Cashfree order failed (HTTP ${response.code})." }
                    }.getOrDefault("Cashfree order failed (HTTP ${response.code}).")
                    Log.e(TAG, "Order creation failed: HTTP ${response.code}")
                    return@withContext Result.failure(IllegalStateException(msg))
                }
                val json = JSONObject(raw)
                val sessionId = json.optString("payment_session_id")
                val resolvedOrderId = json.optString("order_id").ifBlank { orderId }
                if (sessionId.isBlank()) {
                    return@withContext Result.failure(
                        IllegalStateException("Cashfree did not return a payment_session_id.")
                    )
                }
                val returnedUrl = json.optString("payment_link").takeIf { isAllowedCashfreeHost(it) }
                Result.success(
                    CashfreeOrderSession(
                        orderId = resolvedOrderId,
                        paymentSessionId = sessionId,
                        amount = json.optDouble("order_amount", amount),
                        currency = json.optString("order_currency", currency),
                        environment = envName,
                        checkoutUrl = returnedUrl
                    )
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "Cashfree network error during order creation", e)
            Result.failure(e)
        }
    }

    suspend fun verifyOrder(orderId: String): Result<CashfreeOrderStatus> = withContext(Dispatchers.IO) {
        val state = configState()
        if (!state.isReadyForLiveCheckout) {
            return@withContext Result.failure(
                IllegalStateException(
                    "Add CASHFREE_ENV, CASHFREE_CLIENT_ID, and CASHFREE_CLIENT_SECRET in Settings → Secrets."
                )
            )
        }
        val cleanId = orderId.trim()
        require(cleanId.matches(Regex("^[a-zA-Z0-9_\\-]{1,64}$"))) { "Invalid order ID." }

        val request = Request.Builder()
            .url("$baseUrl/orders/$cleanId")
            .get()
            .header("x-client-id", clientId)
            .header("x-client-secret", clientSecret)
            .header("x-api-version", apiVersion)
            .header("Accept", "application/json")
            .build()

        try {
            client.newCall(request).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val msg = runCatching {
                        JSONObject(raw).optString("message").ifBlank { "Verification failed (HTTP ${response.code})." }
                    }.getOrDefault("Verification failed (HTTP ${response.code}).")
                    Log.e(TAG, "Order verify failed: HTTP ${response.code}")
                    return@withContext Result.failure(IllegalStateException(msg))
                }
                val json = JSONObject(raw)
                Result.success(
                    CashfreeOrderStatus(
                        orderId = json.optString("order_id", cleanId),
                        orderStatus = json.optString("order_status", "ACTIVE"),
                        orderAmount = json.optDouble("order_amount", 0.0),
                        orderCurrency = json.optString("order_currency", "USD")
                    )
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "Cashfree network error during verification", e)
            Result.failure(e)
        }
    }

    companion object {
        private const val TAG = "CashfreeRepo"
        const val RETURN_URL_PREFIX = "https://aura2027.app/cashfree-return"
    }
}
