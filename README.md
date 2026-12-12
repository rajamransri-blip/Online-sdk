# UniversalSDK Platform

UniversalSDK is an Android/Java-compatible live configuration SDK with Firebase Realtime Database sync, optional Supabase and Cloudinary adapters, JSON-driven theme presets, verified video playback, update prompts, and host-app hooks.

## Current platform modules

- `UniversalSDK`: existing public SDK API and live Firebase config sync.
- `BackendHub`: provider registry for `firebase`, `supabase`, and `cloudinary`.
- `TelegramVerificationService`: runtime-configured Telegram long polling with verify/cancel inline buttons.
- `VideoSx`: optional verified HTTPS video playback using Android `VideoView` and `MediaController`.
- `UpdateSx`: HTTPS-only optional or mandatory update prompt.
- `ThemesSx`: neon-green theme tokens and recursive host-view styling.
- `sdk/src/main/resources/universalsdk/`: theme and JSON-driven UI presets.

## Basic integration

```java
UniversalSDK.init(this);
UniversalSDK.configurePlatform(new PlatformConfig.Builder()
        .allowRemoteJs(false)
        .requireHttps(true)
        .build());
UniversalSDK.attachActivity(this);
```

`allowRemoteJs` is deliberately opt-in. Existing demo code enables it explicitly because the sample starter pack contains JavaScript functions.

## Multi-backend configuration

```java
UniversalSDK.configurePlatform(new PlatformConfig.Builder()
        .supabase("https://YOUR_PROJECT.supabase.co", "YOUR_ANON_KEY")
        .cloudinary("YOUR_CLOUD_NAME", "YOUR_UNSIGNED_UPLOAD_PRESET")
        .build());

String rows = UniversalSDK.backends().get("supabase", "profiles?select=*");
String asset = UniversalSDK.backends().get("cloudinary", "my-folder/logo.png");
```

Use only a Supabase anon key in an APK. Never ship a Supabase service-role key, Cloudinary API secret, Firebase database admin token, or Telegram bot token in a public repository. Prefer a server-side broker and short-lived tokens for privileged operations.

## Telegram verification and VideoSx

```java
UniversalSDK.configurePlatform(new PlatformConfig.Builder()
        .telegram(BuildConfig.TELEGRAM_BOT_TOKEN, BuildConfig.TELEGRAM_CHAT_ID)
        .build());

VideoSx.Config video = new VideoSx.Config();
video.url = "https://cdn.example.com/video.mp4";
video.requireVerification = true;
video.deviceName = Build.MANUFACTURER + " " + Build.MODEL;
VideoSx.show(this, video, UniversalSDK.telegram(), () -> {
    // Verification cancelled, failed, or timed out.
});
```

The bot token must come from a secure runtime/build-secret channel. The service sends a request containing the device label and provides `Verify` and `Cancel` buttons. For production authentication, the Telegram callback should also be checked server-side; a client-only bot token flow is not sufficient for high-value access control.

## Updates and theme

```java
UpdateSx.Config update = new UpdateSx.Config();
update.title = "NEW SDK UPDATE";
update.message = "Install the latest secure build.";
update.url = "https://example.com/app.apk";
update.mandatory = false;
UpdateSx.show(this, update);

ThemesSx.apply(rootView, ThemesSx.Theme.neonGreen());
```

## Build and release notes

The SDK uses Android platform UI classes for VideoSx, so no mandatory media dependency is required for basic playback. A host app may use its own Media3/ExoPlayer dependency when advanced DRM, playlists, or adaptive streaming are needed.

The repository currently contains GitHub Actions workflows and a sample app. Before production release, add a Gradle wrapper, run `assembleRelease`, lint, unit tests, and verify Firebase/Supabase security rules. The Firebase configuration file is application configuration, not a database security boundary.

## Security baseline

- Use HTTPS only in production.
- Keep remote JavaScript disabled unless the config is trusted and signed.
- Validate remote function names, URLs, payload sizes, and execution time.
- Do not use a hardcoded admin PIN in a release app.
- Do not put Telegram bot tokens, Cloudinary secrets, Supabase service-role keys, or Firebase admin credentials in the SDK or APK.
- Apply Firebase Realtime Database rules and server-side authorization.
