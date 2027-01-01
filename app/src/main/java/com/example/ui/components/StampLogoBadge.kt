package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.LogoBacking
import com.example.model.StampConfig
import java.io.File

@Composable
fun StampLogoBadge(
    config: StampConfig,
    modifier: Modifier = Modifier,
    baseHeight: Dp = 32.dp,
) {
    if (!config.showLogo) return

    val customFile = remember(config.customLogoPath) {
        config.customLogoPath.takeIf { it.isNotBlank() }?.let { File(it) }?.takeIf { it.exists() }
    }
    val logoHeight = baseHeight * config.logoScale.coerceIn(0.6f, 1.6f)
    val maxWidth = logoHeight * 4.2f

    val bgColor = when (config.logoBacking) {
        LogoBacking.WHITE -> Color.White.copy(alpha = 0.9f)
        LogoBacking.DARK -> Color(0xFF0C0F14).copy(alpha = 0.78f)
        LogoBacking.TRANSPARENT -> Color.Transparent
    }
    val hPad = if (config.logoBacking == LogoBacking.TRANSPARENT) 0.dp else 8.dp
    val vPad = if (config.logoBacking == LogoBacking.TRANSPARENT) 0.dp else 4.dp

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(bgColor)
            .padding(horizontal = hPad, vertical = vPad),
        contentAlignment = Alignment.Center,
    ) {
        if (customFile != null) {
            AsyncImage(
                model = customFile,
                contentDescription = "Company logo",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .height(logoHeight)
                    .widthIn(max = maxWidth),
            )
        } else {
            Image(
                painter = painterResource(R.drawable.logo_plne_default),
                contentDescription = "PLN Enjiniring logo",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .height(logoHeight)
                    .widthIn(max = maxWidth),
            )
        }
    }
}
