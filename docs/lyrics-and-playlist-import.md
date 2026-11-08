# Lyrics on media surfaces and playlist-link import

## Lyrics

Sona publishes the timed lyric lines for the current song to the playback service. The service resolves the line at the current Media3 position and shares it with the system playback notification, Bluetooth media metadata, and the optional floating window.

- Notification lyrics are off by default. Off: title is the song title and the content line is `artist · album`. On: title is the current lyric line and the content line is `artist · song title`.
- Bluetooth lyrics are independently off by default. When enabled, the current lyric is sent as the media title; artist and album-artist metadata use `artist · song title`. Off restores the normal song title, artist, and album metadata.
- Floating lyrics have an independent toggle in Settings and a quick toggle in the playback notification. Android's special “display over other apps” access is required. The draggable window has a transparent lyric surface; tapping it temporarily reveals font-size, lock, and close controls. Font size, text color, and alignment are configurable in Settings. The window is hidden when no line is available.

Bluetooth receivers choose which metadata fields to display and how to lay them out. Sona sends the requested fields, but individual car head units may not render the byline or live title updates consistently. This is not a standardized, universally supported AVRCP lyrics channel.

## Playlist links

The “Mine” screen exposes link import for a signed-in account. Sona submits the URL to KuGou's cloud import task API and polls until completion; matching is performed by the service, not by a local best-effort search loop. The import output is a cloud playlist, after which the account's library is refreshed. If the user stops observing or the client times out, the cloud task may continue.

Protocol review is based on EchoMusic `713e995bf349fb34da817d4e25bc4dcbd015aa12` and its KuGouMusicApi server submodule `5d6c9f7b180279c9dd08bc6f7159de52a856d587`:

- `POST /assetservice/import/v1/add_task` with `task_type=0` and the external URL;
- `POST /assetservice/import/v1/query_task_status` until status 3 (complete) or 10+ (failed);
- `POST /pubsongs/v1/query_task` to retrieve the completed playlist summary.

These are signed native KuGou gateway requests. Automated tests use intercepted fixture responses; they do not contact or modify a live account.
