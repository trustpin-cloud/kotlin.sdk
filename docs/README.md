# TrustPin Kotlin SDK Documentation

[![Kotlin](https://img.shields.io/badge/Kotlin-2.2.0%2B-purple.svg)](https://kotlinlang.org)
[![Android](https://img.shields.io/badge/Android-API%2025%2B-green.svg)](https://developer.android.com)
[![JVM](https://img.shields.io/badge/JVM-11%2B-blue.svg)](https://adoptopenjdk.net)

[TrustPin](https://trustpin.cloud/) is a modern, lightweight, and secure Kotlin library that enforces **SSL Certificate Pinning** for **Android** applications. The published artifact is an Android AAR with bundled R8/ProGuard consumer rules.

The optional app attestation module ships as a second AAR, `cloud.trustpin:kotlin-attest` — see [App attestation](#-app-attestation-kotlin-attest).

> JVM/server/desktop support exists as a separately distributed hardened JAR. This documentation focuses on Android — JVM customers should request access via [support@trustpin.cloud](mailto:support@trustpin.cloud).

---

## 🚀 Key Features

- ✅ **Android AAR in the TrustPin Maven repository** — Ships with bundled R8/ProGuard consumer rules
- ✅ **`Context`-aware Android setup** — Bundle credentials as `assets/trustpin.json` and load them with a single call
- ✅ **Anti-rollback storage on Android** — Pinning configuration is sealed against downgrade attacks
- ✅ **Integrity check on Android** — Refuses to operate on non-production / tampered runtime environments
- ✅ **Flexible Pinning Modes** — Strict validation or permissive mode for development
- ✅ **Multiple Hash Algorithms** — SHA-256 and SHA-512 certificate validation
- ✅ **Signed Configuration** — Cryptographically signed pinning configurations
- ✅ **Supported HTTP clients** — `HttpsURLConnection` with the socket factory, OkHttp through `trustpin-okhttp`, and Ktor with its OkHttp engine through `trustpin-ktor`
- ✅ **Multi-instance support** — Isolated pinning contexts for multi-tenant apps and libraries
- ✅ **App attestation** — Optional `kotlin-attest` AAR proves to your backend that requests come from your genuine app on a genuine Android device
- ✅ **Comprehensive Logging** — Configurable log levels for debugging and monitoring
- ✅ **Thread-Safe** — Built with coroutines and concurrent-safe operations

---

## 📋 Platform Requirements

| Platform | Minimum Version | Notes |
|----------|----------------|-------|
| Android | API 25+ | Full feature support |
| Kotlin | 2.2.0+ | Built with Kotlin 2.3.0 |

> A hardened JVM JAR is available separately by request for server/desktop use — see [support@trustpin.cloud](mailto:support@trustpin.cloud). This documentation covers the Android distribution only.

---

## 📦 Installation

### Add the TrustPin Maven repository

From 9.0.0, TrustPin is published in the TrustPin Maven repository, `https://maven.trustpin.cloud`, not on Maven Central. Releases up to 8.0.0 stay on Maven Central. Add the repository once, in `settings.gradle.kts`:

```kotlin
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        maven("https://maven.trustpin.cloud") {
            content { includeGroup("cloud.trustpin") }
        }
    }
}
```

Groovy (`settings.gradle`):

```groovy
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        maven {
            url 'https://maven.trustpin.cloud'
            content { includeGroup 'cloud.trustpin' }
        }
    }
}
```

A project that declares its repositories in `build.gradle` (`allprojects { repositories { ... } }`) adds the same entry there. Maven (`pom.xml`):

```xml
<repositories>
    <repository>
        <id>trustpin</id>
        <url>https://maven.trustpin.cloud</url>
    </repository>
</repositories>
```

### Android Gradle (Kotlin DSL)

```kotlin
dependencies {
    implementation("cloud.trustpin:kotlin-sdk:9.1.0")
}
```

### Android Gradle (Groovy)

```groovy
dependencies {
    implementation 'cloud.trustpin:kotlin-sdk:9.1.0'
}
```

### Android Maven

```xml
<dependency>
    <groupId>cloud.trustpin</groupId>
    <artifactId>kotlin-sdk</artifactId>
    <version>9.1.0</version>
</dependency>
```

### Optional client adapters — OkHttp / Ktor

Thin, optional artifacts versioned in lockstep with the SDK. Neither pulls in the SDK or the HTTP client transitively — your app supplies both. **With OkHttp, use `trustPin()`; an OkHttp client configured otherwise is not supported.**

```kotlin
dependencies {
    implementation("cloud.trustpin:trustpin-okhttp:9.1.0")  // OkHttp
    implementation("cloud.trustpin:trustpin-ktor:9.1.0")    // Ktor (OkHttp engine); includes trustpin-okhttp
}
```

### Optional app attestation — kotlin-attest

```kotlin
dependencies {
    implementation("cloud.trustpin:kotlin-attest:9.1.0")
}
```

See [App attestation](#-app-attestation-kotlin-attest) for configuration and setup.

---

## 🔧 Quick Setup

`TrustPin.setup` accepts a `TrustPinConfiguration`. On Android there are two recommended ways to build one:

| Path | Recommended path | What you write |
|---|---|---|
| **A** — credentials bundled with the app | `TrustPinConfiguration.fromAssets(context)` | A `trustpin.json` in `src/main/assets/` |
| **B** — credentials supplied at runtime | `TrustPinConfiguration(...).withAndroidStorage(context)` | Kotlin code |

> ⚠️ **On Android, always use one of the two `Context`-aware paths.** Constructing a bare `TrustPinConfiguration` still works, but the instance runs with a weakened security profile. Treat it as a misconfiguration, not a feature.

### Path A — Bundled JSON (Android, recommended)

This is the primary Android entry point. Drop a `trustpin.json` into the app module's assets directory and load it with one call.

**`app/src/main/assets/trustpin.json`** (schema is `snake_case`):

```json
{
  "organization_id": "my-org",
  "project_id":      "my-project",
  "public_keys":     { "es512": "MIGbMBAG..." },
  "mode":            "strict"
}
```

`organization_id`, `project_id` and `public_keys` with its member `es512` are required. `public_key` is optional: keep it when you update an app that was released with an earlier SDK version. `mode` is `"strict"` (default) or `"permissive"`. An optional `configuration_url` overrides the hosted configuration source — when present it must use HTTPS and name a public host; a loopback host or a private or reserved IP address makes `setup()` throw `TrustPinError.InvalidProjectConfig`. An optional `embedded_configuration_asset` names a bundled signed configuration in `assets/` used only when no online source and no previously fetched configuration is available (see the README section "Embedded configuration" for the requirements). Unknown top-level keys are ignored for forward compatibility.

**Per-flavor / per-build-type overrides** ride on standard Android source-set asset merging — no Gradle plugin required:

```
app/src/main/assets/trustpin.json      ← default
app/src/debug/assets/trustpin.json     ← debug build type
app/src/staging/assets/trustpin.json   ← "staging" product flavor
```

**Kotlin:**

```kotlin
import cloud.trustpin.kotlin.sdk.TrustPin
import cloud.trustpin.kotlin.sdk.TrustPinConfiguration
import cloud.trustpin.kotlin.sdk.fromAssets

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        applicationScope.launch {
            try {
                TrustPin.setup(TrustPinConfiguration.fromAssets(this@App))
            } catch (e: TrustPinError) {
                // Hard stop. Do NOT fall through to an unpinned HTTP client.
                showRetryUi(e)
            }
        }
    }
}
```

### Path B — Programmatic config (Android)

Use this when credentials come from runtime config (MDM, remote feature flag, A/B routing, …) rather than a bundled file. Always chain `.withAndroidStorage(context)`.

```kotlin
import cloud.trustpin.kotlin.sdk.TrustPin
import cloud.trustpin.kotlin.sdk.TrustPinConfiguration
import cloud.trustpin.kotlin.sdk.TrustPinMode
import cloud.trustpin.kotlin.sdk.withAndroidStorage

suspend fun initializeTrustPin(context: Context, creds: Credentials) {
    val config = TrustPinConfiguration(
        organizationId = creds.orgId,
        projectId      = creds.projectId,
        publicKeys     = mapOf("es512" to creds.es512PublicKey),
        mode           = TrustPinMode.STRICT,
    ).withAndroidStorage(context)

    TrustPin.setup(config)
}
```

### ⚠️ Single-use contract for `Context`-decorated configurations

A configuration produced through `fromAssets(context)` or `.withAndroidStorage(context)` **must be passed to exactly one `TrustPin.setup` call.** Reusing the same decorated instance for a second setup silently downgrades the second instance. Build a fresh configuration for each TrustPin instance:

```kotlin
// ✅ Correct — one decorated configuration per setup.
TrustPin.instance("payments").setup(TrustPinConfiguration.fromAssets(context))
TrustPin.instance("analytics").setup(
    TrustPinConfiguration(orgId, projId, publicKeys).withAndroidStorage(context)
)

// ❌ Wrong — second setup is silently downgraded.
val shared = TrustPinConfiguration(orgId, projId, publicKeys).withAndroidStorage(context)
TrustPin.default.setup(shared)
TrustPin.instance("payments").setup(shared)   // degraded!
```

### Fail-closed integration

`setup` performs local validation only and starts a *background* fetch of the pinning configuration — it never blocks app launch on the network. If your app must not start networking without a validated payload, gate on `TrustPin.awaitConfiguration(timeout)` and **treat any `TrustPinError` as a hard stop** — do not continue on failure with an unpinned client:

```kotlin
try {
    TrustPin.setup(TrustPinConfiguration.fromAssets(context)) // local validation only
    TrustPin.awaitConfiguration(timeout = 10_000)             // fail-closed gate
} catch (e: TrustPinError) {
    return showRetryUi(e)   // do NOT fall through to an unpinned client
}
val client = OkHttpClient.Builder()
    .trustPin()                                               // trustpin-okhttp
    .build()
```

---

## 🛠 Usage Examples

### OkHttp

With OkHttp, use `trustPin()` from `cloud.trustpin:trustpin-okhttp`; an OkHttp client configured otherwise is not supported. Set your own hostname verifier and connection pool, if any, before calling `trustPin()`; calling `sslSocketFactory(...)` or `hostnameVerifier(...)` on the builder after `trustPin()` is not supported.

```kotlin
import cloud.trustpin.kotlin.sdk.TrustPin
import cloud.trustpin.kotlin.sdk.TrustPinConfiguration
import cloud.trustpin.kotlin.sdk.fromAssets
import cloud.trustpin.kotlin.sdk.okhttp.trustPin
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

class NetworkManager(context: Context) {

    suspend fun initialize() {
        TrustPin.setup(TrustPinConfiguration.fromAssets(context))
        TrustPin.awaitConfiguration()
    }

    val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .trustPin()
            .build()
    }
}
```

### Retrofit (with an OkHttp client)

```kotlin
import cloud.trustpin.kotlin.sdk.okhttp.trustPin
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class ApiClient(context: Context) {

    suspend fun initialize() {
        TrustPin.setup(TrustPinConfiguration.fromAssets(context))
        TrustPin.awaitConfiguration()
    }

    private val okHttpClient by lazy {
        OkHttpClient.Builder()
            .trustPin()
            .build()
    }

    val retrofit: Retrofit by lazy {
        Retrofit.Builder()
            .baseUrl("https://api.example.com/")
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }
}
```

### Ktor

Ktor is supported with its OkHttp engine, through `cloud.trustpin:trustpin-ktor`:

```kotlin
import cloud.trustpin.kotlin.sdk.ktor.trustPin
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp

class KtorNetworkClient(context: Context) {

    suspend fun initialize() {
        TrustPin.setup(TrustPinConfiguration.fromAssets(context))
        TrustPin.awaitConfiguration()
    }

    val httpClient by lazy {
        HttpClient(OkHttp) {
            engine {
                trustPin()   // with a `preconfigured` client, call trustPin() in the same engine block
            }
        }
    }
}
```

### Attestation headers (OkHttp / Ktor adapters)

The optional `trustpin-okhttp` and `trustpin-ktor` adapters install the pinned
TLS pair with one call (`OkHttpClient.Builder().trustPin()`, `engine { trustPin() }`)
and also add the headers supplied by an *attestation provider* registered on the
TrustPin instance. The TrustPin attestation module registers itself when it is
set up; you can also register your own:

```kotlin
TrustPin.setAttestationProvider(object : TrustPinAttestationProvider {
    override val headerNames = setOf("X-My-Header")
    override suspend fun attestationHeaders(request: TrustPinAttestationRequest): Map<String, String> =
        mapOf("X-My-Header" to tokenFor(request.url))
})
```

Headers are added to HTTPS requests only. A provider declares the names of the
headers it adds (`headerNames`). Through the OkHttp adapter, a header the app
already set on a request is kept, and the provider's headers are added only for
names the request lacks; on every redirect to another URL, those names and any
`TrustPin-Attestation` header are removed and the provider is asked again for
that URL, so a header meant for one host never follows a redirect to another
host or to plain `http`. Through the Ktor adapter, the provider's names belong
to it: they're replaced on every request. Headers the provider did not declare
are never added. A provider that does not answer in time, or fails, is ignored
for that request and the request is sent without its headers; a provider can
never fail a request or affect certificate pinning. With no provider
registered, requests are unchanged, except that a redirect to another URL
through the OkHttp adapter drops any `TrustPin-Attestation` header. Clients built without
the adapters can call `TrustPin.attestationHeaders(request)` (or
`attestationHeadersBlocking`) and add the result themselves; if such a client
follows redirects, turn that off or rebuild each redirect's headers with
`TrustPin.redirectedRequestHeaders(request)`.

### Manual certificate verification

`validateCertificateChain` validates a certificate chain you hold, leaf first, for a domain against the system's trust settings and the pinning policy, and returns how the validation was decided. **This does not authenticate a live connection: it does not prove that a peer holds the private key of the certificate.** To protect a connection, use one of the [supported HTTP clients](#-supported-http-clients).

```kotlin
import cloud.trustpin.kotlin.sdk.TrustPin
import cloud.trustpin.kotlin.sdk.TrustPinError
import java.security.cert.X509Certificate

suspend fun checkChain(chain: List<X509Certificate>) {
    try {
        val outcome = TrustPin.validateCertificateChain("api.example.com", chain)
    } catch (e: TrustPinError.PlatformTrustFailed) {
        // the system does not trust the chain, or it is not valid for the domain
    } catch (e: TrustPinError.DomainNotRegistered) {
        // strict mode only
    } catch (e: TrustPinError.PinsMismatch) {
        // possible MITM
    } catch (e: TrustPinError) {
        // other verification failure
    }
}
```

The chain may also be given as a PEM bundle, and `validateCertificateChainBlocking` is the blocking form. The domain is a bare hostname in ASCII form; a value with a scheme, a port, a path or user information is refused. Nothing is fetched from the network: a chain that lacks a certificate the system needs to reach a trusted root is refused.

### Live connection check

`validateConnection(host, port, timeout)` opens a connection to the host and port, validates the server against the system's trust settings and the instance's pinning policy, and closes the connection. No application data is sent. It returns how the validation was decided and throws the errors of a pinned connection to that host. **This validates the connection it makes. It does not validate any later connection the application opens to the same host.** To protect a connection, use one of the [supported HTTP clients](#-supported-http-clients).

On Android and the JVM build the connection goes directly to the host and does not use the system's HTTP or HTTPS proxy settings, as `fetchCertificate` did. In an application whose requests go through such a proxy, this is not the route those requests take.

```kotlin
suspend fun checkServer() {
    try {
        val outcome = TrustPin.validateConnection("api.example.com") // port 443 by default
    } catch (e: TrustPinError.InvalidServerCert) {
        // host or port not usable, or no connection before the server presented a certificate
    } catch (e: TrustPinError) {
        // refused: PlatformTrustFailed, PinsMismatch, DomainNotRegistered, Timeout, …
    }
}
```

It requires a completed setup. The host is a bare hostname in ASCII form; the port is 443 by default. `validateConnectionBlocking` is the blocking form; it must not be called from the Android main thread.

### Multi-instance usage

Libraries or multi-tenant apps can create isolated pinning contexts:

```kotlin
val payments = TrustPin.instance("payments")
payments.setup(
    TrustPinConfiguration(orgId = "payments-org", projectId = "payments-api", publicKeys = mapOf("es512" to "..."))
        .withAndroidStorage(context)
)

val analytics = TrustPin.instance("analytics")
analytics.setup(
    TrustPinConfiguration(orgId = "analytics-org", projectId = "analytics-api", publicKeys = mapOf("es512" to "..."))
        .withAndroidStorage(context)
)
```

Each instance has its own state and log output tagged with the instance id. `fromAssets(context)` always applies to `TrustPin.default`; named instances use the programmatic path.

### HttpsURLConnection

```kotlin
val connection = URL("https://api.example.com").openConnection() as HttpsURLConnection
connection.sslSocketFactory = TrustPin.default.makeSSLSocketFactory()
```

The trust manager from `makeTrustManager()` is supported only together with a socket factory from the SDK (`makeSSLSocketFactory()` or `makeTlsPair()`). Placed in a TLS context the application creates itself, a later connection may be accepted without the current pinning policy being applied to it.

---

## 🌐 Supported HTTP clients

TrustPin supports `HttpsURLConnection` with the socket factory, OkHttp through `trustpin-okhttp`, and Ktor with its OkHttp engine through `trustpin-ktor`.

With the OkHttp and Ktor adapters, every connection the client opens is validated for the host it is opened for, against the pinning configuration in effect at that moment, and a connection is never shared between hosts: a request to another host, including a redirect, gets a connection of its own. When the pinning configuration changes, the client's idle connections are closed when the change is noticed; this is best effort. What you cannot rely on:

- A connection already open for the same host, in use or idle, may carry further requests after the pinning configuration changes.
- A WebSocket or another long-lived stream is validated when it is opened and is not ended by a change of the pinning configuration.
- A request already sent is not recalled.

Plain `http://` URLs never perform a TLS handshake and are therefore never pin-validated.

---

## 🏛 Certificate authority policies

Besides pins on the server's own certificate (leaf pins), a domain's configuration may carry a certificate authority policy: it names the authority that signed the server's certificate (issuer) or the root certificate the system's trust evaluation ended at (root).

**Matching is enabled per platform where it is supported; where it is not, a certificate authority policy never authorizes a connection and the outcome reports it.** The release notes of each version name the platforms on which it is enabled. Where matching is enabled:

- Leaf pins are checked first.
- An authorization applies only to its own domain, only until it expires, and only from a configuration the SDK downloaded for this project. A configuration embedded in the app never grants one.
- A connection is always checked against the system's trust settings and the hostname first; a policy never makes an untrusted server acceptable.

Certificate authority policies are not applied on the JVM build. A connection is accepted there only through a pin on the server's own certificate.

---

## 📈 Verification outcome and configuration changes

Every verification verdict is also delivered to `TrustPinValidationListener.onValidationOutcome(instanceId, domain, outcome)`, which has an empty default implementation, in addition to `onValidationSuccess` and `onValidationFailure`; a listener written for 7.x compiles unchanged once the `presentedCertificate` parameter of its `onValidationFailure` is declared as `X509Certificate?`. `validateCertificateChain` returns the same outcome. A `TrustPinVerificationOutcome` tells whether the verification was accepted, which kind of pin matched (`TrustPinMatchedPin`: `LEAF_CERTIFICATE`, `LEAF_KEY`, `ISSUER_KEY`, `ROOT_KEY`, `NO_PIN`) and whether the domain's certificate authority policy would have matched (`TrustPinCACoverage`: `MATCHED`, `NOT_MATCHED`, `NOT_CONFIGURED`, `UNSUPPORTED`, `EXPIRED`, `INELIGIBLE_ORIGIN`, `INVALID_POLICY`, `UNAVAILABLE`).

A server whose certificate chain the system does not trust, or whose certificate is not valid for the host, is refused in every pinning mode and reported to the validation listener with `TrustPinError.PlatformTrustFailed`.

A connection whose server presents an empty certificate chain, or one longer than the SDK accepts, is refused the same way. A connection to a domain that has no leaf pin and no certificate authority authorization that applies is refused with `TrustPinError.AllPinsExpired`; when the domain's certificate authority policy could not be checked for the connection, it is refused with `TrustPinError.InvalidServerCert`. Both are reported to the validation listener.

`addConfigurationChangeListener(listener)` registers a listener that is called after the pinning configuration in use changes. Use it to close idle connections to the listed domains. Several listeners may be registered; the call returns a `TrustPinListenerRegistration`, and `close()` on it removes the listener. Connections that are already open are not closed by the SDK.

```kotlin
val registration = TrustPin.addConfigurationChangeListener { change ->
    // change.reason, change.affectedDomains, change.previousVersion, change.currentVersion
}
// later
registration.close()
```

---

## 📏 Limits

What an application can and cannot rely on:

- **Offline chain validation** does not authenticate a live connection: it does not prove that a peer holds the private key of the certificate.
- **Trust manager:** a server-trust check that does not identify the host is refused.
- **Hostnames:** pass a hostname in the form the connection uses. An internationalized name is passed in its ASCII form. A name that is not a valid DNS hostname, for example one that contains an underscore, is refused.
- **Server certificates:** a server certificate must list the host among its DNS alternative names. A certificate that names the host only in its subject is refused.
- **Embedded configuration:** an embedded configuration is accepted only when the device clock is not earlier than the time the configuration was signed. Setup fails otherwise.
- **Size of a configuration:** a pinning configuration, downloaded or embedded, has a maximum size. A configuration above it is not used, and the configuration already in use stays in effect.
- **Certificate authority policies:** matching is enabled per platform where it is supported; where it is not, a certificate authority policy never authorizes a connection and the outcome reports it. They are not applied on the JVM build.
- **New connections:** each new connection through the SDK's socket factory performs a full TLS handshake; an earlier TLS session is not resumed.
- **Open connections:** connections that are already open are not closed by the SDK when the pinning configuration changes (see [Supported HTTP clients](#-supported-http-clients) for what the adapters do).
- **JVM build and Android without a `Context`:** what the SDK keeps between runs does not survive a restart of the process.
- **Suspended machines, JVM build:** do not rely on the pinning configuration being refreshed on schedule after the machine has been suspended.
- **Attestation hosts (`kotlin-attest`):** the verifier URL's host and the attested hosts are written in ASCII form.

---

## 🔀 Migrating to 9.0.0

TrustPin 9 is published in the TrustPin Maven repository, `https://maven.trustpin.cloud`, not on Maven Central. Add the repository to your build, as [Installation](#-installation) shows. TrustPin 9 needs the ES512 public key of your project. Add `public_keys` with the member `es512` to `trustpin.json`, or pass `publicKeys` in code. An app built with TrustPin 9 receives its configuration after the project publishes for TrustPin 9 in the TrustPin dashboard. An embedded configuration, and a file that you serve at your own configuration URL, must be the file for TrustPin 9. Keep the `public_key` entry when you update an app that was released with an earlier SDK version. A new app does not need it. Kotlin code that calls a constructor of 8.0.0 does not compile. Java code that calls one compiles, and `setup` then throws `TrustPinError.InvalidProjectConfig`.

---

## 🔀 Migrating to 8.0.0

8.0.0 changes the public API and some behaviour. Each item says what to do.

1. **`verify` is removed in every form** (`verify(domain, certificate)` with an `X509Certificate` or a PEM string, `verify(domain, chain)`, `verifyBlocking`, instance and companion). A single certificate cannot show that the system trusts the server. To validate a chain you hold, call `validateCertificateChain(domain, chain)` (or its PEM-bundle and blocking forms), which also checks the chain against the system's trust settings and the hostname and returns the outcome.
2. **`fetchCertificate` is removed in every form.** No method returns a server's certificate. To check a server, call `validateConnection(host, port, timeout)`, which validates the connection it makes against the pinning policy and returns the outcome; it requires a completed setup. Like `fetchCertificate`, it connects directly to the host and does not use the system's HTTP or HTTPS proxy settings, and a connection that cannot be established before the server presents a certificate throws `InvalidServerCert`. To protect a connection, connect through one of the [supported HTTP clients](#-supported-http-clients): the handshake is the check.
3. **Manual verification checks platform trust and the hostname before the pins** and throws the new `TrustPinError.PlatformTrustFailed` when the system does not trust the chain or it is not valid for the domain. Exhaustive `when` expressions over `TrustPinError` need a new branch.
4. **The domain argument must be a bare hostname** (or an IP address). A scheme, a port, a path, a query or user information is no longer removed to make it fit: such a call throws `TrustPinError.InvalidServerCert` in every pinning mode. Pass the host. The 7.x rule on the last label of that hostname is gone: a last label of one character, or one without a letter, is now accepted; a last label of digits only is still refused.
5. **Hostnames are accepted in ASCII form only.** An internationalized name is passed in its `xn--` form; a name written in Unicode is not converted and is refused in every pinning mode, also when given to the socket factory. OkHttp and Ktor already convert a Unicode URL host to its ASCII form.
6. **A connection to a host that is not a valid DNS hostname, for example one with an underscore, is refused, also in `PERMISSIVE` mode.**
7. **A server-trust check that does not identify the host is refused in every mode.** Use the SDK's socket factory or the adapters, which always pass the host.
8. **A server certificate that names the host only in its common name is refused**, also where the platform accepted it before. The certificate must list the host among its DNS alternative names.
9. **A connection whose TLS server name (SNI) the application set to another host than the one it connects to is refused in both modes.**
10. **A configuration entry that is not a canonical hostname no longer pins anything**: an entry written in Unicode, one whose last label is all digits, or one longer than a DNS name may be. TrustPin's publishing tools write none of these.
11. **A domain listed twice in the pinning configuration fails verification in every pinning mode**, with `TrustPinError.ConfigurationValidationFailed`.
12. **A configuration is bound to its project.** A configuration published for another project is refused with `TrustPinError.ConfigIntegrityError`.
13. **An embedded configuration must be a copy of a configuration published for the project.** A download older than it, or of the same version with other content, is refused.
14. **Configurations are read more strictly**: their format, structure and size are checked as TrustPin's publishing tools write them. A configuration published with current tools is accepted.
15. **A platform trust or hostname failure on a connection is now reported to the validation listener**, with `PlatformTrustFailed`. A listener that treats every reported failure as a pin mismatch should look at the error.
16. **With OkHttp, use `trustPin()` from `trustpin-okhttp`** (Ktor: `engine { trustPin() }` from `trustpin-ktor`). An OkHttp client given the socket factory and trust manager by hand is not supported. The trust manager from `makeTrustManager()` is supported only together with a socket factory from the SDK.
17. **HTTP/2 through `trustPin()`:** OkHttp, and Ktor with its OkHttp engine, used through `trustPin()` now work with a server that chooses HTTP/2, on Android and the JVM; 7.x could fail such requests on the JVM and used HTTP/1.1 on Android. Nothing to change in the app.
18. **`kotlin-attest`: the verifier URL's host and the attested hosts are written in ASCII form.** A host written in Unicode makes `TrustPinAttestConfiguration` throw `TrustPinAttestError.InvalidConfiguration`, and a request whose host is written in Unicode gets no attestation header.
19. **A registered domain also covers the hosts one label below it, in both pinning modes, whatever certificate they present.** With `example.com` registered, a connection to `cdn.example.com` is checked against the pins of `example.com`. In 7.x this applied only when the server's certificate was a wildcard certificate for `*.example.com`; otherwise the host was treated as not registered. Pin the certificates those hosts serve under the registered domain, or register the hosts with their own entries.

Going back from 8.0.0 to a 7.x release of the SDK is not supported.

---

## 🛡 App attestation (kotlin-attest)

`kotlin-attest` proves to your backend that requests come from your genuine
app on a genuine Android device, using Android Key Attestation and Google
Play Integrity together with the verifier you run. It ships as a second AAR
next to `kotlin-sdk` (`cloud.trustpin:kotlin-attest`) and is released at the
same version, starting with 7.0.0.

```kotlin
dependencies {
    implementation("cloud.trustpin:kotlin-attest:9.1.0")
}
```

**Configuration.** Add these keys to the same `assets/trustpin.json` that
holds your pinning configuration:

| Key | Required | Type | Notes |
|---|---|---|---|
| `attest_verifier_url` | yes | string | HTTPS base URL of your attestation verifier, without the version segment (`https://api.example.com/attest`); its host is written in ASCII form |
| `attested_hosts` | yes | array of string | Hosts that receive the `TrustPin-Attestation` header, written in ASCII form (an internationalized name in its `xn--` form); `*.example.com` covers one label. IP addresses are not accepted |
| `google_cloud_project_number` | no | string or number | Your Google Cloud project number, needed when your policy asks for Play Integrity |

Register the verifier's domain in your TrustPin project: calls to the
verifier are pinned by the `TrustPin` instance with the same identifier, and
in strict mode an unregistered verifier host is never reached.

**Setup.** Set up pinning first, then attestation:

```kotlin
TrustPin.setup(TrustPinConfiguration.fromAssets(context))   // already applies withAndroidStorage
TrustPinAttest.setup(context, TrustPinAttestConfiguration.fromAssets(context))
TrustPinAttest.bindToHeader("Authorization")   // bind tokens to the session
TrustPinAttest.prefetch()                       // so the first request does not wait
```

**Where the header comes from.** Automatically on HTTPS requests to the
configured hosts made through TrustPin's OkHttp and Ktor adapters
(`OkHttpClient.Builder().trustPin()`, `engine { trustPin() }`). For your own
client, `TrustPinAttest.attestationHeaders(url, requestHeaders)` returns the
header to add; for any other request, `TrustPinAttest.getToken()`.
The header is only ever added to `https` requests. A `TrustPin-Attestation`
header your app sets itself is kept on OkHttp requests; with Ktor, the SDK
replaces it. The adapters also handle
redirects: a redirect gets the header only if it goes to an `https` URL on a
configured host. If your own client follows redirects, turn that off or
rebuild each redirect's headers with `TrustPin.redirectedRequestHeaders`, so
the token never follows a redirect to another host. The SDK never blocks or
fails your requests: when no token is available the request is sent without
the header and your backend decides how to treat it.

**Binding.** `setTokenBinding(value)` binds every token to a value of your
choice; `bindToHeader("Authorization")` binds each request's token to that
header's value on the request. The value never leaves the device. A change of
binding renews the token. `prefetch()` with `bindToHeader` attests early but
cannot bind (there is no request yet): the first bound request renews the
token once more, cheaply. If your verifier requires a binding, nothing can be
prefetched until one is known; call `setTokenBinding` with the session value
before `prefetch()`. With header binding, `getToken()` returns a token bound
to the most recent request this instance saw; use `setTokenBinding` for
clients that send no such request. `setTokenBinding(null)` removes the fixed
binding only; `bindToHeader(null)` stops header binding and also clears a
fixed binding.

**State and logging.** `TrustPinAttest.state` is `Unavailable`, `Attesting`,
`Ready(expiresAtMillis)` or `Failed(error, retryAtMillis)`;
`setStateListener` observes changes. `TrustPinAttestState` and
`TrustPinAttestError` may gain subclasses in a minor release: give `when`
expressions over them an `else` branch. `setLogLevel` and `setLogSink` control
the module's own logging, off by default; pass `null` to `setLogSink` to
restore logcat. `TrustPinAttest.reset()` (a suspending call; `resetBlocking()`
for Java) discards the attested key so the next request attests a new one.

**Verifier compatibility.** kotlin-attest 7.1.x and later require an attestation
verifier at contract version 2 or later: verifier 1.0.0 or later. With an older verifier the state is
`Failed(VerifierIncompatible, …)` and no header is sent. Verifier 2.0.0 is the current release.

**Sensitive operations.** For an operation your backend must not accept on a
reused token alone (a payment, a change of beneficiary), ask for an assertion
bound to the operation:

```kotlin
// With header binding, let the SDK see this request's Authorization value first.
// The result isn't needed: assertionHeaders returns the token header too.
TrustPinAttest.attestationHeaders(url, mapOf("Authorization" to listOf(auth)))
val headers = TrustPinAttest.assertionHeaders(sha256(body))   // suspending; assertionHeadersBlocking for Java
```

`headers` holds both the token and the assertion header. Add them to the
request, and have your backend pass them with its own
digest to your verifier. Each call costs one round trip to the verifier besides
your request. For endpoints that reuse the token, a short token lifetime and a
required binding are the recommended configuration.

**Events.** `TrustPinAttest.setEventListener { event -> … }` or
`TrustPinAttest.events.collect { … }` deliver durations, waits, key counts and
reasons for your metrics (`TrustPinAttestEvent`; `when` with an `else` branch).
Events never carry a token, a key or a device identifier; if you forward them to
a third party, that disclosure is yours to make.

**Emulators and development.** Emulators cannot produce device evidence. For
development, your verifier's operator can issue a debug token; pass it as
`TrustPinAttestConfiguration.debugToken` from a debug-only build field. It is
used only when the app is debuggable and ignored in every other build. A debug
token presents the app by the package name it runs as, so a debug build with an
`applicationIdSuffix` must be listed in the policy under that package name.

**One process.** Attestation is designed for one process per app: set it up
in the process that performs your networking. Two processes attesting at the
same time are harmless but spend evidence quota twice.

**What survives.** Stored state does not survive an uninstall, a clear-data or a
transfer to another device: the app attests a new key.

**Support flow.** `Failed(UnsupportedDevice, …)` after repeated key failures, or a
refusal that persists, is cleared by `TrustPinAttest.reset()` once the cause is
fixed; a device that keeps failing after a reset should be reported to your
verifier's operator with the time of the attempt, which the verifier logs.

**Data safety.** For your Play Console declaration: `kotlin-attest` sends
attestation evidence and tokens only to your own verifier, sends nothing to
TrustPin, and collects no device or user identifier.

## 🎯 Pinning Modes

| Mode | Behavior | Use case |
|------|----------|----------|
| `TrustPinMode.STRICT` | Throws `TrustPinError.DomainNotRegistered` for unregistered domains | **Production** — all connections must be validated |
| `TrustPinMode.PERMISSIVE` | Allows unregistered domains to bypass pinning | **Development / testing**, or apps with dynamic endpoints |

In both modes, a server the system does not trust, a certificate that is not valid for the host, a host that is not a valid DNS hostname, and a server-trust check that does not identify the host are refused; a configuration that cannot be obtained fails closed.

Set it via the configuration:

```kotlin
TrustPinConfiguration(orgId, projId, publicKeys, mode = TrustPinMode.STRICT)
```

Or in `trustpin.json`:

```json
{ "organization_id": "...", "project_id": "...", "public_keys": { "es512": "..." }, "mode": "strict" }
```

---

## 📊 Error Handling

All errors are subtypes of the sealed class `TrustPinError`. Catch the supertype for blanket handling, or specific cases when you can recover differently:

```kotlin
import cloud.trustpin.kotlin.sdk.TrustPinError

try {
    TrustPin.validateCertificateChain("api.example.com", chain)
} catch (e: TrustPinError.PlatformTrustFailed) {
    // the system does not trust the chain, or it is not valid for the domain
} catch (e: TrustPinError.DomainNotRegistered) {
    // strict mode only
} catch (e: TrustPinError.PinsMismatch) {
    // possible MITM — never proceed
} catch (e: TrustPinError.AllPinsExpired) {
    // all pins for the domain expired — refresh or fail
} catch (e: TrustPinError.InvalidServerCert) {
    // the domain is not a bare hostname, or the chain is not readable
} catch (e: TrustPinError) {
    // setup / network / integrity / timeout — see below
}
```

### Error reference

| Error | Raised by | Meaning |
|---|---|---|
| `InvalidProjectConfig` | `setup` | Credentials missing or malformed; on Android, `trustpin.json` missing/unreadable |
| `AlreadyInitialized` | `setup` | Instance already completed setup — reconfiguration is not supported; use a named instance |
| `ErrorFetchingPinningInfo` | `awaitConfiguration` / `validateCertificateChain` / `validateConnection` / a connection | Configuration could not be fetched |
| `ConfigurationValidationFailed` | `awaitConfiguration` / `validateCertificateChain` / a connection | Configuration signature did not verify, or the configuration lists the domain more than once |
| `ConfigIntegrityError` | `awaitConfiguration` / `validateCertificateChain` / a connection | Configuration failed the SDK's integrity check, or was published for another project |
| `SetupInProgress` | `setup` / `validateCertificateChain` / `validateConnection` / `awaitConfiguration` | Another `setup` call is in flight |
| `LockTimeout` | `setup` / `validateCertificateChain` | Internal lock could not be acquired |
| `NotInitialized` | `validateCertificateChain` / `validateConnection` / `awaitConfiguration` | `setup` has not completed successfully |
| `PlatformTrustFailed` | `validateCertificateChain` / `validateConnection` / a connection | The system does not trust the certificate chain, or it is not valid for the domain (new in 8.0.0) |
| `PinsMismatch` | `validateCertificateChain` / `validateConnection` / a connection | No pin of the domain matches |
| `AllPinsExpired` | `validateCertificateChain` / `validateConnection` / a connection | All pins for the domain have expired, or the domain has no leaf pin and no certificate authority authorization applies |
| `DomainNotRegistered` | `validateCertificateChain` / `validateConnection` / a connection | Domain not configured (strict mode only) |
| `InvalidServerCert` | `validateCertificateChain` / `validateConnection` | The domain is not a bare hostname, or the chain is empty, too long or not readable; for `validateConnection`, the port is not usable or the connection could not be established before the server presented a certificate |
| `Timeout` | `awaitConfiguration` / `validateCertificateChain` / `validateConnection` | Operation deadline elapsed |
| `SSLContextSetupFailed` | `makeSSLSocketFactory` / `makeTrustManager` | Platform TLS stack could not be configured |
| `UnsupportedDevice` | `makeSSLSocketFactory` / `makeTrustManager` | Runtime is not a supported production Android device |

---

## 🔍 Logging and Debugging

```kotlin
import cloud.trustpin.kotlin.sdk.TrustPin
import cloud.trustpin.kotlin.sdk.TrustPinLogLevel

// Set log level before setup for complete coverage.
TrustPin.setLogLevel(TrustPinLogLevel.DEBUG)
```

| Level | Output |
|---|---|
| `NONE` | No logging |
| `ERROR` | Errors only |
| `INFO` | Errors and informational messages |
| `DEBUG` | All messages, including debug detail |

**Production guidance:** use `ERROR` or `NONE`. `DEBUG` is for development and incident response only.

---

## 🏗 Best Practices

### Setup and initialization

1. Call `TrustPin.setup` **once** during app startup (typically in `Application.onCreate`).
2. On Android, **always** use `fromAssets(context)` or `.withAndroidStorage(context)`.
3. Treat any `TrustPinError` from `setup` as a hard stop — never fall through to an unpinned HTTP client.
4. Gate on `TrustPin.awaitConfiguration(timeout)` before building any pinned HTTP client your app cannot run without.
5. Set the log level **before** `setup` for full logging coverage.

### Security

1. Use `TrustPinMode.STRICT` in production.
2. Rotate pins before expiration; the SDK falls back to the most-recent valid cached configuration but cannot extend expired pins.
3. Keep `trustpin.json` in version control alongside your app source.
4. Monitor pin validation failures via your logging pipeline.

### Performance

1. Configuration caching is automatic (10 min, with stale fallback).
2. Reuse the OkHttp client — do not build one per request.
3. Use `ERROR` or `NONE` log level in production.

---

## 🧪 Testing

```kotlin
import kotlinx.coroutines.test.runTest
import org.junit.Test

class NetworkTest {

    @Test
    fun `verifies test endpoint`() = runTest {
        TrustPin.setup(
            TrustPinConfiguration(
                organizationId = "test-org",
                projectId      = "test-project",
                publicKeys     = mapOf("es512" to "test-key"),
                mode           = TrustPinMode.PERMISSIVE,  // tests only
            )
        )

        val client = SecureNetworkClient()
        val result = client.fetchData()

        assert(result.isNotEmpty())
    }
}
```

For instrumented Android tests use `fromAssets(context)` against a dedicated `src/androidTest/assets/trustpin.json`.

---

## 🐛 Troubleshooting

### `setup` throws `InvalidProjectConfig`

- Verify `organization_id`, `project_id`, and the `es512` key of `public_keys`.
- Check for whitespace or newlines around the values.
- Ensure the `es512` key is properly base64-encoded.
- On Android with `fromAssets`: confirm `trustpin.json` is in `src/main/assets/` of the **application** module (not a library module), and that it isn't being excluded by asset filters.

### `setup` throws `ConfigIntegrityError`

The downloaded configuration failed the SDK's integrity check. Re-issue credentials in the TrustPin dashboard and check for a misconfigured `configuration_url`.

### `makeSSLSocketFactory` throws `UnsupportedDevice`

Release builds of the SDK run only on supported production Android devices. For development and QA:

- Use a debug-built variant of your app — debug builds run everywhere, including emulators.
- Or use a stock production device for release-shaped testing.

### Certificate verification fails

- Confirm the domain is registered in the [TrustPin Dashboard](https://trustpin.cloud/dashboard).
- `PlatformTrustFailed`: the system does not trust the server's chain, the certificate does not list the host among its DNS alternative names, or the server presented an empty or too long chain.
- Pass a bare hostname in ASCII form, without scheme, port or path.
- Verify pins have not expired.
- Re-test with `TrustPinMode.PERMISSIVE` to isolate whether the domain or the pin is at fault.

### OkHttp integration issues

- Initialize TrustPin **before** building the `OkHttpClient`.
- Use `trustPin()` from `trustpin-okhttp` (Ktor: `engine { trustPin() }` from `trustpin-ktor`); an OkHttp client configured otherwise is not supported.
- Set your own hostname verifier and connection pool before `trustPin()`, and do not call `sslSocketFactory(...)` or `hostnameVerifier(...)` after it.
- Verify the OkHttp client is reused across requests, not rebuilt.

### Debug checklist

1. `TrustPin.setLogLevel(TrustPinLogLevel.DEBUG)` before `setup`.
2. Test with `TrustPinMode.PERMISSIVE` to isolate domain registration from pin validation.
3. Verify credentials in the TrustPin Dashboard.
4. Check connectivity to `cdn.trustpin.cloud`.

---

## 📖 Documentation

- **API Reference**: [Full KDoc Documentation](index.html)
- **Documentation site**: [docs.trustpin.cloud](https://docs.trustpin.cloud)
- **TrustPin Dashboard**: [trustpin.cloud/dashboard](https://trustpin.cloud/dashboard)

---

## 📝 License

**Commercial License**: For enterprise licensing or custom agreements, contact [contact@trustpin.cloud](mailto:contact@trustpin.cloud).

**Attribution Required**: When using this software, you must display "Uses TrustPin™ technology – https://trustpin.cloud" in your application.

---

## 🤝 Support & Feedback

- 📧 **Email**: [support@trustpin.cloud](mailto:support@trustpin.cloud)
- 🌐 **Website**: [https://trustpin.cloud](https://trustpin.cloud)
- 📋 **Issues**: For SDK-related issues, please contact support

---