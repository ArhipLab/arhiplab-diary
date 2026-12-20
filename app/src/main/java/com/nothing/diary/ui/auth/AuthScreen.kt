package com.nothing.diary.ui.auth

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.net.Uri
import android.webkit.CookieManager
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.nothing.diary.R
import com.nothing.diary.data.local.AppLogger
import com.nothing.diary.data.local.SessionManager
import com.nothing.diary.ui.common.LegalDocDialog
import com.nothing.diary.ui.common.LegalDocType
import com.nothing.diary.ui.theme.DotMatrixClock
import com.nothing.diary.ui.theme.NothingBlack
import com.nothing.diary.ui.theme.NothingBorder
import com.nothing.diary.ui.theme.NothingMuted
import com.nothing.diary.ui.theme.NothingOffWhite
import com.nothing.diary.ui.theme.NothingRed
import com.nothing.diary.ui.theme.NothingSurface
import com.nothing.diary.ui.theme.NothingWhite
import kotlinx.coroutines.delay

@Composable
fun AuthScreen(
    sessionManager: SessionManager,
    onAuthSuccess: () -> Unit
) {
    val portalUrl = SessionManager.DEFAULT_PORTAL_URL
    val targetRedirect = SessionManager.DEFAULT_TARGET_REDIRECT
    var showWebView by remember { mutableStateOf(false) }
    var acceptedTerms by remember { mutableStateOf(false) }
    var acceptedPrivacy by remember { mutableStateOf(false) }
    var activeLegalDoc by remember { mutableStateOf<LegalDocType?>(null) }
    val canSignIn = acceptedTerms && acceptedPrivacy

    if (showWebView) {
        PortalWebViewScreen(
            startUrl = portalUrl,
            targetRedirectUrl = targetRedirect,
            onSessionCaptured = { cookies, token ->
                sessionManager.saveSession(
                    cookies = cookies,
                    token = token,
                    portalUrl = portalUrl
                )
                showWebView = false
                onAuthSuccess()
            },
            onDismiss = { showWebView = false }
        )
        return
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(NothingBlack)
            .safeDrawingPadding()
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(NothingRed)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "ARHIPLAB // DIARY",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            letterSpacing = 2.sp,
                            color = NothingWhite
                        )
                    }
                    Text(
                        text = "ЕСИА // HTTPS",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        letterSpacing = 1.5.sp,
                        color = NothingMuted
                    )
                }

                Spacer(modifier = Modifier.height(32.dp))

                DotMatrixClock(dotSize = 5.dp, dotSpacing = 3.dp)

                Spacer(modifier = Modifier.height(32.dp))

                Surface(
                    color = NothingWhite,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(22.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = null,
                                tint = NothingBlack,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "МОЯ ШКОЛА // МОСОБЛАСТЬ",
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                letterSpacing = 1.3.sp,
                                color = NothingBlack
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Авторизация проходит через официальный портал Мособласти и ЕСИА (Госуслуги) внутри защищённого HTTPS WebView. Токены шифруются локально в Android Keystore.",
                            fontSize = 13.sp,
                            lineHeight = 19.sp,
                            color = NothingBlack.copy(alpha = 0.8f)
                        )
                    }
                }
            }

            Column(modifier = Modifier.padding(top = 24.dp)) {
                LegalConsentRow(
                    checked = acceptedTerms,
                    prefixText = "Я принимаю ",
                    linkText = "Условия использования",
                    onToggle = { acceptedTerms = !acceptedTerms },
                    onOpenDoc = { activeLegalDoc = LegalDocType.TERMS }
                )

                Spacer(modifier = Modifier.height(8.dp))

                LegalConsentRow(
                    checked = acceptedPrivacy,
                    prefixText = "Я согласен с ",
                    linkText = "Политикой конфиденциальности",
                    onToggle = { acceptedPrivacy = !acceptedPrivacy },
                    onOpenDoc = { activeLegalDoc = LegalDocType.PRIVACY }
                )

                Spacer(modifier = Modifier.height(16.dp))

                val loginBgColor by animateColorAsState(
                    targetValue = if (canSignIn) NothingWhite else NothingSurface,
                    animationSpec = tween(200),
                    label = "LoginBtnBg"
                )
                val loginContentColor by animateColorAsState(
                    targetValue = if (canSignIn) NothingBlack else NothingMuted,
                    animationSpec = tween(200),
                    label = "LoginBtnContent"
                )

                Button(
                    onClick = { showWebView = true },
                    enabled = canSignIn,
                    shape = RoundedCornerShape(24.dp),
                    border = if (canSignIn) null else BorderStroke(1.dp, NothingBorder),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = loginBgColor,
                        contentColor = loginContentColor,
                        disabledContainerColor = loginBgColor,
                        disabledContentColor = loginContentColor
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                ) {
                    Image(
                        painter = painterResource(R.drawable.ic_gosuslugi),
                        contentDescription = null,
                        modifier = Modifier
                            .size(24.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .alpha(if (canSignIn) 1f else 0.38f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "ВОЙТИ ЧЕРЕЗ ГОСУСЛУГИ",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedButton(
                    onClick = {
                        sessionManager.enableDemoMode()
                        onAuthSuccess()
                    },
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.dp, NothingBorder),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = NothingWhite
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Text(
                        text = "ОФФЛАЙН-ДЕМО",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 1.2.sp
                    )
                }
            }
        }
    }

    activeLegalDoc?.let { docType ->
        LegalDocDialog(
            docType = docType,
            onDismiss = { activeLegalDoc = null }
        )
    }
}

@Composable
private fun LegalConsentRow(
    checked: Boolean,
    prefixText: String,
    linkText: String,
    onToggle: () -> Unit,
    onOpenDoc: () -> Unit
) {
    val boxBg by animateColorAsState(
        targetValue = if (checked) NothingRed else NothingSurface,
        animationSpec = tween(150),
        label = "ConsentBoxBg"
    )
    val boxBorder by animateColorAsState(
        targetValue = if (checked) NothingRed else NothingBorder,
        animationSpec = tween(150),
        label = "ConsentBoxBorder"
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .padding(vertical = 2.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(22.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(boxBg)
                .border(1.dp, boxBorder, RoundedCornerShape(6.dp))
                .clickable(onClick = onToggle)
        ) {
            if (checked) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = androidx.compose.ui.graphics.Color.White,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
        Spacer(modifier = Modifier.width(10.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = prefixText,
                fontSize = 12.sp,
                color = NothingMuted,
                modifier = Modifier.clickable(onClick = onToggle)
            )
            Text(
                text = linkText,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                textDecoration = TextDecoration.Underline,
                color = NothingWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.clickable(onClick = onOpenDoc)
            )
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun PortalWebViewScreen(
    startUrl: String,
    targetRedirectUrl: String,
    onSessionCaptured: (cookies: String?, token: String?) -> Unit,
    onDismiss: () -> Unit
) {
    var currentUrl by remember { mutableStateOf(startUrl) }
    var isLoading by remember { mutableStateOf(true) }
    var captured by remember { mutableStateOf(false) }

    val targetUri = remember(targetRedirectUrl) { runCatching { Uri.parse(targetRedirectUrl) }.getOrNull() }

    fun matchesTargetPortal(url: String): Boolean {
        val uri = runCatching { Uri.parse(url) }.getOrNull() ?: return false
        val tHost = targetUri?.host ?: return false
        val tPath = targetUri.path.orEmpty()
        val uScheme = uri.scheme?.lowercase().orEmpty()
        val uHost = uri.host?.lowercase().orEmpty()
        val uPath = uri.path.orEmpty()
        return uScheme == "https" &&
            uHost == tHost.lowercase() &&
            uPath.startsWith(tPath, ignoreCase = true)
    }

    BackHandler {
        onDismiss()
    }

    fun tryCaptureSession(url: String, fromPageFinished: Boolean) {
        if (captured) return
        if (!matchesTargetPortal(url) || !fromPageFinished) return

        val cookieManager = CookieManager.getInstance()
        cookieManager.flush()
        val urlCookies = cookieManager.getCookie(url).orEmpty()
        val rootCookies = cookieManager.getCookie("https://authedu.mosreg.ru/").orEmpty()
        val mergedCookies = listOf(urlCookies, rootCookies)
            .filter { it.isNotBlank() }
            .joinToString("; ")
            .ifBlank { cookieManager.getCookie(startUrl).orEmpty() }

        val parsed = SessionManager.parseMosregCookies(mergedCookies)
        if (!parsed.aupdToken.isNullOrBlank() && mergedCookies.isNotBlank()) {
            captured = true
            AppLogger.log(
                "AUTH",
                "WebView captured session: token=true, profileId=${parsed.profileId != null}, personId=${parsed.personId != null}"
            )
            onSessionCaptured(mergedCookies, parsed.aupdToken)
        }
    }

    LaunchedEffect(currentUrl, captured) {
        if (!captured && matchesTargetPortal(currentUrl)) {
            repeat(12) {
                if (captured) return@LaunchedEffect
                tryCaptureSession(currentUrl, fromPageFinished = true)
                delay(500L)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(NothingBlack)
            .safeDrawingPadding()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .background(NothingSurface)
                .border(width = 1.dp, color = NothingBorder)
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(if (isLoading) NothingRed else NothingWhite)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = runCatching { Uri.parse(currentUrl).host }.getOrNull() ?: "authedu.mosreg.ru",
                fontFamily = FontFamily.Monospace,
                fontSize = 12.sp,
                color = NothingOffWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onDismiss) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Закрыть WebView",
                    tint = NothingWhite
                )
            }
        }

        if (isLoading) {
            LinearProgressIndicator(
                color = NothingRed,
                trackColor = NothingBlack,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
            )
        }

        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                WebView(ctx).apply {
                    val cookieManager = CookieManager.getInstance()
                    cookieManager.setAcceptCookie(true)
                    cookieManager.setAcceptThirdPartyCookies(this, true)

                    settings.apply {
                        javaScriptEnabled = true
                        domStorageEnabled = true
                        allowFileAccess = false
                        allowContentAccess = false
                        safeBrowsingEnabled = true
                        mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                        cacheMode = WebSettings.LOAD_DEFAULT
                        useWideViewPort = true
                        loadWithOverviewMode = true
                        userAgentString =
                            "Mozilla/5.0 (Linux; Android 14; K) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
                    }

                    webViewClient = object : WebViewClient() {
                        override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                            isLoading = true
                            url?.let {
                                currentUrl = it
                            }
                        }

                        override fun shouldOverrideUrlLoading(
                            view: WebView?,
                            request: WebResourceRequest?
                        ): Boolean {
                            val nextUrl = request?.url?.toString() ?: return false
                            // Only allow HTTPS navigation inside auth WebView
                            if (!nextUrl.startsWith("https://", ignoreCase = true)) {
                                return true
                            }
                            currentUrl = nextUrl
                            return false
                        }

                        override fun onPageFinished(view: WebView?, url: String?) {
                            isLoading = false
                            url?.let {
                                currentUrl = it
                                tryCaptureSession(it, fromPageFinished = true)
                            }
                        }
                    }

                    loadUrl(startUrl)
                }
            },
            onRelease = { webView ->
                webView.stopLoading()
                webView.destroy()
            }
        )
    }
}
