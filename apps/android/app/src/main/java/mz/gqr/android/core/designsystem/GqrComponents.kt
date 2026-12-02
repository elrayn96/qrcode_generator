package mz.gqr.android.core.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import mz.gqr.android.R

@Composable
fun GqrIcon(resource: Int, modifier: Modifier = Modifier, description: String? = null,
            tint: Color = MaterialTheme.colorScheme.onSurface) {
    Icon(painterResource(resource), contentDescription = description, modifier = modifier, tint = tint)
}

@Composable
fun GqrQrIllustration(modifier: Modifier = Modifier, brandMark: Boolean = false) {
    Box(
        modifier.background(if (brandMark) BrandPurple else Color.White, RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center
    ) {
        GqrIcon(R.drawable.ic_qr_code, Modifier.size(if (brandMark) 26.dp else 60.dp),
            tint = if (brandMark) BrandOnPurple else BrandPurple)
    }
}

@Composable
fun GqrPrimaryButton(label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Button(onClick = onClick, modifier = modifier, shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(containerColor = BrandPurple, contentColor = BrandOnPurple)) {
        Text(label, style = MaterialTheme.typography.labelLarge)
    }
}
