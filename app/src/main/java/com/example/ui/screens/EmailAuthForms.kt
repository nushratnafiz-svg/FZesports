package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.LocalAppStrings
import com.example.data.bi
import com.example.ui.components.FZGradientButton
import com.example.ui.theme.AlertRed
import com.example.ui.theme.CreamWhite
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.FZTabularStyle
import com.example.ui.theme.FZTheme
import com.example.ui.theme.LiveCyan
import com.example.ui.theme.MoltenGold
import java.util.Locale

@Composable
internal fun authFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = FZTheme.palette.primary,
    unfocusedBorderColor = FZTheme.palette.border,
    focusedTextColor = FZTheme.palette.textPrimary,
    unfocusedTextColor = FZTheme.palette.textPrimary,
    focusedContainerColor = FZTheme.palette.surfaceElevated,
    unfocusedContainerColor = FZTheme.palette.surfaceElevated,
    cursorColor = FZTheme.palette.primary,
    focusedLabelColor = FZTheme.palette.primary,
    unfocusedLabelColor = FZTheme.palette.textMuted
)

internal data class PasswordStrengthState(
    val score: Int,
    val hasMinLen: Boolean,
    val hasLetterCase: Boolean,
    val hasDigit: Boolean,
    val hasSymbol: Boolean
)

internal fun evaluatePasswordStrength(password: String): PasswordStrengthState {
    val hasMinLen = password.length >= 8
    val hasLetterCase = password.any { it.isUpperCase() } && password.any { it.isLowerCase() }
    val hasDigit = password.any { it.isDigit() }
    val hasSymbol = password.any { !it.isLetterOrDigit() }
    val score = listOf(hasMinLen, hasLetterCase, hasDigit, hasSymbol).count { it }
    return PasswordStrengthState(
        score = score,
        hasMinLen = hasMinLen,
        hasLetterCase = hasLetterCase,
        hasDigit = hasDigit,
        hasSymbol = hasSymbol
    )
}

@Composable
internal fun EmailSignInForm(
    isLoading: Boolean,
    failedAttempts: Int = 0,
    cooldownRemainingSec: Long = 0L,
    onSignIn: (email: String, password: String) -> Unit,
    onForgotPassword: (email: String) -> Unit,
    onClearMessage: () -> Unit
) {
    val s = LocalAppStrings.current
    val bn = s.isBangla
    val palette = FZTheme.palette
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }

    val isLocked = cooldownRemainingSec > 0L
    val remainingBeforeLock = (5 - failedAttempts).coerceAtLeast(0)

    Column(modifier = Modifier.fillMaxWidth()) {
        // Active Cooldown Lockout Banner
        if (isLocked) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = AlertRed.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, AlertRed.copy(alpha = 0.65f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("signin_cooldown_banner")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Rounded.Timer, contentDescription = null, tint = AlertRed, modifier = Modifier.size(20.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = bi(bn, "নিরাপত্তা কুলডাউন সক্রিয়", "Security Cooldown Active"),
                            style = MaterialTheme.typography.labelLarge.copy(color = AlertRed, fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = bi(
                                bn,
                                "একাধিক ভুল চেষ্টার পর সাময়িকভাবে লক। আবার চেষ্টা করুন:",
                                "Temporarily locked after failed attempts. Retry in:"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textPrimary.copy(alpha = 0.85f)
                        )
                    }
                    Surface(shape = RoundedCornerShape(8.dp), color = AlertRed.copy(alpha = 0.28f)) {
                        Text(
                            text = String.format(Locale.US, "00:%02d", cooldownRemainingSec.coerceAtMost(99L)),
                            style = FZTabularStyle.copy(fontSize = 14.sp, color = CreamWhite, fontWeight = FontWeight.ExtraBold),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        } else if (failedAttempts in 2..4) {
            // Warning chip before lockout triggers
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MoltenGold.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, MoltenGold.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = MoltenGold, modifier = Modifier.size(16.dp))
                    Text(
                        text = bi(
                            bn,
                            "সতর্কতা: আর $remainingBeforeLock বার ভুল হলে কুলডাউন চালু হবে",
                            "$remainingBeforeLock attempt(s) left before security cooldown"
                        ),
                        style = MaterialTheme.typography.labelSmall.copy(color = MoltenGold, fontWeight = FontWeight.SemiBold)
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
        }

        OutlinedTextField(
            value = email,
            onValueChange = { email = it; onClearMessage() },
            label = { Text(s.emailLabel) },
            placeholder = { Text(s.emailPlaceholder) },
            leadingIcon = { Icon(Icons.Rounded.Email, null, tint = palette.primary) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            singleLine = true,
            enabled = !isLocked,
            colors = authFieldColors(),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("signin_email_input")
        )

        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            value = password,
            onValueChange = { password = it; onClearMessage() },
            label = { Text(s.passwordLabel) },
            placeholder = { Text(s.passwordPlaceholder) },
            leadingIcon = { Icon(Icons.Rounded.Lock, null, tint = palette.secondary) },
            trailingIcon = {
                IconButton(onClick = { showPassword = !showPassword }) {
                    Icon(
                        imageVector = if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                        contentDescription = if (showPassword) s.hidePassword else s.showPassword,
                        tint = palette.textMuted
                    )
                }
            },
            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            singleLine = true,
            enabled = !isLocked,
            colors = authFieldColors(),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("signin_password_input")
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(Icons.Rounded.Security, null, tint = EmeraldGreen.copy(alpha = 0.85f), modifier = Modifier.size(13.dp))
                Text(
                    text = bi(bn, "সুরক্ষিত লগইন", "Protected Auth"),
                    style = MaterialTheme.typography.labelSmall.copy(color = palette.textMuted, fontSize = 10.sp)
                )
            }
            TextButton(
                onClick = { onForgotPassword(email) },
                enabled = !isLoading,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("forgot_password_button")
            ) {
                Text(
                    text = s.forgotPassword,
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.primary
                )
            }
        }

        if (isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.surfaceElevated),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    color = palette.primary,
                    strokeWidth = 2.5.dp
                )
            }
        } else {
            FZGradientButton(
                text = if (isLocked) {
                    bi(bn, "লকড • ${cooldownRemainingSec}s অপেক্ষা করুন", "LOCKED • WAIT ${cooldownRemainingSec}s")
                } else {
                    s.signInBtn
                },
                enabled = !isLocked,
                leadingIcon = if (isLocked) Icons.Rounded.Timer else null,
                onClick = { onSignIn(email, password) },
                height = 52.dp,
                modifier = Modifier.fillMaxWidth(),
                tag = "email_sign_in_button"
            )
        }
    }
}

@Composable
internal fun EmailSignUpForm(
    isLoading: Boolean,
    onSignUp: (
        ign: String,
        ffUid: String,
        phone: String,
        email: String,
        password: String,
        confirmPassword: String,
        referral: String
    ) -> Unit,
    onClearMessage: () -> Unit
) {
    val s = LocalAppStrings.current
    val bn = s.isBangla
    val palette = FZTheme.palette
    var ign by remember { mutableStateOf("") }
    var ffUid by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var referral by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var showConfirm by remember { mutableStateOf(false) }

    val pwState = remember(password) { evaluatePasswordStrength(password) }
    val (strengthLabel, strengthColor) = when {
        password.isEmpty() -> "" to Color.Transparent
        pwState.score <= 1 -> bi(bn, "দুর্বল", "Weak") to AlertRed
        pwState.score == 2 -> bi(bn, "মাঝারি", "Fair") to MoltenGold
        pwState.score == 3 -> bi(bn, "ভালো", "Good") to LiveCyan
        else -> bi(bn, "শক্তিশালী", "Strong") to EmeraldGreen
    }
    val passwordsMatch = confirmPassword.isNotEmpty() && password == confirmPassword

    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
            value = ign,
            onValueChange = { ign = it; onClearMessage() },
            label = { Text(s.ignLabel) },
            placeholder = { Text(s.ignPlaceholder) },
            leadingIcon = { Icon(Icons.Rounded.SportsEsports, null, tint = palette.primary) },
            singleLine = true,
            colors = authFieldColors(),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().testTag("signup_ign_input")
        )

        OutlinedTextField(
            value = ffUid,
            onValueChange = { input -> ffUid = input.filter { it.isDigit() }.take(15); onClearMessage() },
            label = { Text(s.ffUidLabel) },
            placeholder = { Text(s.ffUidPlaceholder) },
            leadingIcon = { Icon(Icons.Rounded.Tag, null, tint = LiveCyan) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            colors = authFieldColors(),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().testTag("signup_uid_input")
        )

        OutlinedTextField(
            value = phone,
            onValueChange = { input -> phone = input.filter { it.isDigit() || it == '+' }.take(15); onClearMessage() },
            label = { Text(s.phoneLabel) },
            placeholder = { Text(s.phonePlaceholder) },
            leadingIcon = { Icon(Icons.Rounded.PhoneAndroid, null, tint = EmeraldGreen) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            singleLine = true,
            colors = authFieldColors(),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().testTag("signup_phone_input")
        )

        OutlinedTextField(
            value = email,
            onValueChange = { email = it; onClearMessage() },
            label = { Text("${s.emailLabel} *") },
            placeholder = { Text(s.emailPlaceholder) },
            leadingIcon = { Icon(Icons.Rounded.Email, null, tint = palette.primary) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            singleLine = true,
            colors = authFieldColors(),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().testTag("signup_email_input")
        )

        // Password + Upgraded 4-Segment Live Strength Meter + Requirement Chips
        Column {
            OutlinedTextField(
                value = password,
                onValueChange = { password = it; onClearMessage() },
                label = { Text(s.passwordCreateLabel) },
                placeholder = { Text(s.passwordCreatePlaceholder) },
                leadingIcon = { Icon(Icons.Rounded.Lock, null, tint = palette.secondary) },
                trailingIcon = {
                    IconButton(onClick = { showPassword = !showPassword }) {
                        Icon(
                            imageVector = if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = if (showPassword) s.hidePassword else s.showPassword,
                            tint = palette.textMuted
                        )
                    }
                },
                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                singleLine = true,
                colors = authFieldColors(),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("signup_password_input")
            )
            if (password.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = palette.surfaceElevated,
                    border = BorderStroke(1.dp, strengthColor.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth().testTag("password_strength_meter")
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            repeat(4) { idx ->
                                val segColor by animateColorAsState(
                                    targetValue = if (idx < pwState.score) strengthColor else palette.border,
                                    label = "pw_seg_$idx"
                                )
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(5.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(segColor)
                                )
                            }
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = strengthLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = strengthColor,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            PasswordRulePill(bi(bn, "৮+ অক্ষর", "8+ chars"), pwState.hasMinLen, Modifier.weight(1f))
                            PasswordRulePill("A–z", pwState.hasLetterCase, Modifier.weight(1f))
                            PasswordRulePill("0–9", pwState.hasDigit, Modifier.weight(1f))
                            PasswordRulePill("@#!", pwState.hasSymbol, Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        OutlinedTextField(
            value = confirmPassword,
            onValueChange = { confirmPassword = it; onClearMessage() },
            label = { Text(s.confirmPasswordLabel) },
            placeholder = { Text(s.confirmPasswordPlaceholder) },
            leadingIcon = { Icon(Icons.Rounded.Lock, null, tint = palette.secondary) },
            trailingIcon = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (passwordsMatch) {
                        Icon(Icons.Rounded.CheckCircle, null, tint = EmeraldGreen, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = { showConfirm = !showConfirm }) {
                        Icon(
                            imageVector = if (showConfirm) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = if (showConfirm) s.hidePassword else s.showPassword,
                            tint = palette.textMuted
                        )
                    }
                }
            },
            visualTransformation = if (showConfirm) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            singleLine = true,
            colors = authFieldColors(),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().testTag("signup_confirm_password_input")
        )

        OutlinedTextField(
            value = referral,
            onValueChange = { referral = it.uppercase().take(20) },
            label = { Text(s.referralLabel) },
            placeholder = { Text(s.referralPlaceholder) },
            leadingIcon = { Icon(Icons.Rounded.CardGiftcard, null, tint = palette.secondary) },
            singleLine = true,
            colors = authFieldColors(),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(4.dp))

        if (isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.surfaceElevated),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    color = palette.primary,
                    strokeWidth = 2.5.dp
                )
            }
        } else {
            FZGradientButton(
                text = s.createAccountBtn,
                onClick = {
                    onSignUp(ign, ffUid, phone, email, password, confirmPassword, referral)
                },
                height = 52.dp,
                modifier = Modifier.fillMaxWidth(),
                tag = "email_sign_up_button"
            )
        }
    }
}

@Composable
private fun PasswordRulePill(label: String, satisfied: Boolean, modifier: Modifier = Modifier) {
    val palette = FZTheme.palette
    val color = if (satisfied) EmeraldGreen else palette.textMuted
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(if (satisfied) EmeraldGreen.copy(alpha = 0.14f) else Color.Transparent)
            .padding(horizontal = 4.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = if (satisfied) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(11.dp)
        )
        Spacer(Modifier.width(3.dp))
        Text(
            text = label,
            style = FZTabularStyle.copy(
                fontSize = 9.5.sp,
                color = color,
                fontWeight = if (satisfied) FontWeight.Bold else FontWeight.Medium
            ),
            maxLines = 1
        )
    }
}
