# TrustPin Kotlin SDK

[![Kotlin](https://img.shields.io/badge/Kotlin-2.2.0%2B-purple.svg)](https://kotlinlang.org)
[![Android](https://img.shields.io/badge/Android-API%2025%2B-green.svg)](https://developer.android.com)
[![JVM](https://img.shields.io/badge/JVM-11%2B-blue.svg)](https://adoptopenjdk.net)
[![License](https://img.shields.io/badge/License-TrustPin-green.svg)](LICENSE)

TrustPin is a modern, lightweight, and secure Kotlin library for **SSL Certificate Pinning** in Android applications, with a hardened JVM JAR available by request for server and desktop customers. Built with Kotlin Coroutines and following OWASP recommendations, it prevents man-in-the-middle (MITM) attacks by validating server authenticity at the TLS level.

Available for Android as an AAR, `cloud.trustpin:kotlin-sdk`, from the TrustPin Maven repository (`https://maven.trustpin.cloud`; see [Installation](#-installation)). The optional app attestation module ships as a second AAR, `cloud.trustpin:kotlin-attest` — see [App attestation](#-app-attestation-kotlin-attest).

JVM customers should request access to the hardened JVM JAR via email at [support@trustpin.cloud](mailto:support@trustpin.cloud).

## 🚀 Key Features

- ✅ **Android AAR in the TrustPin Maven repository** with bundled R8/ProGuard consumer rules
- ✅ **Hardened JVM JAR** available by request for desktop / server customers
- ✅ **Strict or permissive pinning** — enforce in production, relax during development
- ✅ **Supported HTTP clients** — `HttpsURLConnection` with the socket factory, OkHttp through `trustpin-okhttp`, and Ktor with its OkHttp engine through `trustpin-ktor`
- ✅ **Managed configuration** delivered from TrustPin and cached locally
- ✅ **App attestation** (optional `kotlin-attest` AAR) — proves to your backend that requests come from your genuine app on a genuine Android device
- ✅ **Coroutine- and Java-friendly APIs**
- ✅ **Minimal dependencies** — Kotlin stdlib + coroutines only

---

## 📑 Table of Contents

- [Platform Requirements](#-platform-requirements)
- [Installation](#-installation)
- [Quick Setup](#-quick-setup)
  - [Android — `fromAssets(context)`](#1a-via-trustpinjson-shipped-in-assets-recommended)
  - [Android — `withAndroidStorage(context)`](#1b-programmatic-via-withandroidstoragecontext)
  - [JVM](#2-configure-on-jvm)
- [`trustpin.json` reference (Android)](#-trustpinjson-reference-android)
- [Embedded configuration](#-embedded-configuration)
- [Usage Examples](#-usage-examples)
  - [OkHttp integration](#okhttp-integration)
  - [Retrofit (with an OkHttp client)](#retrofit-with-an-okhttp-client)
  - [Ktor](#ktor)
  - [Custom configuration URL](#custom-configuration-url)
  - [Manual certificate verification](#manual-certificate-verification)
  - [HttpsURLConnection](#httpsurlconnection)
- [Supported HTTP clients](#-supported-http-clients)
- [Certificate authority policies](#-certificate-authority-policies)
- [Verification outcome and configuration changes](#-verification-outcome-and-configuration-changes)
- [Limits](#-limits)
- [Migrating to 9.0.0](#-migrating-to-900)
- [Migrating to 8.0.0](#-migrating-to-800)
- [App attestation (kotlin-attest)](#-app-attestation-kotlin-attest)
- [Pinning Modes](#-pinning-modes)
- [Error Handling](#-error-handling)
- [Logging](#-logging)
- [Best Practices](#-best-practices)
- [API Reference](#-api-reference)
- [Suspend vs Blocking API](#-suspend-vs-blocking-api)
- [Testing](#-testing)
- [Troubleshooting](#-troubleshooting)
- [Documentation, License & Support](#-documentation)

---

## 📋 Platform Requirements

| Platform | Minimum Version | Notes |
|----------|-----------------|-------|
| Android  | API 25+         | Full feature support |
| JVM      | Java 11+        | Hardened JAR available by request |
| Kotlin   | 2.2.0+          | Built with Kotlin 2.3.0 |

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

### Android — Gradle (Kotlin DSL)

```kotlin
dependencies {
    implementation("cloud.trustpin:kotlin-sdk:9.1.0")
}
```

### Android — Gradle (Groovy)

```groovy
dependencies {
    implementation 'cloud.trustpin:kotlin-sdk:9.1.0'
}
```

### Android — Maven

```xml
<dependency>
    <groupId>cloud.trustpin</groupId>
    <artifactId>kotlin-sdk</artifactId>
    <version>9.1.0</version>
</dependency>
```

### JVM

The published artifact is an Android AAR. For JVM / server / desktop use, request the hardened JVM JAR at [support@trustpin.cloud](mailto:support@trustpin.cloud).

### Optional client adapters — OkHttp / Ktor

Thin, optional integration artifacts published alongside the SDK, versioned in lockstep with it. Each contains only public-API glue (no SDK internals), and neither pulls in the SDK or the HTTP client transitively — your app supplies both.

```kotlin
dependencies {
    implementation("cloud.trustpin:trustpin-okhttp:9.1.0")  // OkHttp
    implementation("cloud.trustpin:trustpin-ktor:9.1.0")    // Ktor (OkHttp engine); includes trustpin-okhttp
}
```

Usage — one line installs the pinned TLS pair of one TrustPin instance on the client. **With OkHttp, use `trustPin()`; an OkHttp client configured otherwise is not supported.**

```kotlin
// OkHttp
val client = OkHttpClient.Builder()
    .trustPin()                                  // or .trustPin(TrustPin.instance("payments"))
    .build()

// Ktor — OkHttp engine only (TLS configuration is engine-specific in Ktor)
val ktorClient = HttpClient(OkHttp) {
    engine { trustPin() }
}
```

```java
// Java
OkHttpClient client = TrustPinOkHttp.trustPin(new OkHttpClient.Builder()).build();
```

Call after `TrustPin.setup(...)`. With a Ktor `preconfigured` OkHttpClient, call `trustPin()` in the same `engine { }` block; don't pin a client used by Ktor with the OkHttp adapter. Set your own hostname verifier and connection pool, if any, before calling `trustPin()`; calling `sslSocketFactory(...)` or `hostnameVerifier(...)` on the builder after `trustPin()` is not supported. See [Supported HTTP clients](#-supported-http-clients) for what the adapters guarantee for connections.

#### Attestation headers

Both adapters also add the headers supplied by an *attestation provider*
registered on the TrustPin instance. The TrustPin attestation module registers
itself when it is set up; you can also register your own:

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

### R8 / ProGuard

The Android AAR ships consumer rules automatically. Apps should not need to add TrustPin-specific keep rules. The SDK keeps the documented public API stable while obfuscating internal and private implementation details.

---

## 🔧 Quick Setup

### Configure on Android (recommended)

On Android, setup **must go through a `Context`-aware entry point** so the SDK can persist its integrity-check state on-device (excluded from backups). There are two equivalent recommended paths.

> ⚠️ **Do not use the contextless `TrustPinConfiguration(orgId, projId, publicKeys)` constructor on Android.** It works, but the SDK has no `Context` and falls back to an in-memory integrity-check backend that does **not survive a process restart**. A one-shot `info` log is emitted so the regression is operator-visible.

> ⚠️ **Decorated configurations are single-use on Android.** A `TrustPinConfiguration` produced by `fromAssets(context)` or `.withAndroidStorage(context)` MUST be passed to **exactly one** `TrustPin.setup` call. The Android storage backend is consumed on first use; reusing the same configuration object silently falls back to in-memory storage on the second instance. Build a fresh decorated configuration for each TrustPin instance:
>
> ```kotlin
> // ✓ Correct
> TrustPin.instance("payments").setup(TrustPinConfiguration.fromAssets(context))
> TrustPin.instance("analytics").setup(TrustPinConfiguration.fromAssets(context))
>
> // ✗ Wrong — second setup silently loses Android persistence
> val shared = TrustPinConfiguration.fromAssets(context)
> TrustPin.default.setup(shared)
> TrustPin.instance("payments").setup(shared)
> ```
>
> The restriction does not apply on JVM.

#### 1a. Via `trustpin.json` shipped in `assets/` (recommended)

Ship a `trustpin.json` in your app's `assets/` directory; the loader reads it and **automatically attaches the Android-persistent storage backend** for you.

```kotlin
import android.content.Context
import cloud.trustpin.kotlin.sdk.TrustPin
import cloud.trustpin.kotlin.sdk.TrustPinConfiguration
import cloud.trustpin.kotlin.sdk.fromAssets

suspend fun initializeTrustPin(context: Context) {
    // fromAssets(context) reads assets/trustpin.json AND calls
    // .withAndroidStorage(context) internally.
    TrustPin.setup(TrustPinConfiguration.fromAssets(context))
}
```

From Java:

```java
import cloud.trustpin.kotlin.sdk.TrustPin;
import cloud.trustpin.kotlin.sdk.TrustPinConfiguration;
import cloud.trustpin.kotlin.sdk.TrustPinConfigurationAssets;

void initializeTrustPin(Context context) {
    TrustPinConfiguration config = TrustPinConfigurationAssets.fromAssets(context);
    TrustPin.getDefault().setupBlocking(config);
}
```

See [`trustpin.json` reference](#-trustpinjson-reference-android) for the file format and per-flavor / per-build-type overrides.

#### 1b. Programmatic, via `withAndroidStorage(context)`

When you can't ship a bundled JSON (credentials come from runtime config, A/B-test routing, MDM channel, etc.), build the configuration programmatically and **chain `.withAndroidStorage(context)`** to attach the persistent storage backend.

```kotlin
import android.content.Context
import cloud.trustpin.kotlin.sdk.TrustPin
import cloud.trustpin.kotlin.sdk.TrustPinConfiguration
import cloud.trustpin.kotlin.sdk.TrustPinMode
import cloud.trustpin.kotlin.sdk.withAndroidStorage

suspend fun initializeTrustPin(context: Context) {
    val config = TrustPinConfiguration(
        organizationId = "your-org-id",
        projectId      = "your-project-id",
        publicKeys     = mapOf("es512" to "your-base64-es512-public-key"),
        mode           = TrustPinMode.STRICT,
    ).withAndroidStorage(context)          // ← required on Android
    TrustPin.setup(config)
}
```

`withAndroidStorage(context)` captures `context.applicationContext` (no Activity leak), registers the storage backend in an SDK-internal binding, and returns the same configuration so the call chains cleanly.

### 2. Configure on JVM

JVM customers (server-side, desktop, embedded) construct the configuration directly — there is no `Context`, and the SDK keeps integrity-check state in-memory for the lifetime of the JVM process.

```kotlin
import cloud.trustpin.kotlin.sdk.TrustPin
import cloud.trustpin.kotlin.sdk.TrustPinConfiguration
import cloud.trustpin.kotlin.sdk.TrustPinMode

suspend fun initializeTrustPin() {
    TrustPin.setup(
        TrustPinConfiguration(
            organizationId = "your-org-id",
            projectId      = "your-project-id",
            publicKeys     = mapOf("es512" to "your-base64-es512-public-key"),
            mode           = TrustPinMode.STRICT,
        )
    )
}
```

> 💡 Find your credentials in the [TrustPin Dashboard](https://app.trustpin.cloud).
>
> ⚙️ TrustPin provides both **suspend** functions (recommended for Kotlin coroutines) and **blocking** functions (for Java interop and non-coroutine contexts). See [Suspend vs Blocking API](#-suspend-vs-blocking-api).

---

## 📄 `trustpin.json` reference (Android)

The `default` TrustPin instance can be configured from a JSON file in your application's `assets/` directory — same pattern as `google-services.json`. The loader reads the file and automatically chains `.withAndroidStorage(context)` so the returned configuration is production-ready.

### 1. Add the file

`app/src/main/assets/trustpin.json`:

```json
{
  "organization_id": "your-org-id",
  "project_id": "your-project-id",
  "public_keys": { "es512": "MIGbMBAG..." },
  "mode": "strict",
  "configuration_url": "https://custom.example.com/config/signed.b64"
}
```

| Field | Required | Notes |
|---|---|---|
| `organization_id` | ✅ | Organization identifier |
| `project_id` | ✅ | Project identifier |
| `public_keys` | ✅ | Object with the member `es512`: the ES512 public key, base64 |
| `public_key` | ❌ | The key that SDK versions before 9 used. Keep it when you update an app that was released with an earlier SDK version |
| `mode` | ❌ | `"strict"` (default) or `"permissive"` |
| `configuration_url` | ❌ | Optional custom source (HTTPS, public host only) |
| `embedded_configuration_asset` | ❌ | Asset name of the bundled signed configuration (see [Embedded configuration](#-embedded-configuration)) |

Unknown top-level keys are ignored for forward compatibility.

### 2. Load it at setup time

See [§1a above](#1a-via-trustpinjson-shipped-in-assets-recommended). A custom filename can be supplied:

```kotlin
TrustPinConfiguration.fromAssets(context, fileName = "my-config.json")
```

### 3. Per-flavor / per-build-type configuration

Per-variant overrides use Android's standard asset-merging — no Gradle plugin required:

```
app/src/main/assets/trustpin.json    ← default
app/src/debug/assets/trustpin.json   ← overrides for the `debug` build type
app/src/ff/assets/trustpin.json      ← overrides for the `ff` product flavor
```

### Notes

- **Any instance.** `fromAssets` returns a configuration for `TrustPin.default` or for a named instance (`TrustPin.instance(id).setup(...)`). Give each instance its own configuration, for example one asset file per instance with `fromAssets(context, fileName = "trustpin-payments.json")`.
- **Android only.** The hardened JVM JAR does not include `fromAssets`.
- **The file is bundled into the APK** — The keys of `public_keys` are verification keys for signed pin payloads, not key material.
- **Failure modes** (file missing, malformed JSON, invalid `mode`, non-HTTPS `configuration_url`, etc.) all surface as `TrustPinError.InvalidProjectConfig`. A descriptive reason is written to logcat under the `[TrustPin]` tag. A `configuration_url` whose host is loopback or a private or reserved IP address is accepted by `fromAssets` and rejected by `setup()` with `TrustPinError.InvalidProjectConfig`.
- **No log-level field** — log verbosity stays under programmatic control via `TrustPin.setLogLevel(...)`.

---

## 🧷 Embedded configuration

TrustPin fetches its signed pinning configuration online and keeps the last validated one on the device. For the one case where neither exists — an app's **very first start while every configuration source is unreachable** — you can ship a signed configuration inside the app as a last-resort fallback.

```kotlin
// Android — the asset is read by the Context-aware setup path.
TrustPin.setup(
    TrustPinConfiguration(
        organizationId = "your-org-id",
        projectId      = "your-project-id",
        publicKeys     = mapOf("es512" to "your-base64-es512-public-key"),
        embeddedConfiguration = EmbeddedConfiguration.Asset("trustpin-seed.b64"),
    ).withAndroidStorage(context)
)

// JVM — a classpath resource, or a file inside the installation.
TrustPin.setup(
    TrustPinConfiguration(
        organizationId = "your-org-id",
        projectId      = "your-project-id",
        publicKeys     = mapOf("es512" to "your-base64-es512-public-key"),
        embeddedConfiguration = EmbeddedConfiguration.File("config/trustpin-seed.b64"),
    )
)
```

Or, with `trustpin.json`, add `"embedded_configuration_asset": "trustpin-seed.b64"` and place the file in `assets/`.

**Requirements**

- **Use it only in apps protected by RASP** (runtime application self-protection) that guards bundled resources against modification. An unprotected app must not ship an embedded configuration.
- **The file must be the unmodified signed payload** downloaded from the TrustPin dashboard for this project. It is verified against the ES512 key of `publicKeys` at `setup`; `setup` throws `TrustPinError.InvalidProjectConfig` if the file is not a bundled resource, cannot be read, or does not verify.
- **It must be a copy of a configuration published for the project.** A downloaded configuration older than the embedded one, or of the same version with other content, is refused.
- **An embedded configuration is accepted only when the device clock is not earlier than the time the configuration was signed.** Setup fails otherwise.
- **Regenerate it in your CI pipeline on every release**, so it is never older than the app that ships it. Pins expire on their own schedule — an embedded configuration whose pins have all expired is equivalent to having no fallback.

**Behaviour**

- It is never preferred over an online source or over a configuration the SDK has already fetched and validated.
- It is subject to the same integrity checks as any other configuration: a device that has already trusted a newer configuration will not accept an older embedded one.
- `EmbeddedConfiguration.File` is JVM-only; on Android use `EmbeddedConfiguration.Asset` with one of the `Context`-aware setup paths.
- The iOS SDK exposes the equivalent option; the file format is identical.

**Trying it with the samples.** `AndroidSample` ships an empty `assets/trustpin-seed.b64` and `JavaSample` looks for `trustpin-seed.b64` in its working directory; both pass the file to the SDK whenever it has content. Paste the signed payload for your project into it, uninstall/reinstall (so no earlier configuration is retained), enable airplane mode and set up — the log shows the configuration being served from the embedded file.

---

## 🛠 Usage Examples

### OkHttp integration

With OkHttp, use `trustPin()` from `cloud.trustpin:trustpin-okhttp`; an OkHttp client configured otherwise is not supported.

```kotlin
import cloud.trustpin.kotlin.sdk.okhttp.trustPin
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

class NetworkManager {

    private val httpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .trustPin()                     // after any hostnameVerifier(...) or connectionPool(...)
            .build()
    }

    suspend fun fetchData(url: String): String =
        httpClient.newCall(Request.Builder().url(url).build()).execute().use {
            it.body?.string() ?: ""
        }
}
```

### Retrofit (with an OkHttp client)

```kotlin
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

val okHttpClient = OkHttpClient.Builder()
    .trustPin()                             // trustpin-okhttp
    .build()

val retrofit = Retrofit.Builder()
    .baseUrl("https://api.example.com/")
    .client(okHttpClient)
    .addConverterFactory(GsonConverterFactory.create())
    .build()
```

### Ktor

Ktor is supported with its OkHttp engine, through `cloud.trustpin:trustpin-ktor`:

```kotlin
import cloud.trustpin.kotlin.sdk.ktor.trustPin
import io.ktor.client.*
import io.ktor.client.engine.okhttp.*

val client = HttpClient(OkHttp) {
    engine {
        trustPin()                          // or trustPin(TrustPin.instance("payments"))
    }
}
```

### Custom configuration URL

For custom deployment scenarios or alternative configuration endpoints:

```kotlin
import java.net.URI

TrustPin.setup(
    TrustPinConfiguration(
        organizationId   = "your-org-id",
        projectId        = "your-project-id",
        publicKeys       = mapOf("es512" to "your-base64-es512-public-key"),
        configurationURL = URI.create("https://custom.example.com/config/signed-payload.b64").toURL(),
        mode             = TrustPinMode.STRICT,
    )
)
```

The URL must use HTTPS and name a public host. `setup()` throws
`TrustPinError.InvalidProjectConfig` for a loopback host (`localhost`, `127.0.0.0/8`,
`::1`) or a private, link-local, multicast or reserved IP address, including the
Android emulator's `10.0.2.2`. Public DNS names and public IP addresses are accepted.

### Manual certificate verification

`validateCertificateChain` validates a certificate chain you hold, leaf first, for a domain against the system's trust settings and the pinning policy, and returns how the validation was decided. **This does not authenticate a live connection: it does not prove that a peer holds the private key of the certificate.** To protect a connection, connect through one of the [supported HTTP clients](#-supported-http-clients).

```kotlin
import cloud.trustpin.kotlin.sdk.TrustPin
import cloud.trustpin.kotlin.sdk.TrustPinError
import java.security.cert.X509Certificate

suspend fun checkChain(chain: List<X509Certificate>) {
    try {
        val outcome = TrustPin.validateCertificateChain("api.example.com", chain)
        // outcome.matchedPin, outcome.caCoverage
    } catch (e: TrustPinError.PlatformTrustFailed) {
        // The system does not trust the chain, or it is not valid for the domain.
    } catch (e: TrustPinError.DomainNotRegistered) {
        // Strict mode only: domain is not in your pinning configuration.
    } catch (e: TrustPinError.PinsMismatch) {
        // No pin of the domain matches — potential MITM.
    }
}
```

The chain may also be given as a PEM bundle (`validateCertificateChain(domain, pemBundle)`), and `validateCertificateChainBlocking` is the blocking form. The domain is a bare hostname, for example `"api.example.com"`, written in ASCII form; a value with a scheme, a port, a path or user information is refused. The chain is validated with what it contains and nothing fetched from the network: a chain that lacks a certificate the system needs to reach a trusted root is refused.

### Live connection check

`validateConnection(host, port, timeout)` opens a connection to the host and port, validates the server against the system's trust settings and the instance's pinning policy, and closes the connection. No application data is sent. It returns how the validation was decided and throws the errors of a pinned connection to that host. **This validates the connection it makes. It does not validate any later connection the application opens to the same host.** To protect a connection, connect through one of the [supported HTTP clients](#-supported-http-clients).

On Android and the JVM build the connection goes directly to the host and does not use the system's HTTP or HTTPS proxy settings, as `fetchCertificate` did. In an application whose requests go through such a proxy, this is not the route those requests take.

```kotlin
suspend fun checkServer() {
    try {
        val outcome = TrustPin.validateConnection("api.example.com") // port 443 by default
        // outcome.matchedPin, outcome.caCoverage
    } catch (e: TrustPinError.InvalidServerCert) {
        // The host or port is not usable, or the connection could not be established
        // before the server presented a certificate.
    } catch (e: TrustPinError) {
        // Refused: PlatformTrustFailed, PinsMismatch, DomainNotRegistered, Timeout, …
    }
}
```

It requires a completed setup. The host is a bare hostname in ASCII form, as for `validateCertificateChain`; the port is 443 by default. `validateConnectionBlocking` is the blocking form; it must not be called from the Android main thread.

### HttpsURLConnection

```kotlin
import javax.net.ssl.HttpsURLConnection

val connection = URL("https://api.example.com").openConnection() as HttpsURLConnection
connection.sslSocketFactory = TrustPin.default.makeSSLSocketFactory()
val body = connection.inputStream.bufferedReader().readText()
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

| Mode | Behaviour |
|------|-----------|
| **`TrustPinMode.STRICT`** | Throws `TrustPinError.DomainNotRegistered` for unregistered domains. Recommended for production. |
| **`TrustPinMode.PERMISSIVE`** | Allows unregistered domains to bypass pinning. For development / dynamic endpoints. |

In both modes, a server the system does not trust, a certificate that is not valid for the host, a host that is not a valid DNS hostname, and a server-trust check that does not identify the host are refused; a configuration that cannot be obtained fails closed.

---

## 📊 Error Handling

```kotlin
import cloud.trustpin.kotlin.sdk.TrustPinError

try {
    TrustPin.validateCertificateChain(domain = "api.example.com", chain = chain)
} catch (e: TrustPinError.PlatformTrustFailed) {
    // The system does not trust the chain, or it is not valid for the domain.
} catch (e: TrustPinError.DomainNotRegistered) {
    // Strict mode only: domain is not in your pinning configuration.
} catch (e: TrustPinError.PinsMismatch) {
    // Certificate doesn't match configured pins — potential MITM.
} catch (e: TrustPinError.AllPinsExpired) {
    // All pins for the domain have expired, or the domain has no leaf pin and no certificate authority authorization applies.
} catch (e: TrustPinError.InvalidServerCert) {
    // The domain is not a bare hostname, or the chain is not readable.
} catch (e: TrustPinError.InvalidProjectConfig) {
    // Setup parameters are invalid.
} catch (e: TrustPinError.ErrorFetchingPinningInfo) {
    // Transient network / configuration fetch problem.
} catch (e: TrustPinError.ConfigurationValidationFailed) {
    // Configuration signature validation failed.
} catch (e: TrustPinError.ConfigIntegrityError) {
    // Configuration failed an integrity check — hard stop.
}
```

---

## 🔍 Logging

```kotlin
TrustPin.setLogLevel(TrustPinLogLevel.DEBUG)
// Levels: NONE, ERROR, INFO, DEBUG
```

Set the log level before `setup` for complete logging coverage. Use `ERROR` or `NONE` in production.

---

## 🏗 Best Practices

### Security
- Always use `TrustPinMode.STRICT` in production.
- Rotate pins before expiration; monitor pin-validation failures.
- Use HTTPS for all pinned domains.

### Setup
- Call `TrustPin.setup()` exactly once at app launch.
- Treat setup errors as hard stops — don't continue to construct an unpinned `OkHttpClient`.
- Build OkHttp clients with `trustPin()`; an OkHttp client configured otherwise is not supported.
- Gate on `awaitConfiguration(timeout)` before constructing pinned clients when your app must not run without a validated payload.

### Development workflow
- Start in `TrustPinMode.PERMISSIVE` during development; switch to `STRICT` for production.
- Use `DEBUG` log level when troubleshooting; revert to `ERROR` or `NONE` for release builds.
- On Android, release builds run only on stock production devices; use debug-built variants for development, CI, and emulators. If you need a release-shaped APK on an emulator for QA, declare a non-`release` buildType with `isDebuggable = true` (e.g. a `releaseStaging` variant). Never upload a debuggable APK to Play.
- To support end users on community or custom OS builds — where release builds would otherwise fail with `TrustPinError.UnsupportedDevice` — declare the following inside `<application>` in your manifest:

  ```xml
  <meta-data
      android:name="cloud.trustpin.android.allowNonOemImages"
      android:value="true" />
  ```

  This is a deliberate availability trade-off: it relaxes the SDK's default device policy for production installs so such devices are supported. Emulators remain unsupported for release builds regardless of this opt-out.

---

## 📚 API Reference

### Core API

#### `TrustPin`

Main SDK interface with **dual API design**.

```kotlin
class TrustPin {
    companion object {
        val default: TrustPin
        // id must match [a-zA-Z0-9._-]+ — reverse-DNS ("com.example.app")
        // and the bare "default" reserved name are the two notable cases.
        fun instance(id: String): TrustPin
    }

    // ── Suspend API (recommended for Kotlin) ──────────────────────────────

    suspend fun setup(configuration: TrustPinConfiguration)

    // Fail-closed gate: waits for the configuration to be fetched, signature-
    // verified, and accepted by the SDK's integrity check.
    suspend fun awaitConfiguration(timeout: Long = 30_000)
    fun awaitConfigurationBlocking(timeout: Long = 30_000)

    // Synchronous payload-state read — never triggers a fetch.
    val isConfigurationLoaded: Boolean

    // Offline chain validation; does not authenticate a live connection.
    suspend fun validateCertificateChain(domain: String,
                                         chain: List<X509Certificate>,
                                         timeout: Long = 30_000): TrustPinVerificationOutcome
    suspend fun validateCertificateChain(domain: String,
                                         pemBundle: String,
                                         timeout: Long = 30_000): TrustPinVerificationOutcome

    // Live check of a server: validates the connection it makes, then closes it.
    // Connects directly to the host; the system's HTTP or HTTPS proxy settings are not used.
    suspend fun validateConnection(host: String,
                                   port: Int = 443,
                                   timeout: Long = 30_000): TrustPinVerificationOutcome

    // Configuration changes.
    fun addConfigurationChangeListener(listener: TrustPinConfigurationChangeListener): TrustPinListenerRegistration

    // ── Blocking API (for Java interop) ───────────────────────────────────

    fun setupBlocking(configuration: TrustPinConfiguration)
    fun validateCertificateChainBlocking(domain: String, chain: List<X509Certificate>, timeout: Long = 30_000): TrustPinVerificationOutcome
    fun validateCertificateChainBlocking(domain: String, pemBundle: String, timeout: Long = 30_000): TrustPinVerificationOutcome
    fun validateConnectionBlocking(host: String, port: Int = 443, timeout: Long = 30_000): TrustPinVerificationOutcome

    // ── SSL integration ───────────────────────────────────────────────────

    fun makeSSLSocketFactory(): SSLSocketFactory
    fun makeTrustManager(): X509TrustManager      // only together with a socket factory from the SDK
    fun makeTlsPair(): TlsPair                    // with OkHttp, use trustPin() from trustpin-okhttp

    // ── Attestation headers (used by the OkHttp / Ktor adapters) ──────────

    fun setAttestationProvider(provider: TrustPinAttestationProvider?)
    suspend fun attestationHeaders(request: TrustPinAttestationRequest): Map<String, String>
    fun attestationHeadersBlocking(request: TrustPinAttestationRequest): Map<String, String>

    // ── Logging ───────────────────────────────────────────────────────────

    fun setLogLevel(level: TrustPinLogLevel)
}
```

`timeout` is in milliseconds, default 30 000, clamped to `[10 000, 120 000]`.

#### `TrustPinConfiguration`

```kotlin
data class TrustPinConfiguration(
    val organizationId: String,
    val projectId: String,
    val publicKeys: Map<String, String>,
    val publicKey: String? = null,
    val mode: TrustPinMode = TrustPinMode.STRICT,
    val configurationURL: URL? = null,
    val embeddedConfiguration: EmbeddedConfiguration? = null,
)

sealed interface EmbeddedConfiguration {
    data class Asset(val name: String) : EmbeddedConfiguration   // Android assets/ or JVM classpath
    data class File(val path: String) : EmbeddedConfiguration    // JVM only
}

// Android-only extensions
fun TrustPinConfiguration.withAndroidStorage(context: Context): TrustPinConfiguration
fun TrustPinConfiguration.Companion.fromAssets(
    context: Context,
    fileName: String = "trustpin.json"
): TrustPinConfiguration
```

#### `TrustPinMode`

```kotlin
enum class TrustPinMode {
    STRICT,      // Throws for unregistered domains (production)
    PERMISSIVE   // Allows unregistered domains to bypass pinning (development)
}
```

#### `TrustPinLogLevel`

```kotlin
enum class TrustPinLogLevel(val value: Int) {
    NONE(0), ERROR(1), INFO(2), DEBUG(3)
}
```

#### `TrustPinError`

```kotlin
sealed class TrustPinError : Exception() {
    object InvalidProjectConfig          : TrustPinError()
    object SetupInProgress               : TrustPinError()
    object AlreadyInitialized            : TrustPinError()
    object LockTimeout                   : TrustPinError()
    object NotInitialized                : TrustPinError()
    object ErrorFetchingPinningInfo      : TrustPinError()
    object InvalidServerCert             : TrustPinError()
    object PlatformTrustFailed           : TrustPinError()   // new in 8.0.0
    object PinsMismatch                  : TrustPinError()
    object AllPinsExpired                : TrustPinError()
    object ConfigurationValidationFailed : TrustPinError()
    object DomainNotRegistered           : TrustPinError()
    object Timeout                       : TrustPinError()
    object SSLContextSetupFailed         : TrustPinError()
    object UnsupportedDevice             : TrustPinError()
    object ConfigIntegrityError          : TrustPinError()
}
```

#### Outcome, listeners and registration

```kotlin
class TrustPinVerificationOutcome {
    val isAccepted: Boolean
    val matchedPin: TrustPinMatchedPin      // LEAF_CERTIFICATE, LEAF_KEY, ISSUER_KEY, ROOT_KEY, NO_PIN
    val caCoverage: TrustPinCACoverage      // MATCHED, NOT_MATCHED, NOT_CONFIGURED, UNSUPPORTED,
                                            // EXPIRED, INELIGIBLE_ORIGIN, INVALID_POLICY, UNAVAILABLE
}

interface TrustPinValidationListener {
    fun onValidationFailure(instanceId: String, domain: String, error: TrustPinError, presentedCertificate: X509Certificate?)
    fun onValidationSuccess(instanceId: String, domain: String) {}
    fun onValidationOutcome(instanceId: String, domain: String, outcome: TrustPinVerificationOutcome) {}
}

fun interface TrustPinConfigurationChangeListener {
    fun onConfigurationChange(change: TrustPinConfigurationChange)
}

class TrustPinConfigurationChange {
    val project: String
    val previousVersion: Int?
    val currentVersion: Int?
    val affectedDomains: List<AffectedDomain>   // domain, includesSubdomains
    val reason: Reason                          // NEW_CONFIGURATION, EXPIRY, ORIGIN_CHANGE, CONFIGURATION_LOST
}

class TrustPinListenerRegistration : AutoCloseable {
    override fun close()                        // removes the listener; calling it again does nothing
}
```

### Attestation API (`kotlin-attest`)

See [App attestation](#-app-attestation-kotlin-attest) for usage. The companion
methods act on `TrustPinAttest.default`, which is paired with `TrustPin.default`.

#### `TrustPinAttest`

```kotlin
class TrustPinAttest {
    companion object {
        val default: TrustPinAttest
        // Paired with the TrustPin instance of the same id; accepts the same ids.
        fun instance(id: String): TrustPinAttest
        const val HEADER_NAME: String                     // "TrustPin-Attestation"
        const val ASSERTION_HEADER_NAME: String           // "TrustPin-Assertion"
        fun setLogSink(sink: TrustPinAttestLogSink?)      // null restores logcat
    }

    // ── Setup ─────────────────────────────────────────────────────────────
    suspend fun setup(context: Context, configuration: TrustPinAttestConfiguration)
    fun setupBlocking(context: Context, configuration: TrustPinAttestConfiguration)
    fun prefetch()

    // ── Tokens and headers ───────────────────────────────────────────────
    suspend fun getToken(): String
    fun getTokenBlocking(): String
    suspend fun attestationHeaders(url: String, requestHeaders: Map<String, List<String>> = emptyMap()): Map<String, String>
    fun attestationHeadersBlocking(url: String, requestHeaders: Map<String, List<String>> = emptyMap()): Map<String, String>

    // ── Sensitive operations ─────────────────────────────────────────────
    suspend fun assertionHeaders(payloadDigest: ByteArray): Map<String, String>   // token + TrustPin-Assertion
    fun assertionHeadersBlocking(payloadDigest: ByteArray): Map<String, String>

    // ── Binding ──────────────────────────────────────────────────────────
    fun setTokenBinding(value: String?)
    fun bindToHeader(name: String?)

    // ── State, reset and logging ─────────────────────────────────────────
    val state: TrustPinAttestState
    fun setStateListener(listener: TrustPinAttestStateListener?)
    fun setEventListener(listener: TrustPinAttestEventListener?)
    val events: Flow<TrustPinAttestEvent>
    suspend fun reset()
    fun resetBlocking()
    fun setLogLevel(level: TrustPinAttestLogLevel)   // NONE, ERROR, WARNING, INFO, DEBUG
}
```

#### `TrustPinAttestConfiguration`

```kotlin
class TrustPinAttestConfiguration(
    verifierUrl: String,
    attestedHosts: List<String>,
    val googleCloudProjectNumber: Long? = null,
    val debugToken: String? = null,
)

// Reads the attestation keys from assets/trustpin.json (Java: TrustPinAttestConfigurationAssets.fromAssets)
fun TrustPinAttestConfiguration.Companion.fromAssets(context: Context, fileName: String = "trustpin.json"): TrustPinAttestConfiguration
```

#### `TrustPinAttestState` and `TrustPinAttestError`

Both may gain subclasses in a minor release: give `when` expressions over them an `else` branch.

```kotlin
sealed class TrustPinAttestState {
    object Unavailable : TrustPinAttestState()
    object Attesting   : TrustPinAttestState()
    class Ready(val expiresAtMillis: Long) : TrustPinAttestState()
    class Failed(val error: TrustPinAttestError, val retryAtMillis: Long) : TrustPinAttestState()
}

sealed class TrustPinAttestError : Exception() {
    object InvalidConfiguration : TrustPinAttestError()
    object AlreadyInitialized   : TrustPinAttestError()
    object NotSetUp             : TrustPinAttestError()
    object UnsupportedDevice    : TrustPinAttestError()
    object EvidenceUnavailable  : TrustPinAttestError()
    object BindingRequired      : TrustPinAttestError()
    class AttestationFailed(val reasons: List<String>) : TrustPinAttestError()
    object VerifierUnavailable  : TrustPinAttestError()
    object VerifierIncompatible : TrustPinAttestError()   // your verifier is older than this version requires
    object InvalidDigest        : TrustPinAttestError()   // assertionHeaders: the digest is not 32 bytes
}

sealed class TrustPinAttestEvent {   // for your metrics; may gain subclasses: `when` with `else`
    object KeyGenerated; class KeyReplaced(val count: Int)
    class AttestationSucceeded(val durationMillis: Long); class Refused(val retryAtMillis: Long)
    class AttestationFailed(val reasons: List<String>, val retryAtMillis: Long)
    class RefreshSucceeded(val durationMillis: Long); class RefreshFailed(val error: TrustPinAttestError)
    class WaitEntered(val untilMillis: Long); object WaitCleared
    object DeviceUnsupported; object VerifierUnavailable
    class AssertionSucceeded(val durationMillis: Long); class AssertionFailed(val error: TrustPinAttestError)
}
```

---

## 🔄 Suspend vs Blocking API

TrustPin provides two API styles:

| Feature              | Suspend API                 | Blocking API                  |
|----------------------|-----------------------------|-------------------------------|
| Best for             | Kotlin coroutines           | Java interop, legacy code     |
| Performance          | Non-blocking                | Blocks the calling thread     |
| Cancellation         | Supports coroutine cancellation | None                      |
| Usage context        | `suspend` fns / coroutine builders | Any function context   |

```kotlin
// Suspend (recommended for Kotlin)
suspend fun initialize() {
    TrustPin.setup(configuration)
}

// Blocking (Java interop)
fun initializeFromJava() {
    TrustPin.getDefault().setupBlocking(configuration)
}
```

Blocking APIs must not be called from the Android main thread; they throw `IllegalStateException` if you try.

---

## 🧪 Testing

### Unit test (permissive mode for isolation)

```kotlin
import kotlinx.coroutines.test.runTest
import org.junit.Test

class NetworkTest {
    @Test
    fun `secure network request succeeds`() = runTest {
        TrustPin.setup(
            TrustPinConfiguration(
                organizationId = "test-org",
                projectId      = "test-project",
                publicKeys     = mapOf("es512" to "test-key"),
                mode           = TrustPinMode.PERMISSIVE
            )
        )
        val result = SecureNetworkClient().fetchData()
        assert(result.isNotEmpty())
    }
}
```

### Integration test with `MockWebServer`

```kotlin
import okhttp3.mockwebserver.MockWebServer

class TrustPinIntegrationTest {
    private lateinit var mockServer: MockWebServer

    @Before fun setUp()    { mockServer = MockWebServer().also { it.start() } }
    @After  fun tearDown() { mockServer.shutdown() }

    @Test fun `pinning with mock server`() = runTest {
        TrustPin.setup(
            TrustPinConfiguration(
                organizationId = "test-org",
                projectId      = "test-project",
                publicKeys     = mapOf("es512" to "test-key"),
                mode           = TrustPinMode.PERMISSIVE  // allow mock server
            )
        )
        // Test networking code against mockServer.url("/")
    }
}
```

---

## 🐛 Troubleshooting

### Setup fails with `InvalidProjectConfig`
- Verify organization ID, project ID, and the ES512 public key against the dashboard.
- Check for stray whitespace or newlines in credentials.
- Ensure the ES512 public key is properly base64-encoded.

### Certificate verification fails
- Confirm the domain is registered in the TrustPin dashboard.
- `PlatformTrustFailed`: the system does not trust the server's chain, the certificate does not list the host among its DNS alternative names, or the server presented an empty or too long chain.
- Pass a bare hostname in ASCII form, without scheme, port or path.
- Verify pins haven't expired.
- Test with `TrustPinMode.PERMISSIVE` first.

### OkHttp integration issues
- Ensure TrustPin is initialized before creating `OkHttpClient`.
- Use `trustPin()` from `trustpin-okhttp` (Ktor: `engine { trustPin() }` from `trustpin-ktor`); an OkHttp client configured otherwise is not supported.
- Set your own hostname verifier and connection pool before `trustPin()`, and do not call `sslSocketFactory(...)` or `hostnameVerifier(...)` after it.

### Debug steps
1. Enable debug logging: `TrustPin.setLogLevel(TrustPinLogLevel.DEBUG)`
2. Test in `TrustPinMode.PERMISSIVE` first
3. Re-verify credentials in the dashboard
4. Check network connectivity to `cdn.trustpin.cloud`

---

## 📖 Documentation

- **API reference**: [docs.trustpin.cloud/sdk/kotlin](https://docs.trustpin.cloud/sdk/kotlin)
- **Dashboard**: [app.trustpin.cloud](https://app.trustpin.cloud)
- **Support**: [trustpin.cloud](https://trustpin.cloud/)

## 📝 License

This project is licensed under the TrustPin Binary License Agreement — see [LICENSE](LICENSE).

**Commercial License**: for enterprise licensing or custom agreements, contact [contact@trustpin.cloud](mailto:contact@trustpin.cloud).

**Attribution required**: applications using this software must display *"Uses TrustPin™ technology – https://trustpin.cloud"*.

## 🤝 Support

- 📧 [support@trustpin.cloud](mailto:support@trustpin.cloud)
- 🌐 [https://trustpin.cloud](https://trustpin.cloud)

---

*Built with ❤️ by the TrustPin team*
