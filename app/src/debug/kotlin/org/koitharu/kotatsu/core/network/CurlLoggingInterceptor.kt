package org.koitharu.kotatsu.core.network

import android.util.Log
import okhttp3.Interceptor
import okhttp3.Response

/** Never log URLs, header values or bodies, including in debug builds. */
class CurlLoggingInterceptor : Interceptor {
	override fun intercept(chain: Interceptor.Chain): Response = chain.proceed(chain.request()).also {
		Log.d("HTTP", "Response status ${it.code}")
	}
}
