package cloud.trustpin.android.sample.domain.model

/**
 * What a live connection check returned, as surfaced to the use-case layer. TrustPin
 * returns no certificate: [matchedPin] and [caCoverage] are the names the SDK gives the
 * pin that accepted the server and how the domain's certificate authority policy applied.
 */
data class ConnectionVerdict(
    val host: String,
    val port: Int,
    val matchedPin: String,
    val caCoverage: String,
)
