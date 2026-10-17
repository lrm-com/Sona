# Detail artwork and artist identity

## Artwork

`DetailArtworkTheme` owns the current page cover and its derived colors. It never
reads the global theme settings, Monet, the playing song, or `Song.accent`.
Artists must supply artist artwork, not a seed song's album artwork. Missing or
failed covers use a neutral dark fallback. The local content color is explicitly
white so a light global theme cannot leak black text into these pages.

The cover is decoded once (software bitmap, bounded at 1080px). A working bitmap
with a 96px maximum side is processed with three separable, edge-clamped box blur
passes. This is real image filtering, not only thumbnail upscaling, and has the
same implementation on Android 11 and Android 12+. Source, blurred image and
palette are cached together in a 16MiB LRU. No filtering happens during scrolling.
Colors come from the lower half of the cover and are constrained to readable dark
backgrounds. The entire detail list, including sticky chrome, shares this palette;
the mini-player and global application theme remain outside this local scope.

`ImmersiveCoverHeader` places both images in the same full-size crop bounds. The
sharp layer fades out with an offscreen `DstIn` mask; an additional gradient merges
the artwork into the exact list background. There is no separate 260dp foreground
image cut-off. Header content sits in the lower transition area, without the old
96dp empty bottom padding.

## Artist API reference

Checked against EchoMusic commit `36a80899052785d26ee5d5101d4bbcf0908d7947`
and its pinned KuGouMusicApi server `ba3645f2c89e6b9d4fec82ff783c15287e4c5f43`.
These are direct upstream requests, not guesses based on the renderer route names:

| Echo renderer route | Pinned server module | Direct request |
| --- | --- | --- |
| `/artist/audios/new` | `artist_audios_new.js` | GET gateway `/openapi/kmr/v2/audio_group/author`, page size <= 100, kg-tid 36 |
| `/artist/albums` | `artist_albums.js` | POST gateway `/kmr/v1/author/albums`, x-router openapi, kg-tid 36 |
| `/artist/detail` | `artist_detail.js` | POST gateway `/kmr/v3/author`, x-router openapi, kg-tid 36 |
| `/krm/audio` | `krm_audio.js` | POST gateway `/kmr/v2/audio`, fields `album_info,base,authors.base`, x-router openapi, KG-TID 238 |

All artist entry points now resolve identity before requesting either tab:
known per-author ID -> known song artist ID -> album_audio_id metadata completion
-> unique exact author-search match. Ambiguous or unresolved names produce a
retryable error, not a first-page song/album keyword search masquerading as a
complete artist catalogue. Metadata IDs must be album_audio_id/MixSongID, not
plain audio_id. Artist arrays retain each person's ID, name and artwork in both
offline content and the playback queue; older caches remain readable.

The album loop no longer stops silently after ten pages. Cancelled album loading
is not marked complete. Song pagination safety caps or repeated pages with a
`hasMore` flag are reported as incomplete, rather than silently successful.
Partial failures keep loaded rows visible and expose a retry action.

## Validation

- JVM tests: `SongArtistsTest`, `DetailArtworkBlurTest`, `PagedSongLoaderTest`.
- Full project command: `bash gradlew testDebugUnitTest assembleDebug`.
- This workspace initially has no Java installation or Android SDK. An isolated
  Kotlin 2.0.21/JRE 21 harness was provisioned outside the repository and passed
  the eight blur/pagination test methods using the actual production sources.
  That harness stubs Android logging and the gateway's page value type; it is not
  an Android build, full JUnit run, API integration test, or device validation.
- Kotlin syntax parsing and `git diff --check` were also checked.

Device acceptance still required on Android 11 and 12+ (including 16):

1. Portrait, text-heavy album cover, landscape artwork and missing artwork;
   cold/warm cache, initial layout and scrolling: no horizontal seam or repeated
   recognizable image; short lists must retain their expanded title at the top.
2. Change manual/Monet/current-song colors while viewing a detail page: that page's
   cover-derived background remains unchanged; test with a light global theme too.
3. Open the same artist from home, search, playlist, album tracks and restored
   queue: inspect identical artist ID and catalogue with the same sort order.
4. Multi-author choice: each selected person uses their own ID. Test missing IDs,
   duplicate author names, metadata failure, later-page failure and retry.
5. Switch tabs or navigate away mid-request: no wrong-artist artwork, stale rows,
   false completion or album truncation after a cancelled partial load.
