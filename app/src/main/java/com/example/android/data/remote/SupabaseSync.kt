package com.example.android.data.remote

import android.util.Log
import com.example.android.BuildConfig
import com.example.android.data.entity.BudgetGoal
import com.example.android.data.entity.Category
import com.example.android.data.entity.Expense
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * Best-effort mirror of the local Room data into a Supabase (PostgreSQL) project
 * via its auto-generated PostgREST API. We deliberately keep this thin and
 * dependency-light (OkHttp + org.json only) instead of pulling in the full
 * Supabase SDK.
 *
 * Every write is "upsert" (insert or merge on the primary key) so re-syncing the
 * same row is idempotent. All calls are wrapped so a network/config failure
 * never breaks the offline-first local experience – the row is already safe in
 * Room; Supabase is the durable online copy required by the POE brief.
 *
 * Credentials come from [BuildConfig], populated from `gradle.properties`
 * (`SUPABASE_URL` / `SUPABASE_ANON_KEY`). When they are blank the app simply
 * runs offline.
 */
object SupabaseSync {

    private const val TAG = "SupabaseSync"

    private val baseUrl: String = BuildConfig.SUPABASE_URL.trimEnd('/')
    private val anonKey: String = BuildConfig.SUPABASE_ANON_KEY

    val isConfigured: Boolean
        get() = baseUrl.isNotBlank() && anonKey.isNotBlank()

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    private val jsonMedia = "application/json; charset=utf-8".toMediaType()

    suspend fun upsertCategory(owner: String, category: Category): Boolean =
        upsert(
            table = "categories",
            row = JSONObject()
                .put("id", category.id)
                .put("owner", owner)
                .put("name", category.name)
                .put("color_hex", category.colorHex)
        )

    suspend fun upsertExpense(owner: String, expense: Expense): Boolean =
        upsert(
            table = "expenses",
            row = JSONObject()
                .put("id", expense.id)
                .put("owner", owner)
                .put("category_id", expense.categoryId)
                .put("description", expense.description)
                .put("amount_cents", expense.amountCents)
                .put("date_epoch_day", expense.dateEpochDay)
                .put("start_minute_of_day", expense.startMinuteOfDay)
                .put("end_minute_of_day", expense.endMinuteOfDay)
                .put("photo_uri", expense.photoUri ?: JSONObject.NULL)
        )

    suspend fun upsertGoal(owner: String, goal: BudgetGoal): Boolean =
        upsert(
            table = "budget_goals",
            row = JSONObject()
                .put("owner", owner)
                .put("min_cents", goal.minCents)
                .put("max_cents", goal.maxCents),
            onConflict = "owner"
        )

    /**
     * POST a single-row upsert to `{table}`. Returns true on a 2xx response,
     * false if Supabase is not configured or the request fails for any reason.
     */
    private suspend fun upsert(
        table: String,
        row: JSONObject,
        onConflict: String = "id"
    ): Boolean = withContext(Dispatchers.IO) {
        if (!isConfigured) {
            Log.d(TAG, "Skipping $table upsert – Supabase not configured")
            return@withContext false
        }
        return@withContext try {
            val body = JSONArray().put(row).toString().toRequestBody(jsonMedia)
            val request = Request.Builder()
                .url("$baseUrl/rest/v1/$table?on_conflict=$onConflict")
                .post(body)
                .addHeader("apikey", anonKey)
                .addHeader("Authorization", "Bearer $anonKey")
                .addHeader("Content-Type", "application/json")
                .addHeader("Prefer", "resolution=merge-duplicates,return=minimal")
                .build()

            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    Log.d(TAG, "Synced row to $table")
                    true
                } else {
                    Log.w(TAG, "Sync to $table failed: HTTP ${response.code} ${response.body?.string()}")
                    false
                }
            }
        } catch (t: Throwable) {
            Log.w(TAG, "Sync to $table threw – staying offline", t)
            false
        }
    }
}
