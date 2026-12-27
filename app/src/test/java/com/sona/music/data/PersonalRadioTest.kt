// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.data

import com.sona.music.model.Song
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class PersonalRadioTest {
    private fun recommendations(prefix: String = "h") = List(6) { index ->
        RadioRecommendation(Song("$prefix$index", "曲目 $index", "艺人", "专辑", "3:00", 0,
            hash = "$prefix-hash-$index", mixSongId = (prefix.hashCode().toLong() and 0x7fffffffL) * 100 + index + 1L), "mark-$prefix-$index", "${100 + index}")
    }

    @Test fun albumMetadataOnlyUpdatesTheMatchingCommittedOccurrence() = runTest {
        val radio = PersonalRadio({ _, _ -> recommendations() }, { 7L }, scope = backgroundScope)
        radio.preview()
        val choice = radio.prepare()!!
        assertTrue(radio.commit(choice))
        val current = radio.state.value.current!!
        val updated = current.song.copy(album = "补全专辑")
        assertFalse(radio.updateCurrentMetadata("wrong-key", updated))
        assertTrue(radio.updateCurrentMetadata(current.key, updated))
        assertEquals("补全专辑", radio.state.value.current!!.song.album)
        assertEquals(current.recommendation.curMark, radio.state.value.current!!.recommendation.curMark)
    }

    @Test fun previewsDoNotActivatePlaybackAndFailedCandidatesAreNotConsumed() = runTest {
        val radio = PersonalRadio({ _, _ -> recommendations() }, { 7L }, scope = backgroundScope)
        radio.preview()
        assertFalse(radio.state.value.active)
        val selected = radio.state.value.buffer[2]
        val first = radio.prepare(selected.key)!!
        assertEquals(6, radio.state.value.buffer.size)
        assertNull(radio.state.value.current)
        radio.fail(first, "network")
        assertEquals(6, radio.state.value.buffer.size)
        assertFalse(radio.commit(first))
        val retry = radio.prepare(selected.key)!!
        assertTrue(radio.commit(retry))
        assertTrue(radio.state.value.active)
        assertEquals(selected.song.id, radio.state.value.current!!.song.id)
        assertEquals(5, radio.state.value.buffer.size)
        assertFalse(radio.commit(retry))
    }

    @Test fun dislikeFeedbackUsesTheOccurrenceMarkAndSecondsExactlyOnce() = runTest {
        val requests = mutableListOf<RadioRequest>()
        val radio = PersonalRadio({ request, _ -> requests += request; recommendations() }, { 7L }, scope = backgroundScope)
        radio.preview(RadioMode.NICHE)
        radio.commit(radio.prepare()!!)
        val rejected = radio.state.value.current!!
        radio.rejectCurrent(32_999)
        radio.rejectCurrent(33_000)
        runCurrent()
        val feedback = requests.filter { it.action == "garbage" }.single()
        assertEquals(RadioMode.NICHE, feedback.mode)
        assertEquals(32L, feedback.playtimeSeconds)
        assertEquals(rejected.recommendation.curMark, feedback.track!!.curMark)
        assertFalse(feedback.overplay!!)
        assertFalse(radio.state.value.canResume)
        radio.commit(radio.prepare()!!)
        runCurrent()
        assertEquals(1, requests.count { it.track?.song?.id == rejected.song.id })
        assertTrue(radio.state.value.buffer.none { sameSong(it.song, rejected.song) })
    }

    @Test fun accountAndModeChangesRejectLateRequestsAndCandidateCommits() = runTest {
        var account = 7L
        val gate = CompletableDeferred<Unit>()
        val radio = PersonalRadio({ request, _ ->
            if (request.mode == RadioMode.HEART) gate.await()
            recommendations(request.mode.wire)
        }, { account }, scope = backgroundScope)
        val slow = async { radio.preview(RadioMode.HEART) }
        runCurrent()
        radio.preview(RadioMode.QUICK)
        gate.complete(Unit); slow.await()
        assertEquals(RadioMode.QUICK, radio.state.value.mode)
        assertTrue(radio.state.value.buffer.all { it.mode == RadioMode.QUICK })
        val choice = radio.prepare()!!
        account = 8L; radio.setAccount(account)
        assertFalse(radio.commit(choice))
        assertTrue(radio.state.value.buffer.isEmpty())
        assertNull(radio.state.value.current)
    }

    @Test fun activeRadioRefillsWithPlayRatherThanLoopingOrResettingTheSession() = runTest {
        var calls = 0
        val requests = mutableListOf<RadioRequest>()
        val radio = PersonalRadio({ request, _ -> requests += request; calls++; recommendations("batch$calls").take(1) },
            { 7L }, scope = backgroundScope)
        radio.preview()
        val epoch = radio.state.value.epoch
        radio.commit(radio.prepare()!!)
        runCurrent()
        val next = radio.prepare(positionMs = 180_000, natural = true)!!
        assertNotEquals(radio.state.value.current!!.key, next.track.key)
        radio.commit(next)
        runCurrent()
        assertEquals(epoch, radio.state.value.epoch)
        assertEquals(1, requests.count { it.action == "login" })
        assertTrue(requests.any { it.action == "play" && it.overplay == true })
    }

    @Test fun failedModeChangeRetainsCoherentOldPreviewAndDoesNotStealNormalPlayback() = runTest {
        val radio = PersonalRadio({ request, _ -> if (request.mode == RadioMode.QUICK) error("offline") else recommendations() },
            { 7L }, scope = backgroundScope)
        radio.preview()
        val previous = radio.state.value.display
        assertNull(radio.preview(RadioMode.QUICK))
        assertEquals(RadioMode.HEART, radio.state.value.mode)
        assertEquals(previous, radio.state.value.display)
        assertFalse(radio.state.value.active)
        assertFalse(radio.state.value.busy)
        assertNotNull(radio.state.value.error)
    }
    @Test fun feedbackArrivalDoesNotConsumeAnUncommittedCandidateAndRetryKeepsTheSelectedSong() = runTest {
        val radio = PersonalRadio({ _, _ -> recommendations() }, { 7L }, scope = backgroundScope)
        radio.preview(); radio.commit(radio.prepare()!!)
        val chosen = radio.state.value.buffer[2]
        radio.completeCurrent(180_000)
        val pending = radio.prepare(chosen.key)!!
        runCurrent() // completed occurrence feedback returns during audio URL resolution
        assertTrue(radio.state.value.buffer.any { it.key == chosen.key })
        radio.fail(pending, "decoder failed")
        assertEquals(chosen.song.id, radio.prepare()!!.track.song.id)
    }

    @Test fun failedPlaybackIsNotReportedAsAnAdvanceAndDislikeKeepsTheLastActuallyPlayedClock() = runTest {
        val requests = mutableListOf<RadioRequest>()
        val radio = PersonalRadio({ request, _ -> requests += request; recommendations() }, { 7L }, scope = backgroundScope)
        radio.preview(); radio.commit(radio.prepare()!!)
        val playing = radio.state.value.current!!
        radio.notePosition(playing.song.id, 42_900)
        val failed = radio.prepare(radio.state.value.buffer[1].key, positionMs = 42_900)!!
        radio.fail(failed, "decoder")
        runCurrent()
        assertEquals(0, requests.count { it.track != null })
        radio.rejectCurrent(0, failed.track.song.id)
        runCurrent()
        assertEquals(42L, requests.single { it.action == "garbage" }.playtimeSeconds)
    }

}
