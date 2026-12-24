package org.koitharu.kotatsu.core.network

import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.*
import org.junit.Test
import org.koitharu.kotatsu.parsers.exception.TooManyRequestExceptions
import java.io.IOException
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import kotlin.concurrent.thread

class RateLimitTest {
	@Test fun seconds() = assertEquals(120000L, retryAfterMillis(" 120 ", 100))
	@Test fun httpDate() = assertEquals(60000L, retryAfterMillis("Thu, 1 Jan 1970 00:01:01 GMT", 1000))
	@Test fun past() = assertEquals(0L, retryAfterMillis("Thu, 1 Jan 1970 00:00:00 GMT", 1000))
	@Test fun missing() = assertEquals(0L, retryAfterMillis(null, 0))
	@Test fun invalid() {
		for (value in listOf("", "tomorrow", "-2", "1.5", "+3")) assertEquals(0L, retryAfterMillis(value, 0))
	}
	@Test fun huge() {
		for (value in listOf(Long.MAX_VALUE.toString(), "9".repeat(100))) {
			assertTrue(retryAfterMillis(value, 0) > 86400000L)
		}
	}

	@Test fun shorterDeadlineDoesNotReplaceLongerOne() {
		val limits = HostLimits()
		limits.record("a", 0, 9000)
		limits.record("a", 100, 1000)
		assertEquals(8900L, limits.remaining("a", 100))
		assertEquals(0L, limits.remaining("b", 100))
		assertEquals(0L, limits.remaining("a", 9000))
	}

	private val request = Request.Builder().url("https://example.invalid/path?secret=hidden").build()

	@Test fun noRepeatedCallsOrQueryLeak() {
		val calls = AtomicInteger()
		val client = OkHttpClient.Builder().addInterceptor(RateLimitInterceptor()).addInterceptor { chain ->
			calls.incrementAndGet()
			Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1)
				.code(429).message("slow").header("Retry-After", "90").body("".toResponseBody()).build()
		}.build()
		repeat(5) {
			val error = assertThrows(TooManyRequestExceptions::class.java) { client.newCall(request).execute() }
			assertFalse(error.url.contains("hidden"))
			assertTrue(error.getRetryDelay() > 0)
		}
		assertEquals(1, calls.get())
	}

	@Test fun cancelledRequestIsNotReplayed() {
		val started = CountDownLatch(1)
		val resume = CountDownLatch(1)
		val calls = AtomicInteger()
		val client = OkHttpClient.Builder().addInterceptor(RateLimitInterceptor()).addInterceptor { chain ->
			calls.incrementAndGet()
			started.countDown()
			check(resume.await(5, TimeUnit.SECONDS))
			if (chain.call().isCanceled()) throw IOException("cancelled")
			error("not cancelled")
		}.build()
		val call = client.newCall(request)
		val worker = thread {
			started.await(5, TimeUnit.SECONDS)
			call.cancel()
			resume.countDown()
		}
		assertThrows(IOException::class.java) { call.execute() }
		worker.join()
		assertTrue(call.isCanceled())
		assertEquals(1, calls.get())
	}

	@Test fun certificateAndAccessFailuresAreNotRetriedViaMirrors() {
		assertTrue(IOException(javax.net.ssl.SSLHandshakeException("test")).requiresIntervention())
		for (code in listOf(401, 403, 429)) {
			assertTrue(org.jsoup.HttpStatusException("test", code, "https://example.invalid").requiresIntervention())
		}
		assertFalse(java.net.SocketTimeoutException().requiresIntervention())
	}
}
