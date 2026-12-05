package mz.gqr.android.core.designsystem

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import mz.gqr.android.R
import java.io.ByteArrayOutputStream

/** The source is a nodpi PNG drawable, not a raw resource. Keep its alpha channel. */
internal fun brandLogoBase64(context: Context): String {
    val bitmap = requireNotNull(BitmapFactory.decodeResource(context.resources, R.drawable.genqr_brand_symbol))
    return try {
        ByteArrayOutputStream().use { output ->
            check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, output))
            Base64.encodeToString(output.toByteArray(), Base64.NO_WRAP)
        }
    } finally {
        bitmap.recycle()
    }
}
