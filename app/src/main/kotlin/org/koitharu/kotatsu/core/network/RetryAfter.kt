package org.koitharu.kotatsu.core.network

import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException

// Keep room for the parser's Instant.now().plusMillis() and subsequent subtraction.
private const val MAX_DELAY = Long.MAX_VALUE / 2

internal fun retryAfterMillis(header: String?, now: Long): Long {
	val value = header?.trim()?.takeIf { it.isNotEmpty() } ?: return 0
	if (value.all { it in '0'..'9' }) {
		val seconds = value.toLongOrNull() ?: return MAX_DELAY
		return if (seconds > MAX_DELAY / 1000) MAX_DELAY else seconds * 1000
	}
	return try {
		val time = ZonedDateTime.parse(value, DateTimeFormatter.RFC_1123_DATE_TIME).toInstant().toEpochMilli()
		when {
			time <= now -> 0
			now < 0 && time > now + MAX_DELAY -> MAX_DELAY
			else -> (time - now).coerceAtMost(MAX_DELAY)
		}
	} catch (_: DateTimeParseException) {
		0
	} catch (_: ArithmeticException) {
		MAX_DELAY
	}
}

internal class HostLimits {
	private val deadlines = mutableMapOf<String, Long>()

	@Synchronized
	fun remaining(host: String, now: Long): Long {
		val end = deadlines[host] ?: return 0
		if (end > now) return end - now
		deadlines.remove(host)
		return 0
	}

	@Synchronized
	fun record(host: String, now: Long, delay: Long) {
		deadlines.entries.removeAll { it.value <= now }
		// Avoid a wave of callers when a server omits the header.
		deadlines[host] = maxOf(deadlines[host] ?: 0L, now + delay.coerceAtLeast(1000))
	}
}
