package cloud.trustpin.android.sample.domain.repository

import cloud.trustpin.android.sample.domain.model.ConnectionVerdict

/**
 * Boundary for checking a server through the TrustPin SDK: one TLS connection that is
 * accepted only when the server passes the system's trust and the pinning policy.
 * Returns the verdict on acceptance; a refused or failed connection is thrown as a
 * [cloud.trustpin.android.sample.domain.model.DomainError].
 */
interface ConnectionRepository {
    suspend fun validate(host: String, port: Int): ConnectionVerdict
}
