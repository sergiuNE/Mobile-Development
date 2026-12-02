package be.ap.nowaste.ui

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import be.ap.nowaste.R
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.common.BitMatrix
import com.google.zxing.qrcode.QRCodeWriter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** QR code with only the pickup code in it (K9), so the merchant can scan it instead of typing (H6). One pixel per module. */
internal fun pickupQrMatrix(code: String): BitMatrix =
    QRCodeWriter().encode(code, BarcodeFormat.QR_CODE, 0, 0, mapOf(EncodeHintType.MARGIN to 2))

private fun BitMatrix.toBitmap(): Bitmap {
    val pixels = IntArray(width * height) { i ->
        if (get(i % width, i / width)) android.graphics.Color.BLACK else android.graphics.Color.WHITE
    }
    return Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888)
}

/** The pickup code as a QR code. Always black on white, also in dark mode: scanners need the contrast. */
@Composable
fun PickupQrCode(code: String, modifier: Modifier = Modifier) {
    // Made once per code, off the main thread; a blank code gives no QR code
    val qr by produceState<ImageBitmap?>(null, code) {
        value = withContext(Dispatchers.Default) {
            if (code.isBlank()) null else pickupQrMatrix(code).toBitmap().asImageBitmap()
        }
    }
    if (code.isBlank()) return
    // The white square is there at once, so nothing jumps when the QR code is ready
    Box(modifier.background(Color.White, RoundedCornerShape(8.dp)).padding(8.dp)) {
        qr?.let {
            Image(
                bitmap = it,
                contentDescription = stringResource(R.string.pickup_qr_description, code),
                // Sharp squares when the small bitmap is scaled up
                filterQuality = FilterQuality.None,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}
