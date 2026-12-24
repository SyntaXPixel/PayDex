package com.example.util

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File

class AudioRecorderManager(private val context: Context) {

    private var mediaRecorder: MediaRecorder? = null
    private var mediaPlayer: MediaPlayer? = null
    private var currentRecordingFile: File? = null
    private var recordingStartTime: Long = 0L

    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    private val _recordingDurationSec = MutableStateFlow(0)
    val recordingDurationSec: StateFlow<Int> = _recordingDurationSec.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _playbackProgressSec = MutableStateFlow(0)
    val playbackProgressSec: StateFlow<Int> = _playbackProgressSec.asStateFlow()

    private val _playbackDurationSec = MutableStateFlow(0)
    val playbackDurationSec: StateFlow<Int> = _playbackDurationSec.asStateFlow()

    private var timerJob: Job? = null
    private var playbackJob: Job? = null

    fun startRecording(): Boolean {
        stopPlayback()
        try {
            val dir = File(context.filesDir, "voice_notes").apply { mkdirs() }
            val file = File(dir, "vn_${System.currentTimeMillis()}.m4a")
            currentRecordingFile = file

            val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }

            recorder.setAudioSource(MediaRecorder.AudioSource.MIC)
            recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            recorder.setAudioEncodingBitRate(128000)
            recorder.setAudioSamplingRate(44100)
            recorder.setOutputFile(file.absolutePath)
            recorder.prepare()
            recorder.start()

            mediaRecorder = recorder
            recordingStartTime = System.currentTimeMillis()
            _isRecording.value = true
            _recordingDurationSec.value = 0

            timerJob?.cancel()
            timerJob = CoroutineScope(Dispatchers.Main).launch {
                while (_isRecording.value) {
                    delay(500L)
                    val elapsed = ((System.currentTimeMillis() - recordingStartTime) / 1000).toInt()
                    _recordingDurationSec.value = elapsed
                }
            }
            return true
        } catch (e: Exception) {
            Log.e("AudioRecorderManager", "startRecording failed", e)
            cleanupRecorder()
            return false
        }
    }

    fun stopRecording(): Pair<String, Int>? {
        if (!_isRecording.value) return null
        timerJob?.cancel()
        timerJob = null
        _isRecording.value = false
        val durationSec = ((System.currentTimeMillis() - recordingStartTime) / 1000).toInt().coerceAtLeast(1)
        val file = currentRecordingFile
        var stoppedCleanly = false
        try {
            mediaRecorder?.stop()
            stoppedCleanly = true
        } catch (e: Exception) {
            Log.e("AudioRecorderManager", "Error stopping recorder", e)
        } finally {
            cleanupRecorder()
        }

        if (stoppedCleanly && file != null && file.exists() && file.length() > 0) {
            return file.absolutePath to durationSec
        }
        file?.delete()
        currentRecordingFile = null
        return null
    }

    fun cancelRecording() {
        timerJob?.cancel()
        timerJob = null
        try {
            if (_isRecording.value) {
                mediaRecorder?.stop()
            }
        } catch (_: Exception) {}
        cleanupRecorder()
        _isRecording.value = false
        _recordingDurationSec.value = 0
        currentRecordingFile?.delete()
        currentRecordingFile = null
    }

    private fun cleanupRecorder() {
        try {
            mediaRecorder?.reset()
            mediaRecorder?.release()
        } catch (_: Exception) {}
        mediaRecorder = null
    }

    fun playAudio(filePath: String?, fallbackDurationSec: Int = 10, onComplete: (() -> Unit)? = null): Boolean {
        stopPlayback()
        if (filePath.isNullOrBlank()) return false
        val file = File(filePath)
        if (!file.exists()) return false

        try {
            val player = MediaPlayer().apply {
                setDataSource(filePath)
                prepare()
            }
            mediaPlayer = player
            val durMs = player.duration
            val totalSec = if (durMs > 0) (durMs / 1000).coerceAtLeast(1) else fallbackDurationSec
            _playbackDurationSec.value = totalSec
            _playbackProgressSec.value = 0
            _isPlaying.value = true

            player.setOnCompletionListener {
                _isPlaying.value = false
                _playbackProgressSec.value = 0
                playbackJob?.cancel()
                playbackJob = null
                onComplete?.invoke()
            }

            player.setOnErrorListener { _, _, _ ->
                stopPlayback()
                onComplete?.invoke()
                true
            }

            player.start()

            playbackJob?.cancel()
            playbackJob = CoroutineScope(Dispatchers.Main).launch {
                while (_isPlaying.value && (player.isPlaying)) {
                    val currentPos = player.currentPosition / 1000
                    _playbackProgressSec.value = currentPos
                    delay(250L)
                }
            }
            return true
        } catch (e: Exception) {
            Log.e("AudioRecorderManager", "Error playing audio", e)
            stopPlayback()
            return false
        }
    }

    fun pausePlayback() {
        try {
            if (mediaPlayer?.isPlaying == true) {
                mediaPlayer?.pause()
                _isPlaying.value = false
                playbackJob?.cancel()
            }
        } catch (_: Exception) {}
    }

    fun resumePlayback() {
        val player = mediaPlayer ?: return
        try {
            player.start()
            _isPlaying.value = true
            playbackJob?.cancel()
            playbackJob = CoroutineScope(Dispatchers.Main).launch {
                while (_isPlaying.value && player.isPlaying) {
                    val currentPos = player.currentPosition / 1000
                    _playbackProgressSec.value = currentPos
                    delay(250L)
                }
            }
        } catch (_: Exception) {}
    }

    fun seekTo(seconds: Int) {
        try {
            mediaPlayer?.seekTo(seconds * 1000)
            _playbackProgressSec.value = seconds
        } catch (_: Exception) {}
    }

    fun stopPlayback() {
        playbackJob?.cancel()
        try {
            if (mediaPlayer?.isPlaying == true) {
                mediaPlayer?.stop()
            }
            mediaPlayer?.release()
        } catch (_: Exception) {}
        mediaPlayer = null
        _isPlaying.value = false
        _playbackProgressSec.value = 0
    }

    fun release() {
        cancelRecording()
        stopPlayback()
    }
}

object AudioRecorderHelper {

    fun getOrCreateSampleAudioFile(context: Context): String {
        val dir = File(context.filesDir, "voice_notes").apply { mkdirs() }
        val file = File(dir, "sample_voice_note.wav")
        if (file.exists() && file.length() > 500) return file.absolutePath
        try {
            val sampleRate = 16000
            val durationSec = 6
            val numSamples = sampleRate * durationSec
            val pcmData = ByteArray(numSamples * 2)

            for (i in 0 until numSamples) {
                val t = i.toDouble() / sampleRate
                // Warm chord chime: C5 (523.25) + E5 (659.25) + G5 (783.99) with natural exponential decay
                val env = Math.exp(-t * 0.85) * (1.0 - Math.exp(-t * 25.0))
                val wave = 0.5 * Math.sin(2.0 * Math.PI * 523.25 * t) +
                           0.3 * Math.sin(2.0 * Math.PI * 659.25 * t) +
                           0.2 * Math.sin(2.0 * Math.PI * 783.99 * t)
                val sample = (wave * env * 22000.0).toInt().coerceIn(-32767, 32767).toShort()
                pcmData[i * 2] = (sample.toInt() and 0xFF).toByte()
                pcmData[i * 2 + 1] = ((sample.toInt() shr 8) and 0xFF).toByte()
            }

            val totalDataLen = pcmData.size + 36
            val header = ByteArray(44)
            // 'RIFF'
            header[0] = 'R'.code.toByte()
            header[1] = 'I'.code.toByte()
            header[2] = 'F'.code.toByte()
            header[3] = 'F'.code.toByte()
            header[4] = (totalDataLen and 0xff).toByte()
            header[5] = ((totalDataLen shr 8) and 0xff).toByte()
            header[6] = ((totalDataLen shr 16) and 0xff).toByte()
            header[7] = ((totalDataLen shr 24) and 0xff).toByte()
            // 'WAVE'
            header[8] = 'W'.code.toByte()
            header[9] = 'A'.code.toByte()
            header[10] = 'V'.code.toByte()
            header[11] = 'E'.code.toByte()
            // 'fmt '
            header[12] = 'f'.code.toByte()
            header[13] = 'm'.code.toByte()
            header[14] = 't'.code.toByte()
            header[15] = ' '.code.toByte()
            header[16] = 16
            header[17] = 0
            header[18] = 0
            header[19] = 0
            header[20] = 1 // PCM
            header[21] = 0
            header[22] = 1 // 1 channel
            header[23] = 0
            header[24] = (sampleRate and 0xff).toByte()
            header[25] = ((sampleRate shr 8) and 0xff).toByte()
            header[26] = ((sampleRate shr 16) and 0xff).toByte()
            header[27] = ((sampleRate shr 24) and 0xff).toByte()
            val byteRate = sampleRate * 2
            header[28] = (byteRate and 0xff).toByte()
            header[29] = ((byteRate shr 8) and 0xff).toByte()
            header[30] = ((byteRate shr 16) and 0xff).toByte()
            header[31] = ((byteRate shr 24) and 0xff).toByte()
            header[32] = 2 // block align
            header[33] = 0
            header[34] = 16 // 16 bits
            header[35] = 0
            // 'data'
            header[36] = 'd'.code.toByte()
            header[37] = 'a'.code.toByte()
            header[38] = 't'.code.toByte()
            header[39] = 'a'.code.toByte()
            val audioLen = pcmData.size
            header[40] = (audioLen and 0xff).toByte()
            header[41] = ((audioLen shr 8) and 0xff).toByte()
            header[42] = ((audioLen shr 16) and 0xff).toByte()
            header[43] = ((audioLen shr 24) and 0xff).toByte()

            file.outputStream().use { os ->
                os.write(header)
                os.write(pcmData)
            }
            return file.absolutePath
        } catch (_: Exception) {
            return ""
        }
    }
}
