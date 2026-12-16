package com.app.lexone.utils

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.app.lexone.api.ApiClient
import com.app.lexone.api.WebApiInterface
import com.app.lexone.model.AppConfigResponse
import com.app.lexone.model.HomeBanner
import com.app.lexone.model.HomeBannersResponse
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import timber.log.Timber

/**
 * Admin-managed links and banners (web API, public):
 *   GET app-config → certification link for the login screen (Admin → Configuración)
 *   GET banners    → home banners (Admin → Banners)
 */
object AppLinks {

    /** Only absolute http(s) links are opened. */
    fun safeWebUrl(value: String?): String? {
        val trimmed = value?.trim().orEmpty()
        if (trimmed.isEmpty()) return null
        val scheme = Uri.parse(trimmed).scheme?.lowercase()
        return if (scheme == "https" || scheme == "http") trimmed else null
    }

    fun open(context: Context, url: String) {
        val safe = safeWebUrl(url) ?: return
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(safe)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (e: ActivityNotFoundException) {
            Timber.e(e, "No browser to open %s", safe)
        }
    }

    /** Links for the login-screen buttons; null = not configured (button hidden). */
    data class LoginLinks(val certification: String?, val constancia: String?)

    fun loadLoginLinks(onResult: (LoginLinks) -> Unit) {
        ApiClient.createWebService(WebApiInterface::class.java).getAppConfig()
            .enqueue(object : Callback<AppConfigResponse> {
                override fun onResponse(call: Call<AppConfigResponse>, response: Response<AppConfigResponse>) {
                    val body = response.body()
                    onResult(
                        if (response.isSuccessful && body?.statusCode == 200)
                            LoginLinks(safeWebUrl(body.certificationUrl), safeWebUrl(body.constanciaUrl))
                        else LoginLinks(null, null)
                    )
                }

                override fun onFailure(call: Call<AppConfigResponse>, t: Throwable) {
                    Timber.e(t, "app-config failed")
                    onResult(LoginLinks(null, null))
                }
            })
    }

    fun loadBanners(onResult: (List<HomeBanner>) -> Unit) {
        ApiClient.createWebService(WebApiInterface::class.java).getBanners()
            .enqueue(object : Callback<HomeBannersResponse> {
                override fun onResponse(call: Call<HomeBannersResponse>, response: Response<HomeBannersResponse>) {
                    val body = response.body()
                    val banners = if (response.isSuccessful && body?.statusCode == 200) body.banners.orEmpty() else emptyList()
                    onResult(banners.filter { safeWebUrl(it.image) != null })
                }

                override fun onFailure(call: Call<HomeBannersResponse>, t: Throwable) {
                    Timber.e(t, "banners failed")
                    onResult(emptyList())
                }
            })
    }
}
