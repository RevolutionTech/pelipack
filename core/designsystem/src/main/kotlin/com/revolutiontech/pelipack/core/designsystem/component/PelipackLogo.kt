package com.revolutiontech.pelipack.core.designsystem.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.revolutiontech.pelipack.core.designsystem.R

/**
 * The full Pelipack logo (design/logo). It is decoration, so TalkBack skips it (product spec B-3);
 * the text next to it says what the screen is for. Its navy turns cream in dark theme.
 */
@Composable
fun PelipackLogo(modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(R.drawable.logo),
        contentDescription = null,
        modifier = modifier.height(160.dp),
    )
}
