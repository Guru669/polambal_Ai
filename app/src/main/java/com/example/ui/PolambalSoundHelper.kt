package com.example.ui

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

object PolambalSoundHelper {
    private val scope = CoroutineScope(Dispatchers.Default)
    private const val SAMPLE_RATE = 22050 // Optimized sample rate for timing and responsive performance

    /**
     * Plays a modern, crisp "bubble pop" sound effect when the user sends a message.
     */
    fun playMessageSent() {
        scope.launch {
            try {
                val duration = 0.12f
                val numSamples = (SAMPLE_RATE * duration).toInt()
                val samples = ShortArray(numSamples)
                
                for (i in 0 until numSamples) {
                    val t = i.toDouble() / SAMPLE_RATE
                    val progress = i.toDouble() / numSamples
                    
                    // Smooth sweep upward frequency sweep
                    val freq = 750.0 + (480.0 * progress)
                    
                    // Perfect sine wave
                    val angle = 2.0 * PI * freq * t
                    val rawSine = sin(angle)
                    
                    // Gentle exponential decay envelope for a clean pop sound without clipping
                    val envelope = (1.0 - progress) * kotlin.math.exp(-2.2 * progress)
                    
                    samples[i] = (rawSine * envelope * Short.MAX_VALUE * 0.35).toInt().toShort()
                }
                
                playRawBuffer(samples)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    /**
     * Plays a cute, warm dual-tone synthesizer chime when the AI companion responds.
     */
    fun playAIResponded() {
        scope.launch {
            try {
                val duration = 0.32f
                val numSamples = (SAMPLE_RATE * duration).toInt()
                val samples = ShortArray(numSamples)
                
                val transitionPoint = (numSamples * 0.4).toInt() // fast transition
                
                for (i in 0 until numSamples) {
                    val t = i.toDouble() / SAMPLE_RATE
                    val progress = i.toDouble() / numSamples
                    
                    // Cute dual key arpeggio
                    val freq = if (i < transitionPoint) {
                        587.33 // D5
                    } else {
                        783.99 // G5
                    }
                    
                    val angle = 2.0 * PI * freq * t
                    val rawSine = sin(angle)
                    
                    // Envelope: super-fast climb, soft smooth exponential decay
                    val envelope = if (progress < 0.06) {
                        progress / 0.06
                    } else {
                        kotlin.math.exp(-4.5 * (progress - 0.06))
                    }
                    
                    samples[i] = (rawSine * envelope * Short.MAX_VALUE * 0.32).toInt().toShort()
                }
                
                playRawBuffer(samples)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    /**
     * Synthesizes a physical paper shredding sound (mechanical motor hum + rapid chaotic high-frequency tearing impulses)
     */
    fun playShreddingSound() {
        scope.launch {
            try {
                val duration = 2.3f
                val numSamples = (SAMPLE_RATE * duration).toInt()
                val samples = ShortArray(numSamples)
                val random = java.util.Random()
                
                for (i in 0 until numSamples) {
                    val progress = i.toDouble() / numSamples
                    val t = i.toDouble() / SAMPLE_RATE
                    
                    // Mechanical motor rotate hum frequency + minor frequency vibration modulation
                    val motorHz = 88.0 + sin(2.0 * PI * 14.0 * t) * 10.0
                    val motorSine = sin(2.0 * PI * motorHz * t)
                    
                    // White noise/tearing bursting impulses (mimics paper shredder teeth friction)
                    val isCrinkleImpulse = random.nextFloat() < 0.16f
                    val crinkleValue = if (isCrinkleImpulse) (random.nextDouble() * 2.0 - 1.0) * 0.55 else 0.0
                    
                    // Soft envelope representing paper block fully going through the cutter teeth
                    val envelope = sin(PI * progress) * (0.16 + 0.12 * sin(2.0 * PI * 6.5 * progress))
                    
                    val mixedSample = (motorSine * 0.12 + crinkleValue * 0.88) * envelope
                    samples[i] = (mixedSample * Short.MAX_VALUE * 0.35).toInt().toShort()
                }
                
                playRawBuffer(samples)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    /**
     * Short high-frequency tactile tick signal when clicking selection buttons
     */
    fun playButtonTick() {
        scope.launch {
            try {
                val duration = 0.03f
                val numSamples = (SAMPLE_RATE * duration).toInt()
                val samples = ShortArray(numSamples)
                for (i in 0 until numSamples) {
                    val progress = i.toDouble() / numSamples
                    val angle = 2.0 * PI * 1800.0 * (i.toDouble() / SAMPLE_RATE)
                    val rawSine = sin(angle)
                    val envelope = kotlin.math.exp(-7.2 * progress)
                    samples[i] = (rawSine * envelope * Short.MAX_VALUE * 0.20).toInt().toShort()
                }
                playRawBuffer(samples)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private fun playRawBuffer(buffer: ShortArray) {
        val audioTrack = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(SAMPLE_RATE)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(buffer.size * 2)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()

        audioTrack.write(buffer, 0, buffer.size)
        audioTrack.play()
        
        // Safely stop and release AudioTrack resource on completion
        scope.launch {
            kotlinx.coroutines.delay((buffer.size.toFloat() / SAMPLE_RATE * 1000).toLong() + 150)
            try {
                audioTrack.stop()
                audioTrack.release()
            } catch (e: Exception) {
                // Silently absorb in case already released or destroyed
            }
        }
    }
}
