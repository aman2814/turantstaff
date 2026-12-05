package com.example.data

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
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
import com.google.firebase.FirebaseException
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthMissingActivityForRecaptchaException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

internal tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

internal fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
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
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onUnauthenticated()
        return
    }
    val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(true)
        .setServerClientId(clientId)
        .setAutoSelectEnabled(true)
        .build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleIdOption)
        .build()
    scope.launch {
        try {
            val cred = credentialManager.getCredential(context, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onUnauthenticated()
            }
        } catch (_: Exception) {
            onUnauthenticated()
        }
    }
}

fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope,
    onAuthCancelled: () -> Unit = {}
) {
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onAuthError("Google Sign-In configuration missing.")
        return
    }
    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()
    scope.launch {
        try {
            val activityContext = context.findActivity() ?: context
            val cred = credentialManager.getCredential(activityContext, request).credential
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
        } catch (e: Exception) {
            Log.e("Auth", "Google Sign-In failed", e)
            onAuthError(e.localizedMessage ?: "Google Sign-In failed. Please try again.")
        }
    }
}

fun sendIndianPhoneOtp(
    activity: Activity,
    tenDigitPhone: String,
    forceResendingToken: PhoneAuthProvider.ForceResendingToken? = null,
    onCodeSent: (verificationId: String, token: PhoneAuthProvider.ForceResendingToken) -> Unit,
    onAutoVerified: () -> Unit,
    onError: (String) -> Unit
) {
    val cleanDigits = tenDigitPhone.filter { it.isDigit() }
    if (cleanDigits.length != 10) {
        onError("Please enter a valid 10-digit Indian mobile number.")
        return
    }
    val fullNumber = "+91$cleanDigits"
    val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
        override fun onVerificationCompleted(credential: PhoneAuthCredential) {
            Firebase.auth.signInWithCredential(credential)
                .addOnSuccessListener {
                    onAutoVerified()
                }
                .addOnFailureListener { e ->
                    Log.w("Auth", "Auto-verification sign-in failed", e)
                    onError(mapPhoneAuthError(e))
                }
        }

        override fun onVerificationFailed(e: FirebaseException) {
            Log.w("Auth", "Phone verification failed: ${e.message}", e)
            onError(mapPhoneAuthError(e))
        }

        override fun onCodeSent(
            verificationId: String,
            token: PhoneAuthProvider.ForceResendingToken
        ) {
            onCodeSent(verificationId, token)
        }
    }

    val optionsBuilder = PhoneAuthOptions.newBuilder(Firebase.auth)
        .setPhoneNumber(fullNumber)
        .setTimeout(60L, TimeUnit.SECONDS)
        .setActivity(activity)
        .setCallbacks(callbacks)

    if (forceResendingToken != null) {
        optionsBuilder.setForceResendingToken(forceResendingToken)
    }

    PhoneAuthProvider.verifyPhoneNumber(optionsBuilder.build())
}

suspend fun verifyIndianPhoneOtp(
    verificationId: String,
    smsCode: String
): Result<Unit> = try {
    val credential = PhoneAuthProvider.getCredential(verificationId, smsCode.trim())
    Firebase.auth.signInWithCredential(credential).await()
    Result.success(Unit)
} catch (e: Exception) {
    Log.e("Auth", "OTP code sign-in failed", e)
    Result.failure(IllegalStateException(mapPhoneAuthError(e), e))
}

suspend fun signInWithEmail(
    email: String,
    password: String
): Result<Unit> = try {
    val cleanEmail = email.trim()
    require(cleanEmail.contains("@") && cleanEmail.contains(".")) {
        "Please enter a valid email address."
    }
    require(password.length >= 6) {
        "Password must be at least 6 characters."
    }
    Firebase.auth.signInWithEmailAndPassword(cleanEmail, password).await()
    Result.success(Unit)
} catch (e: Exception) {
    Log.w("Auth", "Email sign-in failed: ${e.message}", e)
    Result.failure(IllegalStateException(mapEmailAuthError(e), e))
}

suspend fun registerWithEmail(
    email: String,
    password: String
): Result<Unit> = try {
    val cleanEmail = email.trim()
    require(cleanEmail.contains("@") && cleanEmail.contains(".")) {
        "Please enter a valid email address."
    }
    require(password.length >= 6) {
        "Password must be at least 6 characters."
    }
    Firebase.auth.createUserWithEmailAndPassword(cleanEmail, password).await()
    Result.success(Unit)
} catch (e: Exception) {
    Log.w("Auth", "Email sign-up failed: ${e.message}", e)
    Result.failure(IllegalStateException(mapEmailAuthError(e), e))
}

internal fun mapEmailAuthError(e: Exception): String {
    if (e is IllegalArgumentException) {
        return e.message ?: "Please check your email and password."
    }
    if (e is FirebaseNetworkException) {
        return "No internet connection. Please check your network and try again."
    }
    if (e is FirebaseAuthWeakPasswordException) {
        return "Password is too weak. Please use at least 6 characters."
    }
    if (e is FirebaseAuthInvalidUserException) {
        return "No account found with this email. Switch to Create Account below."
    }
    if (e is FirebaseAuthUserCollisionException) {
        return "An account with this email already exists. Switch to Sign In."
    }
    if (e is FirebaseAuthException) {
        return when (e.errorCode) {
            "ERROR_INVALID_EMAIL" -> "Please enter a valid email address."
            "ERROR_WRONG_PASSWORD", "ERROR_INVALID_CREDENTIAL" ->
                "Incorrect email or password. If you are new, tap Create Account."
            "ERROR_USER_NOT_FOUND" ->
                "No account found with this email. Tap Create Account below."
            "ERROR_EMAIL_ALREADY_IN_USE" ->
                "This email is already registered. Tap Sign In instead."
            "ERROR_OPERATION_NOT_ALLOWED" ->
                "Email/Password login is not enabled yet. Please use Continue with Google above."
            "ERROR_TOO_MANY_REQUESTS" ->
                "Too many attempts. Please wait a moment or use Continue with Google."
            else -> e.localizedMessage?.takeIf { it.isNotBlank() }
                ?: "Email sign-in failed. Please try again."
        }
    }
    return e.localizedMessage?.takeIf { it.isNotBlank() }
        ?: "Email sign-in failed. Please try again."
}

internal fun mapPhoneAuthError(e: Exception): String {
    if (e is FirebaseNetworkException) {
        return "No internet connection. Please check your network and try again."
    }
    if (e is FirebaseTooManyRequestsException) {
        return "Too many OTP requests from this device. Please wait a few minutes or use Continue with Google above."
    }
    if (e is FirebaseAuthMissingActivityForRecaptchaException) {
        return "Could not launch verification check. Please reopen the screen or use Continue with Google above."
    }
    if (e is FirebaseAuthException) {
        return when (e.errorCode) {
            "ERROR_INVALID_PHONE_NUMBER" ->
                "Invalid mobile number. Please enter a valid 10-digit +91 number."
            "ERROR_INVALID_VERIFICATION_CODE" ->
                "Incorrect 6-digit OTP. Test numbers use 123456."
            "ERROR_SESSION_EXPIRED" ->
                "This OTP has expired. Tap Resend OTP to get a new code."
            "ERROR_QUOTA_EXCEEDED", "ERROR_TOO_MANY_REQUESTS" ->
                "Test OTP limit reached for now. Please use Continue with Google or Email above."
            "ERROR_OPERATION_NOT_ALLOWED" ->
                "Phone OTP is not enabled on this project. Please use Continue with Google or Email above."
            "ERROR_APP_NOT_AUTHORIZED", "ERROR_MISSING_CLIENT_IDENTIFIER", "ERROR_CAPTCHA_CHECK_FAILED" ->
                "Phone verification check could not complete on this device. Please use Continue with Google or Email above."
            else ->
                e.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: "Phone verification failed. Please use Continue with Google or Email above."
        }
    }
    if (e is FirebaseAuthInvalidCredentialsException) {
        return "Invalid phone number or OTP code. Please check and try again."
    }
    return e.localizedMessage?.takeIf { it.isNotBlank() }
        ?: "Phone verification failed. Please use Continue with Google or Email above."
}

fun signOutUser(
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
