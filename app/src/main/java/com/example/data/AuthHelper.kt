package com.example.data

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.provider.Settings
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.security.MessageDigest

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@SuppressLint("HardwareIds")
fun computePrivacySafeDeviceId(context: Context): String {
    val raw = try {
        Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID) ?: "unknown"
    } catch (_: Exception) {
        "unknown"
    }
    val digest = MessageDigest.getInstance("SHA-256").digest("fz_esports:$raw".toByteArray())
    return "dev_" + digest.take(8).joinToString("") { "%02x".format(it) }
}

private fun mapAuthError(e: Exception, isBangla: Boolean): String = when (e) {
    is FirebaseAuthInvalidUserException -> bi(
        isBangla,
        "এই ইমেইলে কোনো অ্যাকাউন্ট পাওয়া যায়নি। অনুগ্রহ করে আগে নতুন অ্যাকাউন্ট তৈরি করুন।",
        "No account found with this email. Please create an account first."
    )
    is FirebaseAuthInvalidCredentialsException -> bi(
        isBangla,
        "ইমেইল বা পাসওয়ার্ড ভুল হয়েছে। অনুগ্রহ করে যাচাই করে আবার চেষ্টা করুন।",
        "Incorrect email or password. Please check and try again."
    )
    is FirebaseAuthUserCollisionException -> bi(
        isBangla,
        "এই ইমেইলে আগে থেকেই অ্যাকাউন্ট আছে। অনুগ্রহ করে সাইন ইন করুন।",
        "An account already exists with this email. Please sign in instead."
    )
    is FirebaseAuthWeakPasswordException -> bi(
        isBangla,
        "পাসওয়ার্ডটি খুবই দুর্বল। কমপক্ষে 6 অক্ষর, বর্ণ ও সংখ্যা ব্যবহার করুন।",
        "Password is too weak. Use at least 6 characters with letters & numbers."
    )
    is FirebaseAuthException -> when (e.errorCode) {
        "ERROR_OPERATION_NOT_ALLOWED" -> bi(
            isBangla,
            "Firebase Console-এ Email/Password সাইন-ইন এখনও চালু করা হয়নি। Authentication → Sign-in method থেকে চালু করুন।",
            "Email/Password sign-in is not enabled in Firebase Console yet. Enable it under Authentication → Sign-in method."
        )
        "ERROR_TOO_MANY_REQUESTS" -> bi(
            isBangla,
            "অনেকবার চেষ্টা করা হয়েছে। একটু অপেক্ষা করে আবার চেষ্টা করুন।",
            "Too many attempts. Please wait a moment and try again."
        )
        "ERROR_NETWORK_REQUEST_FAILED" -> bi(
            isBangla,
            "নেটওয়ার্ক সমস্যা। ইন্টারনেট সংযোগ যাচাই করে আবার চেষ্টা করুন।",
            "Network error. Check your internet connection and try again."
        )
        else -> e.localizedMessage ?: bi(isBangla, "লগইন ব্যর্থ হয়েছে। আবার চেষ্টা করুন।", "Authentication failed. Please try again.")
    }
    else -> e.localizedMessage ?: bi(isBangla, "লগইন ব্যর্থ হয়েছে। আবার চেষ্টা করুন।", "Authentication failed. Please try again.")
}

fun signInWithEmail(
    email: String,
    password: String,
    isBangla: Boolean = true,
    scope: CoroutineScope,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    onCredentialFailure: (() -> Unit)? = null
) {
    val cleanEmail = email.trim()
    if (!android.util.Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
        onAuthError(bi(isBangla, "সঠিক Gmail বা ইমেইল ঠিকানা লিখুন।", "Enter a valid Gmail or email address."))
        return
    }
    if (password.isBlank()) {
        onAuthError(bi(isBangla, "আপনার পাসওয়ার্ড লিখুন।", "Enter your password."))
        return
    }
    scope.launch {
        try {
            Firebase.auth.signInWithEmailAndPassword(cleanEmail, password).await()
            onAuthSuccess()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("Auth", "Email sign-in failed", e)
            val isCredError = e is FirebaseAuthInvalidCredentialsException ||
                e is FirebaseAuthInvalidUserException ||
                (e is FirebaseAuthException && e.errorCode in setOf(
                    "ERROR_WRONG_PASSWORD",
                    "ERROR_INVALID_CREDENTIAL",
                    "ERROR_USER_NOT_FOUND",
                    "ERROR_INVALID_EMAIL"
                ))
            if (isCredError) {
                onCredentialFailure?.invoke()
            }
            onAuthError(mapAuthError(e, isBangla))
        }
    }
}

fun signUpWithEmail(
    context: Context,
    email: String,
    password: String,
    ign: String,
    ffUid: String,
    phone: String,
    referralCode: String,
    deviceId: String,
    isBangla: Boolean = true,
    scope: CoroutineScope,
    onAuthStartingProfile: () -> Unit,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit
) {
    val cleanEmail = email.trim()
    val cleanIgn = ign.trim()
    val cleanUid = ffUid.trim()
    val cleanPhone = phone.trim()

    when {
        cleanIgn.length !in 2..30 -> {
            onAuthError(bi(isBangla, "আপনার সঠিক Free Fire IGN লিখুন (2–30 অক্ষর)।", "Enter your exact Free Fire IGN (2–30 characters)."))
            return
        }
        !cleanUid.matches(Regex("^\\d{5,15}$")) -> {
            onAuthError(bi(isBangla, "Free Fire গেম UID শুধু সংখ্যা হতে হবে (5–15 ডিজিট)।", "Free Fire Game UID must be numeric (5–15 digits)."))
            return
        }
        !cleanPhone.matches(Regex("^\\+?\\d{10,15}$")) -> {
            onAuthError(bi(isBangla, "সঠিক মোবাইল নম্বর লিখুন (10–15 ডিজিট)।", "Enter a valid mobile number (10–15 digits)."))
            return
        }
        !android.util.Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches() -> {
            onAuthError(bi(isBangla, "সঠিক Gmail বা ইমেইল ঠিকানা লিখুন।", "Enter a valid Gmail or email address."))
            return
        }
        password.length < 6 -> {
            onAuthError(bi(isBangla, "পাসওয়ার্ড কমপক্ষে 6 অক্ষরের হতে হবে।", "Password must be at least 6 characters."))
            return
        }
    }

    scope.launch {
        onAuthStartingProfile()
        try {
            Firebase.auth.createUserWithEmailAndPassword(cleanEmail, password).await()
            val dbId = context.applicationContext.getString(R.string.firestore_database_id)
            val repo = FZRepository(FirebaseFirestore.getInstance(dbId))
            val saveResult = repo.savePlayerBinding(
                ign = cleanIgn,
                ffUid = cleanUid,
                phone = cleanPhone,
                referralCodeInput = referralCode,
                deviceId = deviceId
            )
            saveResult.onSuccess {
                onAuthSuccess()
            }.onFailure { err ->
                onAuthError(
                    err.localizedMessage ?: bi(
                        isBangla,
                        "অ্যাকাউন্ট তৈরি হয়েছে, অনুগ্রহ করে Free Fire প্রোফাইল সম্পূর্ণ করুন।",
                        "Account created, please finish your Free Fire profile."
                    )
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("Auth", "Email sign-up failed", e)
            onAuthError(mapAuthError(e, isBangla))
        }
    }
}

fun sendPasswordReset(
    email: String,
    isBangla: Boolean = true,
    scope: CoroutineScope,
    onSent: () -> Unit,
    onError: (String) -> Unit
) {
    val cleanEmail = email.trim()
    if (!android.util.Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
        onError(
            bi(
                isBangla,
                "পাসওয়ার্ড রিসেট করতে আগে আপনার Gmail / ইমেইল ঠিকানা লিখুন।",
                "Enter your Gmail / email address first to reset your password."
            )
        )
        return
    }
    scope.launch {
        try {
            Firebase.auth.sendPasswordResetEmail(cleanEmail).await()
            onSent()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            onError(mapAuthError(e, isBangla))
        }
    }
}

private fun resolveDefaultWebClientId(context: Context): String? {
    val resId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
    if (resId == 0) return null
    return try {
        context.getString(resId).trim().takeIf { it.isNotBlank() }
    } catch (_: Exception) {
        null
    }
}

fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit,
    scope: CoroutineScope
) {
    if (Firebase.auth.currentUser != null) {
        onAuthSuccess()
        return
    }
    val activity = context.findActivity() ?: run {
        onUnauthenticated()
        return
    }
    val clientId = resolveDefaultWebClientId(context) ?: run {
        onUnauthenticated()
        return
    }
    val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(true)
        .setServerClientId(clientId)
        .setAutoSelectEnabled(true)
        .build()
    val request = GetCredentialRequest.Builder().addCredentialOption(googleIdOption).build()
    scope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onUnauthenticated()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            onUnauthenticated()
        }
    }
}

fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    onAuthCancelled: () -> Unit = {}
) {
    val activity = context.findActivity() ?: run {
        onAuthError("Unable to launch Google Sign-In without an Activity context")
        return
    }
    val clientId = resolveDefaultWebClientId(context) ?: run {
        onAuthError(context.getString(R.string.error_missing_client_id))
        return
    }
    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder().addCredentialOption(signInOption).build()
    scope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onAuthError("Unexpected credential type returned.")
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w("Auth", "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
            onAuthCancelled()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("Auth", "Google Sign-In failed", e)
            onAuthError(e.localizedMessage ?: "Sign in failed")
        }
    }
}

fun signOutFromApp(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onSignOutComplete: () -> Unit = {}
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w("Auth", "Failed to clear credential state: ${e.message}")
            } finally {
                Firebase.auth.signOut()
                onSignOutComplete()
            }
        }
    }
}
