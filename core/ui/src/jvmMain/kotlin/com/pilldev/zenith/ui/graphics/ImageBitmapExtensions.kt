package com.pilldev.zenith.ui.graphics

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asComposeImageBitmap
import coil3.BitmapImage
import coil3.Image

public actual fun Image.toComposeImageBitmap(): ImageBitmap? = (this as? BitmapImage)?.bitmap?.asComposeImageBitmap()
