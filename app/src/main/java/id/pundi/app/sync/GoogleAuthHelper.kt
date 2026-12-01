package id.pundi.app.sync

import android.app.Activity
import android.content.Context
import android.content.Intent
import androidx.activity.result.IntentSenderRequest
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

sealed interface DriveAuthOutcome {
    data class Token(val accessToken: String) : DriveAuthOutcome
    data class NeedsConsent(val intentSenderRequest: IntentSenderRequest) : DriveAuthOutcome
    data class Error(val message: String) : DriveAuthOutcome
}

object GoogleAuthHelper {
    private const val SCOPE_DRIVE_APPDATA = "https://www.googleapis.com/auth/drive.appdata"

    suspend fun requestAccessToken(context: Context): DriveAuthOutcome =
        suspendCancellableCoroutine { cont ->
            val request = AuthorizationRequest.Builder()
                .setRequestedScopes(listOf(Scope(SCOPE_DRIVE_APPDATA)))
                .build()

            Identity.getAuthorizationClient(context)
                .authorize(request)
                .addOnSuccessListener { result ->
                    if (!cont.isActive) return@addOnSuccessListener
                    val pending = result.pendingIntent
                    if (result.hasResolution() && pending != null) {
                        cont.resume(
                            DriveAuthOutcome.NeedsConsent(
                                IntentSenderRequest.Builder(pending).build()
                            )
                        )
                    } else {
                        val token = result.accessToken
                        if (!token.isNullOrBlank()) {
                            cont.resume(DriveAuthOutcome.Token(token))
                        } else {
                            cont.resume(DriveAuthOutcome.Error("Token akses Google Drive kosong."))
                        }
                    }
                }
                .addOnFailureListener { err ->
                    if (!cont.isActive) return@addOnFailureListener
                    cont.resume(
                        DriveAuthOutcome.Error(
                            err.localizedMessage ?: "Gagal terhubung ke Google Play Services."
                        )
                    )
                }
        }

    fun extractTokenFromResult(activity: Activity, resultCode: Int, data: Intent?): Result<String> {
        if (resultCode != Activity.RESULT_OK || data == null) {
            return Result.failure(IllegalStateException("Izin Google Drive dibatalkan."))
        }
        return runCatching {
            val authResult = Identity.getAuthorizationClient(activity)
                .getAuthorizationResultFromIntent(data)
            authResult.accessToken?.takeIf { it.isNotBlank() }
                ?: error("Token akses Google Drive tidak diterima.")
        }
    }
}
