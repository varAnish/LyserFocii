package com.example.data.remote

import com.example.BuildConfig
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.ResponseBody
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

object SupabaseConfig {
    val url: String
        get() {
            val raw = BuildConfig.SUPABASE_URL
                .trim()
                .trim('"', '\'')
                .trimEnd('/')
            if (raw.isEmpty() || raw.contains("YOUR_PROJECT_ID")) return raw
            val withScheme = if (raw.startsWith("http://") || raw.startsWith("https://")) {
                raw
            } else {
                "https://$raw"
            }
            val parsed = withScheme.toHttpUrlOrNull() ?: return withScheme
            val baseOrigin = buildString {
                append(parsed.scheme).append("://").append(parsed.host)
                val isDefaultPort = (parsed.scheme == "https" && parsed.port == 443) ||
                    (parsed.scheme == "http" && parsed.port == 80)
                if (!isDefaultPort) append(":").append(parsed.port)
            }
            if (parsed.host.endsWith(".supabase.co") || parsed.host.endsWith(".supabase.in")) {
                return baseOrigin
            }
            val cleanedPath = parsed.encodedPath
                .replace(Regex("/(rest|auth|storage|realtime)/v1.*$"), "")
                .trimEnd('/')
            return "$baseOrigin$cleanedPath"
        }

    val anonKey: String
        get() = BuildConfig.SUPABASE_ANON_KEY.trim().trim('"', '\'')

    val isConfigured: Boolean
        get() = url.startsWith("https://") &&
            !url.contains("YOUR_PROJECT_ID") &&
            anonKey.isNotBlank() &&
            anonKey != "YOUR_SUPABASE_ANON_KEY"
}

interface SupabaseApi {
    @POST("auth/v1/signup")
    suspend fun signUp(
        @Header("apikey") apiKey: String,
        @Query("redirect_to") redirectTo: String = "lyserfocii://auth-callback",
        @Body body: AuthSignUpRequest
    ): Response<AuthSessionResponse>

    @POST("auth/v1/token?grant_type=password")
    suspend fun signIn(
        @Header("apikey") apiKey: String,
        @Body body: AuthSignInRequest
    ): Response<AuthSessionResponse>

    @POST("auth/v1/resend")
    suspend fun resendVerificationEmail(
        @Header("apikey") apiKey: String,
        @Query("redirect_to") redirectTo: String = "lyserfocii://auth-callback",
        @Body body: ResendVerificationRequest
    ): Response<Unit>

    @POST("auth/v1/recover")
    suspend fun recoverPassword(
        @Header("apikey") apiKey: String,
        @Query("redirect_to") redirectTo: String = "lyserfocii://auth-callback",
        @Body body: RecoverPasswordRequest
    ): Response<Unit>

    @GET("auth/v1/user")
    suspend fun getUser(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String
    ): Response<SupabaseUserDto>

    @PUT("auth/v1/user")
    suspend fun updateUser(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Body body: UpdateUserRequest
    ): Response<SupabaseUserDto>

    @POST("auth/v1/token?grant_type=refresh_token")
    suspend fun refreshToken(
        @Header("apikey") apiKey: String,
        @Body body: AuthRefreshRequest
    ): Response<AuthSessionResponse>

    @POST("rest/v1/rpc/get_email_by_username")
    suspend fun getEmailByUsername(
        @Header("apikey") apiKey: String,
        @Body body: UsernameLookupRequest
    ): Response<ResponseBody>

    @GET("rest/v1/user_profiles")
    suspend fun getProfile(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Query("user_id") userIdFilter: String
    ): Response<List<RemoteProfileDto>>

    @POST("rest/v1/user_profiles")
    suspend fun upsertProfile(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Header("Prefer") prefer: String = "resolution=merge-duplicates",
        @Body body: List<RemoteProfileDto>
    ): Response<Unit>

    @GET("rest/v1/focus_tags")
    suspend fun getTags(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Query("user_id") userIdFilter: String
    ): Response<List<RemoteTagDto>>

    @POST("rest/v1/focus_tags")
    suspend fun upsertTags(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Header("Prefer") prefer: String = "resolution=merge-duplicates",
        @Body body: List<RemoteTagDto>
    ): Response<Unit>

    @GET("rest/v1/focus_sessions")
    suspend fun getSessions(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Query("user_id") userIdFilter: String,
        @Query("order") order: String = "started_at.desc",
        @Query("limit") limit: Int = 200
    ): Response<List<RemoteSessionDto>>

    @POST("rest/v1/focus_sessions")
    suspend fun upsertSessions(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Header("Prefer") prefer: String = "resolution=merge-duplicates",
        @Body body: List<RemoteSessionDto>
    ): Response<Unit>

    @GET("rest/v1/unlocked_items")
    suspend fun getUnlockedItems(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Query("user_id") userIdFilter: String
    ): Response<List<RemoteUnlockedItemDto>>

    @POST("rest/v1/unlocked_items")
    suspend fun upsertUnlockedItems(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Header("Prefer") prefer: String = "resolution=merge-duplicates",
        @Body body: List<RemoteUnlockedItemDto>
    ): Response<Unit>

    @GET("rest/v1/study_groups")
    suspend fun getStudyGroups(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Query("order") order: String = "created_at.desc"
    ): Response<List<RemoteStudyGroupDto>>

    @POST("rest/v1/study_groups")
    suspend fun upsertStudyGroup(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Header("Prefer") prefer: String = "resolution=merge-duplicates",
        @Body body: List<RemoteStudyGroupDto>
    ): Response<Unit>

    @DELETE("rest/v1/study_groups")
    suspend fun deleteStudyGroup(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Query("id") idFilter: String
    ): Response<Unit>

    @GET("rest/v1/study_group_members")
    suspend fun getStudyGroupMembers(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String
    ): Response<List<RemoteStudyGroupMemberDto>>

    @POST("rest/v1/study_group_members")
    suspend fun upsertStudyGroupMember(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Header("Prefer") prefer: String = "resolution=merge-duplicates",
        @Body body: List<RemoteStudyGroupMemberDto>
    ): Response<Unit>

    @DELETE("rest/v1/study_group_members")
    suspend fun deleteStudyGroupMember(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Query("id") idFilter: String
    ): Response<Unit>

    @POST("rest/v1/rpc/gift_coins_to_user")
    suspend fun giftCoinsToUser(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Body body: GiftCoinsRpcRequest
    ): Response<ResponseBody>

    @GET("rest/v1/coin_gifts")
    suspend fun getUnclaimedCoinGifts(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Query("recipient_user_id") userIdFilter: String,
        @Query("claimed") claimedFilter: String = "eq.false"
    ): Response<List<RemoteCoinGiftDto>>

    @PATCH("rest/v1/coin_gifts")
    suspend fun markCoinGiftClaimed(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Query("id") idFilter: String,
        @Body body: ClaimGiftPatchDto = ClaimGiftPatchDto(true)
    ): Response<Unit>

    @POST("rest/v1/rpc/get_study_leaderboard")
    suspend fun getStudyLeaderboard(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Body body: LeaderboardRpcRequest = LeaderboardRpcRequest()
    ): Response<List<LeaderboardEntryDto>>

    @POST("rest/v1/rpc/get_hall_of_fame")
    suspend fun getHallOfFame(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Body body: LeaderboardRpcRequest = LeaderboardRpcRequest(limit = 60)
    ): Response<List<HallOfFameWinnerDto>>

    @POST("rest/v1/rpc/owner_add_user_to_group")
    suspend fun ownerAddUserToGroup(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Body body: AddGroupMemberRpcRequest
    ): Response<ResponseBody>

    @POST("rest/v1/rpc/owner_remove_user_from_group")
    suspend fun ownerRemoveUserFromGroup(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Body body: RemoveGroupMemberRpcRequest
    ): Response<ResponseBody>

    @POST("rest/v1/rpc/get_public_user_profile")
    suspend fun getPublicUserProfile(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Body body: PublicProfileRpcRequest
    ): Response<List<PublicUserProfileDto>>
}

object SupabaseClientFactory {
    fun create(): SupabaseApi {
        val baseUrl = if (SupabaseConfig.isConfigured) {
            "${SupabaseConfig.url}/"
        } else {
            "https://placeholder.supabase.co/"
        }

        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
        }

        val okHttp = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .addInterceptor(logging)
            .build()

        val moshi = Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()

        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(okHttp)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(SupabaseApi::class.java)
    }
}
