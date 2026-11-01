# EchoMusic protocol review

Compared against EchoMusic commit `d701691c44a5999524c65518e8fb7374817eb4c1` and its KuGouMusicApi submodule `62730f900dc9fdc51396a663b3d33a6c4c704046`.

- `personal_fm.js`: `/v2/personal_recommend`, Android signing, `persnfm.service.kugou.com` router and recommendation/feedback fields.
- `krm_audio.js`: `/kmr/v2/audio` uses `album_audio_id` as `entity_id`, Android signing, `openapi.kugou.com` router and `KG-TID: 238`. Never substitute an `audio_id` for an `album_audio_id`.
- `captcha_sent.js` uses plain HTTP to `login.user.kugou.com`; `user_grade_info.js` also uses HTTP. The upstream `song_url_new.js` uses HTTP gateway and a tracker router. HTTP requests may expose their contents; compatibility with HTTPS needs live endpoint verification before changing transport. Do not treat a signature as transport encryption.
- Sona's tracker fallback currently uses a direct HTTP tracker endpoint rather than the upstream gateway routing. It can send a VIP token over cleartext: do not assume this is safe. Review transport and server compatibility before use in a release.
- Legacy and encrypted session preferences are excluded from cloud backup and device transfer. Credentials migrate to Android Keystore-backed encrypted preferences; a successful encrypted write is required before deleting the old values. Device migration and key-loss behavior must be validated before release.
