// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.playback

import com.sona.music.data.RadioMode
import java.util.UUID

/** MediaSessionService is exported for system controls. Private account-feedback intents must
 * still originate in this process and be consumed once, not be forgeable by another app. */
internal class RadioCommandGate(private val now: () -> Long = System::currentTimeMillis) {
    data class Command(val userId: Long, val action: String, val mode: RadioMode?, val key: String?, val issued: Long)
    private val commands = linkedMapOf<String, Command>()

    @Synchronized fun issue(userId: Long, action: String, mode: RadioMode?, key: String?): String {
        require(action in setOf("play", "previous", "dislike", "reload"))
        commands.entries.removeAll { now() - it.value.issued > 30_000L }
        while (commands.size >= 16) commands.remove(commands.keys.first())
        val nonce = UUID.randomUUID().toString()
        commands[nonce] = Command(userId, action, mode, key, now())
        return nonce
    }

    @Synchronized fun consume(nonce: String?, userId: Long?): Command? {
        if (nonce == null) return null
        return commands.remove(nonce)?.takeIf { it.userId == userId && now() - it.issued in 0L..30_000L }
    }

    @Synchronized fun clear() { commands.clear() }
}
