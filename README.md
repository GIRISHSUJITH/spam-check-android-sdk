# Spam Check – Android SDK

Checks whether a message (SMS, chat, email) or a website is spam using the spam API.

## Add to an app

Copy `spamcheck-release.aar` into the app's `libs` folder, then in `app/build.gradle.kts`:

```kotlin
dependencies {
    implementation(files("libs/spamcheck-release.aar"))
}
```

## Use

```kotlin
val spamCheck = SpamCheckClient()

spamCheck.checkMessageAsync(smsText) { result ->
    if (result.isSpam) showWarning() else showNotSpam()
}

spamCheck.checkUrlAsync("https://example.com") { result ->
    if (result.isSpam) showWarning() else showNotSpam()
}
```

Messages are checked by the links inside them. A message with no link returns `NoLink` without calling the API.
For websites, only the site address (`https://host/`) is sent.

Timeouts, server errors (502/503/504) and network drops are retried up to 3 times (after 2, 4 and 6 seconds).

Results arrive on the main thread. `checkMessage()` and `checkUrl()` are the blocking versions for background threads.
Create one client and reuse it.

## Results

| Result | Meaning |
|---|---|
| `Spam(category, description)` | Spam |
| `Safe(description)` | Not spam |
| `NoLink` | Message has no link, so it isn't checked and no request is made |
| `Error(reason, message, httpStatus)` | Couldn't check: `INVALID_API_KEY`, `NO_BALANCE`, `TIMEOUT`, `NETWORK`, `SERVER`, `INVALID_INPUT` (empty message or not a website address), `UNKNOWN` |

## Settings (optional)

The API key is built in. To change other settings:

```kotlin
SpamCheckConfig(
    timeoutMillis = 60_000,
    cacheMinutes = 60,
    maxRetries = 3
)
```

## Build

```
./gradlew :spamcheck:assembleRelease
```

Output: `spamcheck/build/outputs/aar/spamcheck-release.aar`

`spam-check-app` is a ready-to-use app built from this SDK: it loads the phone's SMS, checks websites, and marks each one Spam or Not spam.
