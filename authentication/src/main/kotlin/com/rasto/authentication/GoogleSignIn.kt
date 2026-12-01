package com.rasto.authentication

import android.content.Context
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException

sealed class GoogleSignInError(message: String) : Exception(message) {
    class Cancelled : GoogleSignInError("Giriş iptal edildi")
    class NoAccount : GoogleSignInError("Cihazda kullanılabilir Google hesabı bulunamadı")
    class NotConfigured : GoogleSignInError("Google giriş ayarı (Web Client ID) bu APK'ya eklenmemiş")
    class Failed(detail: String) : GoogleSignInError("Google girişi başarısız: $detail")
}

/** Google Credential Manager ile "Google ile oturum aç" akışı. Yalnızca ID token döner. */
class GoogleSignInClient(private val webClientId: String) {

    val isConfigured: Boolean get() = webClientId.isNotBlank()

    /** @param activityContext Bir Activity context'i olmalıdır (alt sayfa UI'ı için). */
    suspend fun requestIdToken(activityContext: Context): String {
        if (!isConfigured) throw GoogleSignInError.NotConfigured()
        val option = GetSignInWithGoogleOption.Builder(webClientId).build()
        val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
        val result = try {
            CredentialManager.create(activityContext).getCredential(activityContext, request)
        } catch (e: GetCredentialCancellationException) {
            throw GoogleSignInError.Cancelled()
        } catch (e: NoCredentialException) {
            throw GoogleSignInError.NoAccount()
        } catch (e: GetCredentialException) {
            throw GoogleSignInError.Failed(e.type)
        }
        val credential = result.credential
        if (credential is CustomCredential &&
            credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            return try {
                GoogleIdTokenCredential.createFrom(credential.data).idToken
            } catch (e: GoogleIdTokenParsingException) {
                throw GoogleSignInError.Failed("token okunamadı")
            }
        }
        throw GoogleSignInError.Failed("beklenmeyen kimlik türü")
    }

    suspend fun clearState(context: Context) {
        runCatching { CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest()) }
    }
}
