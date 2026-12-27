package io.github.johndoe3141.cinedex.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.johndoe3141.cinedex.R
import io.github.johndoe3141.cinedex.ui.theme.CineObsidian
import io.github.johndoe3141.cinedex.ui.theme.CineRed

/**
 * Clickable CineDex wordmark lockup matching docs/assets/cinedex-wordmark-svg.svg:
 * obsidian #141417 pill, red/white sphere mark, white "Cine" + crimson "Dex".
 *
 * Uses a subtle border so the obsidian pill stays crisply defined in both Light and Dark themes.
 */
@Composable
fun CineDexBrandBadge(
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    iconSize: Dp = 20.dp,
    fontSize: TextUnit = 15.sp,
    horizontalPadding: Dp = 10.dp,
    verticalPadding: Dp = 5.dp
) {
    val wordmark = buildAnnotatedString {
        withStyle(SpanStyle(color = Color.White, fontWeight = FontWeight.Medium)) {
            append("Cine")
        }
        withStyle(SpanStyle(color = CineRed, fontWeight = FontWeight.ExtraBold)) {
            append("Dex")
        }
    }

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = CineObsidian,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = if (onClick != null) modifier.clickable(onClick = onClick) else modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = horizontalPadding, vertical = verticalPadding),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_cinedex_mark),
                contentDescription = "CineDex logo",
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(iconSize)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = wordmark,
                fontSize = fontSize,
                letterSpacing = (-0.4).sp,
                maxLines = 1
            )
        }
    }
}

/**
 * Shared TopAppBar used throughout CineDex so the brand wordmark is always visible
 * and clickable to return Home from any screen.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CineDexTopAppBar(
    title: String?,
    onHomeClick: () -> Unit,
    onBackClick: (() -> Unit)? = null
) {
    TopAppBar(
        title = {
            if (title != null) {
                Text(
                    text = title,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            } else {
                // On the Home screen itself, display a slightly larger CineDex wordmark lockup
                CineDexBrandBadge(
                    onClick = onHomeClick,
                    iconSize = 26.dp,
                    fontSize = 19.sp,
                    horizontalPadding = 12.dp,
                    verticalPadding = 6.dp
                )
            }
        },
        navigationIcon = {
            if (onBackClick != null) {
                IconButton(onClick = onBackClick) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back"
                    )
                }
            }
        },
        actions = {
            if (title != null) {
                CineDexBrandBadge(
                    onClick = onHomeClick,
                    modifier = Modifier.padding(end = 12.dp)
                )
            }
        }
    )
}
