package be.ap.nowaste.ui

import be.ap.nowaste.data.reservation.newPickupCode
import com.google.zxing.BinaryBitmap
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import org.junit.Assert.assertEquals
import org.junit.Test

class PickupQrCodeTest {

    /** Read the QR code back like a scanner would, with each module scaled up to 4x4 pixels. */
    private fun decode(code: String): String {
        val matrix = pickupQrMatrix(code)
        val scale = 4
        val width = matrix.width * scale
        val height = matrix.height * scale
        val pixels = IntArray(width * height) { i ->
            if (matrix.get((i % width) / scale, (i / width) / scale)) 0xFF000000.toInt() else 0xFFFFFFFF.toInt()
        }
        val bitmap = BinaryBitmap(HybridBinarizer(RGBLuminanceSource(width, height, pixels)))
        return QRCodeReader().decode(bitmap).text
    }

    @Test
    fun qrCodeContainsExactlyThePickupCode() {
        repeat(20) {
            val code = newPickupCode()
            assertEquals(code, decode(code))
        }
    }

    @Test
    fun qrCodeIsSmallAndSquare() {
        val matrix = pickupQrMatrix("AB23CD")
        // Version 1 (21 modules) plus a margin of 2 on each side
        assertEquals(25, matrix.width)
        assertEquals(matrix.width, matrix.height)
    }
}
