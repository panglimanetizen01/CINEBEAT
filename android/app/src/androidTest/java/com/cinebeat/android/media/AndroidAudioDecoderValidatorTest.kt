package com.cinebeat.android.media

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import android.content.Context
import java.io.File
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AndroidAudioDecoderValidatorTest {
    @Test
    fun rejectsNonMediaBytesWithoutAudioTrack() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val file = File.createTempFile("cinebeat-invalid-media-", ".bin", context.cacheDir)
        try {
            file.writeBytes(byteArrayOf(0x43, 0x49, 0x4E, 0x45, 0x42, 0x45, 0x41, 0x54))
            assertThrows(AudioMediaValidationException::class.java) {
                AndroidAudioDecoderValidator().validate(file)
            }
        } finally {
            file.delete()
        }
    }
}
