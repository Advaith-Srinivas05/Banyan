package io.github.advaithsrinivas05.banyan.data.backup

import android.accounts.Account
import android.content.Context
import android.content.Intent
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.AuthorizationResult
import com.google.android.gms.auth.api.identity.ClearTokenRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import com.google.android.gms.tasks.Task
import com.google.android.gms.tasks.Tasks
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.ExecutionException
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runInterruptible

/** Only the files Banyan itself made. */
private const val SCOPE = "https://www.googleapis.com/auth/drive.file"

/** Signs in to Google for Drive, through Google Play services. Open because unit tests don't have those. */
open class DriveAccess
@Inject
constructor(@ApplicationContext private val context: Context) {
    private val client by lazy { Identity.getAuthorizationClient(context) }

    /** Asks for a sign-in with an account the person picks. The result may hold a page to show them first. */
    suspend fun ask(): AuthorizationResult =
        client.authorize(request().setPrompt(AuthorizationRequest.Prompt.SELECT_ACCOUNT).build()).result()

    /** The answer that page gave. */
    fun answer(data: Intent): AuthorizationResult = client.getAuthorizationResultFromIntent(data)

    /** What [result] allows Banyan to use. */
    fun token(result: AuthorizationResult): String =
        result.accessToken?.takeIf { SCOPE in result.grantedScopes } ?: throw DriveProblem.NotAllowed()

    /** A token for [account], without showing anything. */
    open suspend fun token(account: String): String {
        val result = client.authorize(request().setAccount(Account(account, "com.google")).build()).result()
        if (result.hasResolution()) throw DriveProblem.SignInNeeded()
        return token(result)
    }

    /** Drops [token], which Drive turned down, so the next one is new. */
    open suspend fun forget(token: String) {
        client.clearToken(ClearTokenRequest.builder().setToken(token).build()).result()
    }

    private fun request() = AuthorizationRequest.builder().setRequestedScopes(listOf(Scope(SCOPE)))

    private suspend fun <T> Task<T>.result(): T = runInterruptible(Dispatchers.IO) {
        try {
            Tasks.await(this@result, 60, TimeUnit.SECONDS)
        } catch (e: ExecutionException) {
            throw e.cause ?: e
        }
    }
}
