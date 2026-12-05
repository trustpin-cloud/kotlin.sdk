package cloud.trustpin.android.sample.domain.usecase

import cloud.trustpin.android.sample.domain.model.ConnectionVerdict
import cloud.trustpin.android.sample.domain.model.DomainError
import cloud.trustpin.android.sample.domain.repository.ConnectionRepository
import cloud.trustpin.android.sample.domain.repository.Logger
import java.net.URI

/**
 * Check the server at the host and port of a user-supplied URL through TrustPin, without
 * sending a request: the connection is accepted only if the system trusts the server and it
 * passes the pinning policy. The port is the URL's, or 443 when the URL names none.
 */
class ValidateConnectionUseCase(
    private val connectionRepository: ConnectionRepository,
    private val logger: Logger,
) {

    suspend operator fun invoke(url: String): ConnectionVerdict {
        if (url.isBlank()) {
            logger.warning("Validate connection failed: No URL provided")
            throw DomainError.Validation("No URL provided")
        }

        val (host, port) = try {
            val uri = URI(url)
            val host = uri.host ?: throw IllegalArgumentException("missing host")
            host to (if (uri.port == -1) HTTPS_PORT else uri.port)
        } catch (_: Exception) {
            logger.warning("Validate connection failed: Invalid URL")
            throw DomainError.Validation("Invalid URL")
        }

        logger.info("Validating the connection through TrustPin: $host:$port")

        return try {
            val verdict = connectionRepository.validate(host, port)
            logger.success("Connection accepted by TrustPin")
            logger.info("Matched pin: ${verdict.matchedPin}, CA coverage: ${verdict.caCoverage}")
            verdict
        } catch (e: DomainError) {
            logger.error("Connection check failed: ${e.message}")
            throw e
        }
    }

    private companion object {
        const val HTTPS_PORT = 443
    }
}
