package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.data.LocalAppStrings
import com.example.data.attemptAutoSignIn
import com.example.data.bi
import com.example.data.computePrivacySafeDeviceId
import com.example.data.onGoogleSignInClicked
import com.example.data.sendPasswordReset
import com.example.data.signInWithEmail
import com.example.ui.components.FZEmberParticles
import com.example.ui.components.FZGradientButton
import com.example.ui.components.FZLogoBadge
import com.example.ui.components.LanguageTogglePill
import com.example.ui.components.ThemeQuickPill
import com.example.ui.theme.AlertRed
import com.example.ui.theme.AppThemeId
import com.example.ui.theme.CreamWhite
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.FZTheme
import com.example.ui.theme.LiveCyan
import com.example.ui.theme.MoltenGold
import com.example.ui.theme.RajdhaniFontFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun AuthScreen(
    liteMode: Boolean,
    themeId: AppThemeId = AppThemeId.INFERNO_FLAME,
    failedLoginAttempts: Int = 0,
    cooldownUntilMillis: Long = 0L,
    externalError: String? = null,
    onClearExternalError: () -> Unit = {},
    onToggleLanguage: (Boolean) -> Unit = {},
    onToggleTheme: (AppThemeId) -> Unit = {},
    onRecordFailedLogin: () -> Unit = {},
    onResetLoginAttempts: () -> Unit = {},
    onEmailSignUp: (
        ign: String,
        ffUid: String,
        phone: String,
        email: String,
        password: String,
        referral: String,
        deviceId: String
    ) -> Unit = { _, _, _, _, _, _, _ -> },
    onAuthSuccess: () -> Unit
) {
    val s = LocalAppStrings.current
    val bn = s.isBangla
    val palette = FZTheme.palette
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    val deviceId = remember { computePrivacySafeDeviceId(context) }

    var isSignUpTab by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var infoMsg by remember { mutableStateOf<String?>(null) }
    var cooldownRemainingSec by remember { mutableLongStateOf(0L) }
    val shakeX = remember { Animatable(0f) }
    val shownError = errorMsg ?: externalError

    LaunchedEffect(cooldownUntilMillis) {
        if (cooldownUntilMillis <= System.currentTimeMillis()) {
            cooldownRemainingSec = 0L
        } else {
            while (true) {
                val remMs = cooldownUntilMillis - System.currentTimeMillis()
                if (remMs <= 0L) {
                    cooldownRemainingSec = 0L
                    break
                }
                cooldownRemainingSec = (remMs + 999L) / 1000L
                delay(500L)
            }
        }
    }

    fun triggerErrorShake() {
        if (liteMode) return
        scope.launch {
            shakeX.snapTo(0f)
            val offsets = listOf(-18f, 18f, -12f, 12f, -6f, 0f)
            for (target in offsets) {
                shakeX.animateTo(target, animationSpec = tween(durationMillis = 48))
            }
        }
    }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                onResetLoginAttempts()
                onAuthSuccess()
            },
            onUnauthenticated = {},
            scope = scope
        )
    }

    fun launchGoogleAuth() {
        isLoading = true
        errorMsg = null
        infoMsg = null
        onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            scope = scope,
            onAuthSuccess = {
                isLoading = false
                onResetLoginAttempts()
                onAuthSuccess()
            },
            onAuthError = { msg ->
                isLoading = false
                errorMsg = msg
                triggerErrorShake()
            },
            onAuthCancelled = {
                isLoading = false
                errorMsg = s.googleCancelled
            }
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.obsidian)
    ) {
        // Atmospheric radial glow behind crest
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(340.dp)
        ) {
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.heroGlowColor.copy(alpha = 0.28f),
                        palette.primaryDeep.copy(alpha = 0.10f),
                        Color.Transparent
                    ),
                    center = Offset(size.width / 2f, size.height * 0.46f),
                    radius = size.maxDimension * 0.68f
                )
            )
        }
        // Subtle vertical top sheen fallback for predictable cross-width rendering
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(280.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(palette.primary.copy(alpha = 0.14f), Color.Transparent)
                    )
                )
        )
        FZEmberParticles(modifier = Modifier.fillMaxSize(), count = 18, liteMode = liteMode)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .widthIn(max = 460.dp)
                .align(Alignment.TopCenter),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Utility Bar: Theme switcher pill + Language toggle pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ThemeQuickPill(themeId = themeId, onToggle = onToggleTheme)
                LanguageTogglePill(isBangla = bn, onToggle = onToggleLanguage)
            }

            Spacer(Modifier.height(6.dp))

            // Hero Crest with soft halo ring
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(126.dp)) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                palette.primary.copy(alpha = 0.36f),
                                palette.secondary.copy(alpha = 0.12f),
                                Color.Transparent
                            )
                        )
                    )
                    drawCircle(
                        color = palette.primary.copy(alpha = 0.32f),
                        radius = size.minDimension * 0.44f,
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.5.dp.toPx())
                    )
                }
                FZLogoBadge(size = 104.dp, useFull = false)
            }

            Spacer(Modifier.height(4.dp))
            Text(
                text = "FZ ESPORTS",
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontFamily = RajdhaniFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 30.sp,
                    letterSpacing = 3.sp,
                    color = palette.textPrimary
                )
            )
            Text(
                text = s.brandSubtitle,
                style = MaterialTheme.typography.labelMedium.copy(
                    color = palette.primary,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = if (bn) 0.sp else 2.2.sp
                )
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = s.authTagline,
                style = MaterialTheme.typography.bodySmall,
                color = palette.textMuted,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(12.dp))

            // Compact 3-chip Trust Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AuthTrustChip(
                    icon = Icons.Rounded.VerifiedUser,
                    label = bi(bn, "ভেরিফায়েড এরিনা", "Verified Arena"),
                    tint = EmeraldGreen,
                    modifier = Modifier.weight(1f)
                )
                AuthTrustChip(
                    icon = Icons.Rounded.Shield,
                    label = bi(bn, "ফেয়ার প্লে", "Fair Play"),
                    tint = LiveCyan,
                    modifier = Modifier.weight(1f)
                )
                AuthTrustChip(
                    icon = Icons.Rounded.AccountBalanceWallet,
                    label = "bKash / Nagad",
                    tint = MoltenGold,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(16.dp))

            // Sliding pill Sign In / Create Account switch
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = palette.surface,
                border = BorderStroke(1.dp, palette.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(4.dp)) {
                    listOf(false to s.signInTab, true to s.createAccountTab).forEach { (tabIsSignUp, label) ->
                        val selected = isSignUpTab == tabIsSignUp
                        val bg by animateColorAsState(
                            if (selected) palette.primary else Color.Transparent,
                            label = "auth_tab"
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(bg)
                                .clickable {
                                    isSignUpTab = tabIsSignUp
                                    errorMsg = null
                                    infoMsg = null
                                    onClearExternalError()
                                }
                                .testTag(if (tabIsSignUp) "auth_tab_signup" else "auth_tab_login"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    color = if (selected) CreamWhite else palette.textMuted,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                ),
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // Tactical Corner-Accented Auth Card with Shake Feedback
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = palette.surface,
                border = BorderStroke(1.dp, palette.borderBright.copy(alpha = 0.75f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .offset { IntOffset(shakeX.value.roundToInt(), 0) }
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    // Tactical corner bracket accents
                    Canvas(modifier = Modifier.matchParentSize()) {
                        val len = 16.dp.toPx()
                        val stroke = 2.5.dp.toPx()
                        val c = palette.primary.copy(alpha = 0.85f)
                        val pad = 2.dp.toPx()
                        // Top-left
                        drawLine(c, Offset(pad, len), Offset(pad, pad), stroke, StrokeCap.Round)
                        drawLine(c, Offset(pad, pad), Offset(len, pad), stroke, StrokeCap.Round)
                        // Top-right
                        drawLine(c, Offset(size.width - len, pad), Offset(size.width - pad, pad), stroke, StrokeCap.Round)
                        drawLine(c, Offset(size.width - pad, pad), Offset(size.width - pad, len), stroke, StrokeCap.Round)
                        // Bottom-left
                        drawLine(c, Offset(pad, size.height - len), Offset(pad, size.height - pad), stroke, StrokeCap.Round)
                        drawLine(c, Offset(pad, size.height - pad), Offset(len, size.height - pad), stroke, StrokeCap.Round)
                        // Bottom-right
                        drawLine(c, Offset(size.width - len, size.height - pad), Offset(size.width - pad, size.height - pad), stroke, StrokeCap.Round)
                        drawLine(c, Offset(size.width - pad, size.height - len), Offset(size.width - pad, size.height - pad), stroke, StrokeCap.Round)
                    }

                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = if (isSignUpTab) s.createPlayerAccount else s.welcomeBack,
                            style = MaterialTheme.typography.titleLarge,
                            color = palette.textPrimary
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = if (isSignUpTab) s.createAccountSubtitle else s.signInSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textMuted
                        )

                        Spacer(Modifier.height(14.dp))

                        if (shownError != null) {
                            Surface(
                                color = AlertRed.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, AlertRed.copy(alpha = 0.55f)),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.WarningAmber,
                                        contentDescription = null,
                                        tint = AlertRed,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = shownError,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textPrimary
                                    )
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                        }

                        if (infoMsg != null) {
                            Surface(
                                color = EmeraldGreen.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, EmeraldGreen.copy(alpha = 0.5f)),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = EmeraldGreen,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = infoMsg.orEmpty(),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textPrimary
                                    )
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                        }

                        AnimatedContent(
                            targetState = isSignUpTab,
                            transitionSpec = {
                                if (targetState) {
                                    (fadeIn(tween(180)) + slideInHorizontally { it / 6 }) togetherWith
                                        (fadeOut(tween(140)) + slideOutHorizontally { -it / 6 })
                                } else {
                                    (fadeIn(tween(180)) + slideInHorizontally { -it / 6 }) togetherWith
                                        (fadeOut(tween(140)) + slideOutHorizontally { it / 6 })
                                }
                            },
                            label = "auth_form_switch"
                        ) { signUp ->
                            if (!signUp) {
                                EmailSignInForm(
                                    isLoading = isLoading,
                                    failedAttempts = failedLoginAttempts,
                                    cooldownRemainingSec = cooldownRemainingSec,
                                    onClearMessage = { errorMsg = null; infoMsg = null },
                                    onSignIn = { email, password ->
                                        if (cooldownRemainingSec > 0L) {
                                            triggerErrorShake()
                                            return@EmailSignInForm
                                        }
                                        isLoading = true
                                        errorMsg = null
                                        infoMsg = null
                                        signInWithEmail(
                                            email = email,
                                            password = password,
                                            isBangla = bn,
                                            scope = scope,
                                            onAuthSuccess = {
                                                isLoading = false
                                                onResetLoginAttempts()
                                                onAuthSuccess()
                                            },
                                            onAuthError = { msg ->
                                                isLoading = false
                                                errorMsg = msg
                                                triggerErrorShake()
                                            },
                                            onCredentialFailure = {
                                                onRecordFailedLogin()
                                            }
                                        )
                                    },
                                    onForgotPassword = { email ->
                                        errorMsg = null
                                        infoMsg = null
                                        sendPasswordReset(
                                            email = email,
                                            isBangla = bn,
                                            scope = scope,
                                            onSent = { infoMsg = s.pwResetSent },
                                            onError = { msg -> errorMsg = msg }
                                        )
                                    }
                                )
                            } else {
                                EmailSignUpForm(
                                    isLoading = isLoading,
                                    onClearMessage = { errorMsg = null; infoMsg = null; onClearExternalError() },
                                    onSignUp = { ign, ffUid, phone, email, password, confirmPassword, referral ->
                                        if (password != confirmPassword) {
                                            errorMsg = s.pwMismatch
                                            triggerErrorShake()
                                            return@EmailSignUpForm
                                        }
                                        errorMsg = null
                                        infoMsg = null
                                        onClearExternalError()
                                        onEmailSignUp(ign, ffUid, phone, email, password, referral, deviceId)
                                    }
                                )
                            }
                        }

                        Spacer(Modifier.height(16.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            HorizontalDivider(modifier = Modifier.weight(1f), color = palette.border)
                            Text(
                                text = s.orLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = palette.textMuted,
                                    fontWeight = FontWeight.Bold
                                ),
                                modifier = Modifier.padding(horizontal = 12.dp)
                            )
                            HorizontalDivider(modifier = Modifier.weight(1f), color = palette.border)
                        }

                        Spacer(Modifier.height(14.dp))

                        OutlinedButton(
                            onClick = { launchGoogleAuth() },
                            enabled = !isLoading,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, palette.borderBright),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("google_sign_in_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AccountCircle,
                                contentDescription = null,
                                tint = palette.textPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = if (isSignUpTab) s.signUpWithGoogle else s.continueWithGoogle,
                                style = MaterialTheme.typography.labelLarge.copy(color = palette.textPrimary),
                                maxLines = 1
                            )
                        }

                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = s.authFooterNote,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textMuted,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            Spacer(Modifier.height(18.dp))
        }
    }
}

@Composable
private fun AuthTrustChip(
    icon: ImageVector,
    label: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    val palette = FZTheme.palette
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = palette.surface.copy(alpha = 0.88f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.32f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(13.dp))
            Spacer(Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = palette.textPrimary,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun AuthStepPill(
    number: String,
    label: String,
    active: Boolean,
    modifier: Modifier = Modifier
) {
    val palette = FZTheme.palette
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (active) palette.primary.copy(alpha = 0.16f) else palette.surface,
        border = BorderStroke(1.dp, if (active) palette.primary.copy(alpha = 0.6f) else palette.border),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(if (active) palette.primary else palette.border),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = number,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = if (active) CreamWhite else palette.textMuted,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = if (active) palette.textPrimary else palette.textMuted,
                    fontWeight = FontWeight.SemiBold
                ),
                maxLines = 1
            )
        }
    }
}

@Composable
fun PlayerBindingScreen(
    email: String,
    isBusy: Boolean,
    isStaff: Boolean = false,
    onToggleLanguage: (Boolean) -> Unit = {},
    onOpenAdmin: () -> Unit = {},
    onSwitchAccount: () -> Unit = {},
    onSubmit: (ign: String, ffUid: String, phone: String, referral: String, deviceId: String) -> Unit
) {
    val s = LocalAppStrings.current
    val palette = FZTheme.palette
    val context = LocalContext.current
    val deviceId = remember { computePrivacySafeDeviceId(context) }

    var ign by remember { mutableStateOf("") }
    var ffUid by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var referral by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }

    val fieldColors = authFieldColors()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.obsidian)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp)
                .widthIn(max = 500.dp)
                .align(Alignment.TopCenter)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                FZLogoBadge(size = 44.dp)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(s.bindTitle, style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
                    Text(email, style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
                }
                LanguageTogglePill(isBangla = s.isBangla, onToggle = onToggleLanguage)
            }

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = EmeraldGreen.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, EmeraldGreen.copy(alpha = 0.45f)),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Rounded.CheckCircle, null, tint = EmeraldGreen, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(s.accountVerified, style = MaterialTheme.typography.labelSmall.copy(color = EmeraldGreen, fontWeight = FontWeight.Bold), maxLines = 1)
                    }
                }
                Text("→", color = palette.textMuted, fontWeight = FontWeight.Bold)
                AuthStepPill("2", s.gameProfileStep, active = true, modifier = Modifier.weight(1f))
            }

            if (isStaff) {
                Spacer(Modifier.height(14.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MoltenGold.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, MoltenGold.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.AdminPanelSettings, null, tint = MoltenGold, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(s.staffAccessTitle, style = MaterialTheme.typography.labelLarge.copy(color = MoltenGold))
                            Text(s.staffAccessSub, style = MaterialTheme.typography.labelSmall, color = palette.textPrimary)
                        }
                        Spacer(Modifier.width(8.dp))
                        OutlinedButton(
                            onClick = onOpenAdmin,
                            border = BorderStroke(1.dp, MoltenGold),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.minimumInteractiveComponentSize().testTag("binding_open_admin_button")
                        ) {
                            Text(s.open, color = MoltenGold, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MoltenGold.copy(alpha = 0.1f),
                border = BorderStroke(1.dp, MoltenGold.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = MoltenGold, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(
                        s.ignWarning,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textPrimary
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            OutlinedTextField(
                value = ign,
                onValueChange = { ign = it; localError = null },
                label = { Text(s.ignLabel) },
                placeholder = { Text(s.ignPlaceholder) },
                leadingIcon = { Icon(Icons.Rounded.SportsEsports, null, tint = palette.primary) },
                singleLine = true,
                colors = fieldColors,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("binding_ign_input")
            )
            Spacer(Modifier.height(12.dp))

            OutlinedTextField(
                value = ffUid,
                onValueChange = { input -> ffUid = input.filter { it.isDigit() }.take(15); localError = null },
                label = { Text(s.ffUidLabel) },
                placeholder = { Text(s.ffUidPlaceholder) },
                leadingIcon = { Icon(Icons.Rounded.Tag, null, tint = LiveCyan) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                colors = fieldColors,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("binding_uid_input")
            )
            Spacer(Modifier.height(12.dp))

            OutlinedTextField(
                value = phone,
                onValueChange = { input -> phone = input.filter { it.isDigit() || it == '+' }.take(15); localError = null },
                label = { Text(s.phoneLabel) },
                placeholder = { Text(s.phonePlaceholder) },
                leadingIcon = { Icon(Icons.Rounded.PhoneAndroid, null, tint = EmeraldGreen) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                colors = fieldColors,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("binding_phone_input")
            )
            Spacer(Modifier.height(12.dp))

            OutlinedTextField(
                value = referral,
                onValueChange = { referral = it.uppercase().take(20) },
                label = { Text(s.referralLabel) },
                placeholder = { Text(s.referralPlaceholder) },
                leadingIcon = { Icon(Icons.Rounded.CardGiftcard, null, tint = MoltenGold) },
                singleLine = true,
                colors = fieldColors,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(14.dp))

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = palette.surface,
                border = BorderStroke(1.dp, palette.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Fingerprint, contentDescription = null, tint = LiveCyan, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(s.deviceBoundTitle, style = MaterialTheme.typography.labelMedium, color = palette.textPrimary)
                        Text(deviceId, style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                    }
                    Spacer(Modifier.weight(1f))
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(EmeraldGreen)
                    )
                }
            }

            if (localError != null) {
                Spacer(Modifier.height(12.dp))
                Text(localError.orEmpty(), color = AlertRed, style = MaterialTheme.typography.bodySmall)
            }

            Spacer(Modifier.height(20.dp))

            FZGradientButton(
                text = if (isBusy) s.activatingWallet else s.createWalletEnter,
                enabled = !isBusy,
                onClick = {
                    when {
                        ign.trim().length < 2 -> localError = s.errIgnShort
                        !ffUid.matches(Regex("^\\d{5,15}$")) -> localError = s.errUidNumeric
                        !phone.matches(Regex("^\\+?\\d{10,15}$")) -> localError = s.errPhoneInvalid
                        else -> onSubmit(ign, ffUid, phone, referral, deviceId)
                    }
                },
                height = 52.dp,
                modifier = Modifier.fillMaxWidth(),
                tag = "binding_submit_button"
            )

            Spacer(Modifier.height(10.dp))
            TextButton(
                onClick = onSwitchAccount,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .minimumInteractiveComponentSize()
                    .testTag("binding_switch_account_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = palette.textMuted, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(s.useDifferentAccount, color = palette.textMuted, style = MaterialTheme.typography.labelMedium)
            }

            Spacer(Modifier.height(6.dp))
            Text(
                s.walletAutoCreateNote,
                style = MaterialTheme.typography.labelSmall,
                color = palette.textMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
