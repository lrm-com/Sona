# Sona

Sona is an independent third-party KuGou music client concept for Android, built with Kotlin, Jetpack Compose, Material 3, and Media3. It is not affiliated with or endorsed by KuGou. KuGou trademarks, music, artwork and other service content belong to their respective owners; this project does not grant rights to them.

Source code is licensed under GPL-3.0-or-later; see [LICENSE](LICENSE). Third-party components and assets retain their own licenses.

## Current app

- Home: heart/niche/quick personal Radio with animated candidates, plus song and playlist recommendations
- Profile: login entry, history, liked music, created and collected playlists
- Playlist collection / removal and multi-song additions with account-scoped confirmation, duplicate checks and partial-failure retry
- Settings: system/light/dark mode, Android 12+ dynamic color, seed palettes
- Cache management: storage usage, adjustable 256 MB to 4 GB limit, clear action
- Player: swipe left for song details, center now-playing, swipe right for lyrics
- Queue bottom sheet and MediaSessionService foundation
- Timed lyric display in notifications, Bluetooth media metadata, and a draggable floating overlay toggled from the playback notification (requires Android overlay access)
- External playlist-link import through KuGou cloud import tasks
- EchoMusic-compatible KuGou route contract and daily VIP coordinator

External playlist imports use the KuGou `assetservice/import` asynchronous task flow reviewed against EchoMusic and its pinned KuGouMusicApi adapter. Bluetooth lyric presentation depends on the receiving head unit/device.

The app uses `KugouDirectClient` for native signed requests. UI/network regression
fixtures are offline or intercepted; a passing fixture is not live-account validation.
`EchoCompatibleKugouGateway` remains an optional adapter to a self-hosted compatible service.

See [state and player architecture](docs/state-theme-and-player.md),
[Radio, batch actions and lyric correctness](docs/radio-and-library.md), and
[lyrics on media surfaces and playlist-link import](docs/lyrics-and-playlist-import.md).

## EchoMusic API reference

Original adapter reference: `MakcRe/KuGouMusicApi@283f1e97b110726b208a64b486a657c0fc0a6126`.
New playlist collection/metadata contracts are checked against EchoMusic
`4a641804bad8b97d8951dab6916651e825a78115` and its server submodule
`514f870db7e60ca37bc5535be5da36d32b571c6f`; see the refinement document for details.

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
