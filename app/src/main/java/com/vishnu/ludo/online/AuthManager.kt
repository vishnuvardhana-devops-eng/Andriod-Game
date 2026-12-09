package com.vishnu.ludo.online

import android.app.Activity
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import kotlinx.coroutines.tasks.await
import java.util.concurrent.TimeUnit

data class OnlineUser(val uid: String, val name: String?, val phone: String?, val isGuest: Boolean, val email: String? = null)

sealed interface PhoneStep {
    data object EnterNumber : PhoneStep
    data object Sending : PhoneStep
    data class EnterCode(val number: String, val verificationId: String, val token: PhoneAuthProvider.ForceResendingToken?) : PhoneStep
    data object Verifying : PhoneStep
}

/**
 * Sign-in with Google (Credential Manager), mobile number (SMS one-time code) or as a guest, via Firebase Auth.
 * If the app was built without a Firebase config, [available] is false and online features explain why.
 */
class AuthManager(private val context: Context) {

    companion object {
        /**
         * Mobile-number sign-in needs Firebase's paid Blaze plan for real SMS. Keep it hidden until that is
         * switched on in the Firebase console (Authentication → Sign-in method → Phone), then set this to true.
         */
        const val PHONE_SIGN_IN = false
    }

    val available: Boolean = runCatching {
        FirebaseApp.getApps(context).isNotEmpty() || FirebaseApp.initializeApp(context) != null
    }.getOrDefault(false)

    private val auth: FirebaseAuth? = if (available) FirebaseAuth.getInstance() else null

    var user by mutableStateOf(auth?.currentUser?.toOnline())
        private set
    var phoneStep by mutableStateOf<PhoneStep>(PhoneStep.EnterNumber)
        private set
    var error by mutableStateOf<String?>(null)
    var busy by mutableStateOf(false)
        private set

    init {
        auth?.addAuthStateListener { user = it.currentUser?.toOnline() }
    }

    private fun com.google.firebase.auth.FirebaseUser.toOnline() =
        OnlineUser(uid, displayName?.takeIf { it.isNotBlank() }, phoneNumber, isAnonymous, email)

    private val webClientId: String?
        get() {
            val id = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
            return if (id != 0) context.getString(id) else null
        }

    suspend fun signInWithGoogle(activity: Activity) {
        val a = auth ?: return
        val clientId = webClientId ?: run { error = "Google sign-in isn't set up for this build."; return }
        busy = true; error = null
        try {
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(GetSignInWithGoogleOption.Builder(clientId).build())
                .build()
            val result = CredentialManager.create(activity).getCredential(activity, request)
            val cred = result.credential
            if (cred is CustomCredential && cred.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val google = GoogleIdTokenCredential.createFrom(cred.data)
                a.signInWithCredential(GoogleAuthProvider.getCredential(google.idToken, null)).await()
            } else {
                error = "Unexpected sign-in response. Please try again."
            }
        } catch (e: GetCredentialCancellationException) {
            // Closing the picker looks the same as a rejected account (e.g. a SHA-1 / OAuth client mismatch),
            // so don't stay silent: log it and tell the person what to try.
            android.util.Log.w("AuthManager", "Google sign-in cancelled: ${e.type} ${e.message}", e)
            error = "Google sign-in was cancelled or blocked. If you picked an account and came back here, " +
                "please try again in a few minutes. (${e.javaClass.simpleName})"
        } catch (e: Exception) {
            android.util.Log.e("AuthManager", "Google sign-in failed", e)
            error = "Google sign-in failed: ${e.javaClass.simpleName}: ${e.message ?: "no details"}"
        } finally {
            busy = false
        }
    }

    suspend fun signInAsGuest() {
        val a = auth ?: return
        busy = true; error = null
        try { a.signInAnonymously().await() } catch (e: Exception) { error = friendly(e) } finally { busy = false }
    }

    /** Sends an SMS code to [number] (E.164, e.g. +919876543210). */
    fun sendCode(activity: Activity, number: String, resend: PhoneAuthProvider.ForceResendingToken? = null) {
        val a = auth ?: return
        error = null
        phoneStep = PhoneStep.Sending
        val options = PhoneAuthOptions.newBuilder(a)
            .setPhoneNumber(number)
            .setTimeout(60L, TimeUnit.SECONDS)
            .setActivity(activity)
            .setCallbacks(object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
                override fun onVerificationCompleted(credential: PhoneAuthCredential) {
                    // Instant verification / auto-read of the SMS.
                    phoneStep = PhoneStep.Verifying
                    a.signInWithCredential(credential).addOnCompleteListener {
                        if (!it.isSuccessful) { error = friendly(it.exception); phoneStep = PhoneStep.EnterNumber }
                    }
                }

                override fun onVerificationFailed(e: FirebaseException) {
                    error = friendly(e)
                    phoneStep = PhoneStep.EnterNumber
                }

                override fun onCodeSent(id: String, token: PhoneAuthProvider.ForceResendingToken) {
                    phoneStep = PhoneStep.EnterCode(number, id, token)
                }
            })
        if (resend != null) options.setForceResendingToken(resend)
        PhoneAuthProvider.verifyPhoneNumber(options.build())
    }

    suspend fun verifyCode(code: String) {
        val a = auth ?: return
        val step = phoneStep as? PhoneStep.EnterCode ?: return
        busy = true; error = null
        try {
            a.signInWithCredential(PhoneAuthProvider.getCredential(step.verificationId, code)).await()
        } catch (e: Exception) {
            error = "That code didn't work. Check it and try again."
        } finally {
            busy = false
        }
    }

    fun backToNumber() { phoneStep = PhoneStep.EnterNumber; error = null }

    /**
     * Permanently deletes the signed-in account. Google requires recent sign-in for this, so a Google
     * account is asked to confirm with the account picker first. Returns an error message, or null on success.
     */
    suspend fun deleteAccount(activity: Activity): String? {
        val a = auth ?: return "Not signed in."
        val u = a.currentUser ?: return "Not signed in."
        busy = true; error = null
        return try {
            try {
                u.delete().await()
            } catch (e: com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException) {
                val clientId = webClientId ?: throw e
                val request = GetCredentialRequest.Builder()
                    .addCredentialOption(GetSignInWithGoogleOption.Builder(clientId).build())
                    .build()
                val cred = CredentialManager.create(activity).getCredential(activity, request).credential
                if (cred !is CustomCredential || cred.type != GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) throw e
                val google = GoogleIdTokenCredential.createFrom(cred.data)
                u.reauthenticate(GoogleAuthProvider.getCredential(google.idToken, null)).await()
                u.delete().await()
            }
            phoneStep = PhoneStep.EnterNumber
            null
        } catch (_: GetCredentialCancellationException) {
            "Account not deleted."
        } catch (e: Exception) {
            friendly(e)
        } finally {
            busy = false
        }
    }

    /** Signs out and forgets the chosen Google account, so the next sign-in shows the account picker again. */
    suspend fun signOut() {
        auth?.signOut()
        phoneStep = PhoneStep.EnterNumber
        runCatching {
            CredentialManager.create(context).clearCredentialState(androidx.credentials.ClearCredentialStateRequest())
        }
    }

    private fun friendly(e: Throwable?): String {
        val msg = e?.message.orEmpty()
        return when {
            "network" in msg.lowercase() -> "No internet connection. Please check and try again."
            "invalid format" in msg.lowercase() || "TOO_SHORT" in msg || "TOO_LONG" in msg -> "That phone number doesn't look right."
            "quota" in msg.lowercase() || "too many" in msg.lowercase() -> "Too many attempts. Please wait a bit and try again."
            msg.isNotBlank() -> msg
            else -> "Something went wrong. Please try again."
        }
    }
}
