package com.example.data

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

class VoiceNoteController(private val context: Context) {
    private var recorder: MediaRecorder? = null
    private var recordFile: File? = null
    private var recordStartMs: Long = 0L

    private var player: MediaPlayer? = null
    private var playFile: File? = null

    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    private val _playingMessageId = MutableStateFlow<String?>(null)
    val playingMessageId: StateFlow<String?> = _playingMessageId.asStateFlow()

    data class RecordedClip(
        val audioBytes: ByteArray,
        val durationMs: Long
    )

    fun startRecording(): Result<Unit> = runCatching {
        stopPlayback()
        releaseRecorder()
        val file = File(context.cacheDir, "fz_voice_rec_${System.currentTimeMillis()}.m4a")
        val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }
        mr.setAudioSource(MediaRecorder.AudioSource.MIC)
        mr.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
        mr.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
        mr.setAudioEncodingBitRate(32_000)
        mr.setAudioSamplingRate(16_000)
        mr.setMaxDuration(30_000)
        mr.setOutputFile(file.absolutePath)
        mr.prepare()
        mr.start()
        recorder = mr
        recordFile = file
        recordStartMs = System.currentTimeMillis()
        _isRecording.value = true
    }.onFailure {
        releaseRecorder()
    }

    fun stopAndRead(): RecordedClip? {
        val dur = (System.currentTimeMillis() - recordStartMs).coerceIn(300L, 30_000L)
        val file = recordFile
        runCatching { recorder?.stop() }
        releaseRecorder()
        val bytes = runCatching {
            if (file != null && file.exists() && file.length() in 100L..300_000L) {
                file.readBytes()
            } else {
                null
            }
        }.getOrNull()
        runCatching { file?.delete() }
        recordFile = null
        return if (bytes != null) RecordedClip(bytes, dur) else null
    }

    fun cancelRecording() {
        runCatching { recorder?.stop() }
        releaseRecorder()
        runCatching { recordFile?.delete() }
        recordFile = null
    }

    fun togglePlay(messageId: String, audioBytes: ByteArray) {
        if (_playingMessageId.value == messageId) {
            stopPlayback()
            return
        }
        stopPlayback()
        runCatching {
            val tmp = File(context.cacheDir, "fz_voice_play_${System.currentTimeMillis()}.m4a")
            tmp.writeBytes(audioBytes)
            val mp = MediaPlayer().apply {
                setDataSource(tmp.absolutePath)
                setOnCompletionListener {
                    stopPlayback()
                }
                prepare()
                start()
            }
            player = mp
            playFile = tmp
            _playingMessageId.value = messageId
        }.onFailure {
            stopPlayback()
        }
    }

    fun stopPlayback() {
        runCatching { player?.stop() }
        runCatching { player?.release() }
        player = null
        runCatching { playFile?.delete() }
        playFile = null
        _playingMessageId.value = null
    }

    private fun releaseRecorder() {
        runCatching { recorder?.release() }
        recorder = null
        _isRecording.value = false
    }

    fun dispose() {
        cancelRecording()
        stopPlayback()
    }
}
