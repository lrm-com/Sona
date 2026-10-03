# Sona

Sona is a compact Android music client concept built with Kotlin, Jetpack Compose,
Material 3, and Media3.

## Current scaffold

- Home recommendations: song list and playlist rail
- Profile: login entry, history, liked music, created and collected playlists
- Settings: system/light/dark mode, Android 12+ dynamic color, seed palettes
- Cache management: storage usage, adjustable 256 MB to 4 GB limit, clear action
- Player: swipe left for song details, center now-playing, swipe right for lyrics
- Queue bottom sheet and MediaSessionService foundation
- EchoMusic-compatible KuGou route contract and daily VIP coordinator

The UI currently uses local demo content. `EchoCompatibleKugouGateway` targets a
self-hosted EchoMusic-compatible KuGouMusicApi service. Direct calls to KuGou's
official endpoints require the complete signing, device identity, verification,
and encryption implementation pinned by EchoMusic; Sona does not substitute an
incomplete signing implementation.

## EchoMusic API reference

Reference commit: `MakcRe/KuGouMusicApi@283f1e97b110726b208a64b486a657c0fc0a6126`

- Platform: `lite`
- QR login: `/login/qr/key`, `/login/qr/create`, `/login/qr/check`
- User: `/user/detail`, `/user/vip/detail`, `/user/history`, `/user/playlist`
- Discovery: `/everyday/recommend`, `/playlist/recommend`
- Playback: `/song/url`, `/song/url/new`, `/search/lyric`, `/lyric`
- Daily VIP: `/youth/day/vip?receive_day=YYYY-MM-DD`, then `/youth/day/vip/upgrade`

Automatic VIP claiming is opt-in and intended to run once per local calendar day
after a valid login session has been restored.

## Build

Set `sdk.dir` in `local.properties`, then run:

```powershell
.\gradlew.bat :app:assembleDebug
```

For an EchoMusic-compatible backend, add the gateway URL to `gradle.properties`
or pass it on the command line:

```properties
KUGOU_GATEWAY_URL=https://your-host.example
```
