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
import com.google.firebase.auth.FirebaseAuthMissingActivityForRecaptchaException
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

internal fun mapPhoneAuthError(e: Exception): String {
    if (e is FirebaseNetworkException) {
        return "No internet connection. Please check your network and try again."
    }
    if (e is FirebaseTooManyRequestsException) {
        return "Too many OTP requests from this device. Please wait a few minutes or use Sign in with Google below."
    }
    if (e is FirebaseAuthMissingActivityForRecaptchaException) {
        return "Could not launch verification check. Please reopen the screen or use Sign in with Google below."
    }
    if (e is FirebaseAuthException) {
        return when (e.errorCode) {
            "ERROR_INVALID_PHONE_NUMBER" ->
                "Invalid mobile number. Please enter a valid 10-digit +91 number."
            "ERROR_INVALID_VERIFICATION_CODE" ->
                "Incorrect 6-digit OTP. Please check your SMS and try again."
            "ERROR_SESSION_EXPIRED" ->
                "This OTP has expired. Tap Resend OTP to get a new code."
            "ERROR_QUOTA_EXCEEDED", "ERROR_TOO_MANY_REQUESTS" ->
                "SMS OTP limit reached for now. Please wait a few minutes or use Sign in with Google below."
            "ERROR_OPERATION_NOT_ALLOWED" ->
                "Phone OTP sign-in is not enabled on this project yet. Please use Sign in with Google below."
            "ERROR_APP_NOT_AUTHORIZED", "ERROR_MISSING_CLIENT_IDENTIFIER", "ERROR_CAPTCHA_CHECK_FAILED" ->
                "Phone verification check could not complete on this device. Please try again or use Sign in with Google below."
            else ->
                e.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: "Phone verification failed. Please try again or use Sign in with Google below."
        }
    }
    if (e is FirebaseAuthInvalidCredentialsException) {
        return "Invalid phone number or OTP code. Please check and try again."
    }
    return e.localizedMessage?.takeIf { it.isNotBlank() }
        ?: "Phone verification failed. Please try again or use Sign in with Google below."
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
