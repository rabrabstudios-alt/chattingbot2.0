package com.example.data

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.model.InstagramAccountInfo
import com.example.model.InstagramMediaPost
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit
import javax.net.SocketFactory

data class InstagramSyncPayload(
    val account: InstagramAccountInfo,
    val posts: List<InstagramMediaPost>,
)

class InstagramApiClient(
    private val context: Context,
    private val socketFactoryProvider: (() -> SocketFactory?)? = null,
) {
    private val prefs by lazy {
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .build()
    }

    fun getSavedAccessToken(): String = prefs.getString(KEY_ACCESS_TOKEN, "").orEmpty().trim()

    fun getSavedHandle(): String = prefs.getString(KEY_IG_HANDLE, "").orEmpty().trim()

    fun isAutoUpdateEnabled(): Boolean = prefs.getBoolean(KEY_AUTO_UPDATE, true)

    fun saveCredentials(accessToken: String, handleHint: String, autoUpdate: Boolean) {
        prefs.edit()
            .putString(KEY_ACCESS_TOKEN, accessToken.trim())
            .putString(KEY_IG_HANDLE, handleHint.trim().removePrefix("@"))
            .putBoolean(KEY_AUTO_UPDATE, autoUpdate)
            .apply()
    }

    fun setAutoUpdateEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_UPDATE, enabled).apply()
    }

    fun clearCredentials() {
        prefs.edit()
            .remove(KEY_ACCESS_TOKEN)
            .remove(KEY_IG_HANDLE)
            .apply()
    }

    suspend fun fetchAccountAndPosts(tokenOverride: String? = null): Result<InstagramSyncPayload> =
        withContext(Dispatchers.IO) {
            runCatching {
                val token = (tokenOverride ?: getSavedAccessToken()).trim()
                require(token.isNotBlank()) {
                    "Enter your Instagram Graph API access token to sync your account posts."
                }

                val meUrl = "https://graph.instagram.com/v21.0/me".toHttpUrlOrNull()!!
                    .newBuilder()
                    .addQueryParameter("fields", "id,username,account_type,media_count")
                    .addQueryParameter("access_token", token)
                    .build()

                val meJson = executeGetJson(meUrl.toString())
                val account = InstagramAccountInfo(
                    id = meJson.optString("id"),
                    username = meJson.optString("username").ifBlank { getSavedHandle() },
                    accountType = meJson.optString("account_type", "CREATOR"),
                    mediaCount = meJson.optInt("media_count", 0),
                )

                val mediaUrl = "https://graph.instagram.com/v21.0/me/media".toHttpUrlOrNull()!!
                    .newBuilder()
                    .addQueryParameter(
                        "fields",
                        "id,caption,media_type,media_url,thumbnail_url,permalink,timestamp",
                    )
                    .addQueryParameter("limit", "25")
                    .addQueryParameter("access_token", token)
                    .build()

                val mediaJson = executeGetJson(mediaUrl.toString())
                val dataArray = mediaJson.optJSONArray("data")
                val posts = buildList {
                    if (dataArray != null) {
                        for (i in 0 until dataArray.length()) {
                            val item = dataArray.optJSONObject(i) ?: continue
                            val url = item.optString("media_url")
                            if (url.isBlank()) continue
                            add(
                                InstagramMediaPost(
                                    id = item.optString("id"),
                                    caption = item.optString("caption"),
                                    mediaType = item.optString("media_type", "IMAGE"),
                                    mediaUrl = url,
                                    thumbnailUrl = item.optString("thumbnail_url").takeIf { it.isNotBlank() },
                                    permalink = item.optString("permalink"),
                                    timestamp = item.optString("timestamp"),
                                )
                            )
                        }
                    }
                }
                InstagramSyncPayload(account = account, posts = posts)
            }
        }

    private fun executeGetJson(url: String): JSONObject {
        val request = Request.Builder()
            .url(url)
            .get()
            .build()
        val effectiveClient = socketFactoryProvider?.invoke()?.let { factory ->
            httpClient.newBuilder().socketFactory(factory).build()
        } ?: httpClient
        effectiveClient.newCall(request).execute().use { response ->
            val bodyStr = response.body?.string().orEmpty()
            val json = runCatching { JSONObject(bodyStr) }.getOrElse { JSONObject() }
            if (!response.isSuccessful) {
                val igErrorMsg = json.optJSONObject("error")?.optString("message")
                val errMsg = igErrorMsg?.takeIf { it.isNotBlank() }
                    ?: "Instagram API error (${response.code})"
                throw IllegalStateException(errMsg)
            }
            return json
        }
    }

    companion object {
        private const val PREFS_NAME = "chatbot_instagram_prefs"
        private const val KEY_ACCESS_TOKEN = "ig_access_token"
        private const val KEY_IG_HANDLE = "ig_handle"
        private const val KEY_AUTO_UPDATE = "ig_auto_update"

        fun openInstagramUrl(context: Context, url: String): Result<Unit> {
            val clean = url.trim()
            if (!clean.startsWith("https://")) {
                return Result.failure(IllegalArgumentException("Invalid Instagram link."))
            }
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(clean)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            return try {
                context.startActivity(intent)
                Result.success(Unit)
            } catch (_: ActivityNotFoundException) {
                Result.failure(IllegalStateException("No browser or Instagram app available."))
            }
        }

        fun openInstagramProfile(context: Context, handle: String): Result<Unit> {
            val clean = handle.trim().removePrefix("@")
            if (clean.isBlank()) {
                return Result.failure(IllegalArgumentException("Enter an Instagram username."))
            }
            return openInstagramUrl(context, "https://www.instagram.com/${Uri.encode(clean)}/")
        }
    }
}
