package org.koitharu.kotatsu.core.network

import kotlinx.coroutines.CancellationException
import org.jsoup.HttpStatusException
import org.koitharu.kotatsu.core.exceptions.CloudFlareBlockedException
import org.koitharu.kotatsu.core.exceptions.CloudFlareProtectedException
import org.koitharu.kotatsu.core.exceptions.InteractiveActionRequiredException
import org.koitharu.kotatsu.parsers.exception.AuthRequiredException
import org.koitharu.kotatsu.parsers.exception.TooManyRequestExceptions
import java.security.cert.CertificateException
import java.security.cert.CertPathValidatorException
import javax.net.ssl.SSLException

/** These failures require intervention or waiting. Never switch endpoints to retry them. */
internal fun Throwable.requiresIntervention(): Boolean =
	generateSequence(this) { it.cause }.take(12).any { error ->
		when (error) {
			is CancellationException, is SSLException, is CertificateException, is CertPathValidatorException,
			is TooManyRequestExceptions, is AuthRequiredException, is InteractiveActionRequiredException,
			is CloudFlareProtectedException, is CloudFlareBlockedException -> true
			is HttpStatusException -> error.statusCode in setOf(401, 403, 429)
			else -> false
		}
	}
