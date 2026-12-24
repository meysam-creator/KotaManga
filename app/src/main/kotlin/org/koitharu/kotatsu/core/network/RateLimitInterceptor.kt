package org.koitharu.kotatsu.core.network

import okhttp3.Interceptor
import okhttp3.Response
import org.koitharu.kotatsu.parsers.exception.TooManyRequestExceptions

// Never sleep on an OkHttp thread or replay requests (including POST).
class RateLimitInterceptor : Interceptor {
	private val limits = HostLimits()

	override fun intercept(chain: Interceptor.Chain): Response {
		val url = chain.request().url
		val remaining = limits.remaining(url.host, System.currentTimeMillis())
		if (remaining > 0) throw TooManyRequestExceptions(url.redact(), remaining)
		val response = chain.proceed(chain.request())
		if (response.code != 429) return response
		response.use {
			val now = System.currentTimeMillis()
			val delay = retryAfterMillis(it.header(CommonHeaders.RETRY_AFTER), now)
			val target = it.request.url
			limits.record(target.host, now, delay)
			if (url.host != target.host) limits.record(url.host, now, delay)
			throw TooManyRequestExceptions(target.redact(), delay)
		}
	}
}
