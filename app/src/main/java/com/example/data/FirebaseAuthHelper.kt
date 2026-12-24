package com.example.data

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.GetCredentialProviderConfigurationException
import androidx.credentials.exceptions.GetCredentialUnsupportedException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import java.security.MessageDigest

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * Returns the running APK's SHA-1 signing certificate fingerprint (uppercase, colon-separated)
 * for runtime diagnostics when Google Sign-In fails on device.
 */
@Suppress("DEPRECATION")
fun getAppSigningSha1(context: Context): String {
    return try {
        val pm = context.packageManager
        val pkgName = context.packageName
        val certBytes: ByteArray? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val info = pm.getPackageInfo(pkgName, PackageManager.GET_SIGNING_CERTIFICATES)
            val signingInfo = info.signingInfo
            val sig = if (signingInfo?.hasMultipleSigners() == true) {
                signingInfo.apkContentsSigners.firstOrNull()
            } else {
                signingInfo?.signingCertificateHistory?.firstOrNull()
            }
            sig?.toByteArray()
        } else {
            val info = pm.getPackageInfo(pkgName, PackageManager.GET_SIGNATURES)
            info.signatures?.firstOrNull()?.toByteArray()
        }
        if (certBytes == null) {
            "UNKNOWN"
        } else {
            val digest = MessageDigest.getInstance("SHA-1").digest(certBytes)
            digest.joinToString(":") { "%02X".format(it) }
        }
    } catch (e: Exception) {
        Log.w("Auth", "Could not read app SHA-1: ${e.message}")
        "ERROR"
    }
}

private fun formatAuthDiagnostic(
    context: Context,
    friendlyMessage: String,
    technicalDetail: String,
): String {
    val sha1 = getAppSigningSha1(context)
    val pkg = context.packageName
    return buildString {
        append(friendlyMessage)
        append("\n\nতথ্য: ")
        append(technicalDetail.ifBlank { "No detail" })
        append("\nPackage: ")
        append(pkg)
        append("\nSHA-1: ")
        append(sha1)
    }
}

fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit,
    scope: CoroutineScope,
) {
    if (Firebase.auth.currentUser != null) {
        onAuthSuccess()
        return
    }
    val activity = context.findActivity() ?: run {
        onUnauthenticated()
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
            val response = withTimeoutOrNull(4_000L) {
                credentialManager.getCredential(activity, request)
            }
            val cred = response?.credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                withTimeout(20_000L) {
                    Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                }
                onAuthSuccess()
            } else {
                onUnauthenticated()
            }
        } catch (e: TimeoutCancellationException) {
            Log.w("Auth", "Auto sign-in timed out: ${e.message}")
            onUnauthenticated()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.d("Auth", "Auto sign-in skipped: ${e::class.simpleName} ${e.message}")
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
    onStatusChange: (String) -> Unit = {},
    onAuthCancelled: (String?) -> Unit = {},
) {
    val activity = context.findActivity() ?: run {
        onAuthError(
            formatAuthDiagnostic(
                context,
                "সাইন-ইন শুরু করা যায়নি (অ্যাক্টিভিটি পাওয়া যায়নি)।",
                "ActivityContextNull",
            )
        )
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (e: Exception) {
        onAuthError(
            formatAuthDiagnostic(
                context,
                "Google Sign-In কনফিগারেশন পাওয়া যায়নি।",
                "Missing default_web_client_id: ${e.message}",
            )
        )
        return
    }
    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()
    onStatusChange("Google অ্যাকাউন্ট নির্বাচন করুন...")
    scope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                onStatusChange("Firebase-এ যাচাই হচ্ছে...")
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                withTimeout(25_000L) {
                    Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                }
                onAuthSuccess()
            } else {
                onAuthError(
                    formatAuthDiagnostic(
                        context,
                        "অপ্রত্যাশিত লগইন তথ্য পাওয়া গেছে।",
                        "CredentialType=${cred.type}",
                    )
                )
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w("Auth", "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
            val msg = e.message.orEmpty()
            val detail = "${e.type}: ${msg.ifBlank { "cancelled/dismissed" }}"
            val isLikelyConfigError = msg.contains("28444") ||
                msg.contains("DEVELOPER_ERROR", ignoreCase = true) ||
                msg.contains("developer console", ignoreCase = true) ||
                msg.contains("reauth", ignoreCase = true) ||
                msg.contains("[16]") ||
                msg.contains("[10]")
            val friendly = if (isLikelyConfigError) {
                "Google লগইন কনফিগারেশন সমস্যার কারণে বন্ধ হয়েছে।"
            } else {
                "Google লগইন বাতিল হয়েছে বা সম্পন্ন হয়নি। আবার চেষ্টা করুন।"
            }
            onAuthCancelled(formatAuthDiagnostic(context, friendly, detail))
        } catch (e: NoCredentialException) {
            Log.e("Auth", "No Google credential available: ${e.message}", e)
            onAuthError(
                formatAuthDiagnostic(
                    context,
                    "ফোনে কোনো Google অ্যাকাউন্ট পাওয়া যায়নি। সেটিংস থেকে Google অ্যাকাউন্ট যোগ করুন।",
                    "${e.type}: ${e.message}",
                )
            )
        } catch (e: GetCredentialProviderConfigurationException) {
            Log.e("Auth", "Credential provider misconfigured: ${e.message}", e)
            onAuthError(
                formatAuthDiagnostic(
                    context,
                    "এই ফোনের Google Play Services আপডেট বা সক্রিয় করা প্রয়োজন।",
                    "${e.type}: ${e.message}",
                )
            )
        } catch (e: GetCredentialUnsupportedException) {
            Log.e("Auth", "Credential Manager unsupported: ${e.message}", e)
            onAuthError(
                formatAuthDiagnostic(
                    context,
                    "এই ডিভাইসে Google সাইন-ইন সার্ভিস সাপোর্ট করছে না।",
                    "${e.type}: ${e.message}",
                )
            )
        } catch (e: GetCredentialException) {
            Log.e("Auth", "GetCredentialException: ${e.type} - ${e.message}", e)
            onAuthError(
                formatAuthDiagnostic(
                    context,
                    "Google লগইন চালু করতে সমস্যা হয়েছে।",
                    "${e.type}: ${e.message}",
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e("Auth", "Firebase signInWithCredential timed out", e)
            onAuthError(
                formatAuthDiagnostic(
                    context,
                    "ইন্টারনেট ধীর হওয়ার কারণে লগইনে সময় শেষ হয়েছে। আবার চেষ্টা করুন।",
                    "FirebaseAuthTimeout(25s)",
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseNetworkException) {
            Log.e("Auth", "Firebase network error", e)
            onAuthError(
                formatAuthDiagnostic(
                    context,
                    "ইন্টারনেট সংযোগ পাওয়া যাচ্ছে না। নেটওয়ার্ক চালু করে আবার চেষ্টা করুন।",
                    "FirebaseNetworkException: ${e.message}",
                )
            )
        } catch (e: FirebaseAuthException) {
            Log.e("Auth", "FirebaseAuthException: ${e.errorCode} - ${e.message}", e)
            onAuthError(
                formatAuthDiagnostic(
                    context,
                    "Firebase লগইন যাচাইয়ে সমস্যা হয়েছে।",
                    "FirebaseAuthException(${e.errorCode}): ${e.message}",
                )
            )
        } catch (e: Exception) {
            Log.e("Auth", "Google Sign-In failed", e)
            onAuthError(
                formatAuthDiagnostic(
                    context,
                    "লগইন ব্যর্থ হয়েছে, আবার চেষ্টা করুন।",
                    "${e::class.simpleName}: ${e.localizedMessage ?: e.message}",
                )
            )
        }
    }
}

fun performSignOut(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onSignOutComplete: () -> Unit = {},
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
