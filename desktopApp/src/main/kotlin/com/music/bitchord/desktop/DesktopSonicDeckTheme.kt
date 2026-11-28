package com.music.bitchord.desktop

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import bitchord.desktopapp.generated.resources.Res
import bitchord.desktopapp.generated.resources.instrument_sans_regular
import bitchord.desktopapp.generated.resources.instrument_sans_semibold
import bitchord.desktopapp.generated.resources.mulish_bold
import bitchord.desktopapp.generated.resources.mulish_extrabold
import bitchord.desktopapp.generated.resources.source_code_pro_medium
import bitchord.desktopapp.generated.resources.source_code_pro_semibold
import org.jetbrains.compose.resources.Font as composeFont

/**
 * SonicDeck design system tokens & hardware-inspired primitives.
 *
 * Unites Winamp's recessed LCD telemetry & phosphor-emerald spectrum, Zune's editorial Mulish
 * headlines & warm coral-magenta highlights, and iTunes' 3-pane workstation clarity.
 */
internal object SonicDeckColors {
    val Primary = Color(0xFFFFB2BA)
    val OnPrimary = Color(0xFF670020)
    val PrimaryContainer = Color(0xFFFB5474)
    val OnPrimaryContainer = Color(0xFF440012)

    val Secondary = Color(0xFFFFB2BA)
    val OnSecondary = Color(0xFF5E1424)
    val SecondaryContainer = Color(0xFF7B2B39)
    val OnSecondaryContainer = Color(0xFFFF97A4)

    val Tertiary = Color(0xFF64DD90)
    val OnTertiary = Color(0xFF00391C)
    val TertiaryContainer = Color(0xFF20A55F)
    val OnTertiaryContainer = Color(0xFF00230F)

    val Error = Color(0xFFFFB4AB)
    val OnError = Color(0xFF690005)
    val ErrorContainer = Color(0xFF93000A)
    val OnErrorContainer = Color(0xFFFFDAD6)

    val Background = Color(0xFF1D1011)
    val Surface = Color(0xFF1D1011)
    val SurfaceBright = Color(0xFF463536)
    val SurfaceLowest = Color(0xFF170B0C)
    val SurfaceLow = Color(0xFF261819)
    val SurfaceContainer = Color(0xFF2A1C1D)
    val SurfaceHigh = Color(0xFF362627)
    val SurfaceHighest = Color(0xFF413132)

    val OnSurface = Color(0xFFF7DCDE)
    val SurfaceVariant = Color(0xFF594043)
    val OnSurfaceVariant = Color(0xFFE1BEC0)
    val Outline = Color(0xFFA8898B)
    val OutlineVariant = Color(0xFF594043)
}

internal object SonicDeckShapes {
    val Sm = RoundedCornerShape(4.dp)
    val Default = RoundedCornerShape(8.dp)
    val Md = RoundedCornerShape(12.dp)
    val Lg = RoundedCornerShape(16.dp)
    val Full = CircleShape
}

internal object SonicDeckSpacing {
    val GutterXs = 4.dp
    val GutterSm = 8.dp
    val GutterMd = 12.dp
    val GutterLg = 16.dp
    val GutterXl = 24.dp
    val Section = 32.dp
    val PageMargin = 20.dp
}

internal fun sonicDeckColorScheme() = darkColorScheme(
    primary = DesktopAccent,
    onPrimary = SonicDeckColors.OnPrimary,
    primaryContainer = SonicDeckColors.PrimaryContainer,
    onPrimaryContainer = SonicDeckColors.OnPrimaryContainer,
    secondary = SonicDeckColors.Secondary,
    onSecondary = SonicDeckColors.OnSecondary,
    secondaryContainer = SonicDeckColors.SecondaryContainer,
    onSecondaryContainer = SonicDeckColors.OnSecondaryContainer,
    tertiary = SonicDeckColors.Tertiary,
    onTertiary = SonicDeckColors.OnTertiary,
    tertiaryContainer = SonicDeckColors.TertiaryContainer,
    onTertiaryContainer = SonicDeckColors.OnTertiaryContainer,
    error = SonicDeckColors.Error,
    onError = SonicDeckColors.OnError,
    errorContainer = SonicDeckColors.ErrorContainer,
    onErrorContainer = SonicDeckColors.OnErrorContainer,
    background = SonicDeckColors.Background,
    onBackground = SonicDeckColors.OnSurface,
    surface = SonicDeckColors.Surface,
    onSurface = SonicDeckColors.OnSurface,
    surfaceVariant = SonicDeckColors.SurfaceVariant,
    onSurfaceVariant = SonicDeckColors.OnSurfaceVariant,
    outline = SonicDeckColors.Outline,
    outlineVariant = SonicDeckColors.OutlineVariant,
    surfaceTint = DesktopAccent,
)

@Composable
internal fun sonicMulishFontFamily(): FontFamily {
    val bold = composeFont(Res.font.mulish_bold, FontWeight.W700)
    val extraBold = composeFont(Res.font.mulish_extrabold, FontWeight.W800)
    return remember(bold, extraBold) { FontFamily(bold, extraBold) }
}

@Composable
internal fun sonicInstrumentFontFamily(): FontFamily {
    val regular = composeFont(Res.font.instrument_sans_regular, FontWeight.W400)
    val semiBold = composeFont(Res.font.instrument_sans_semibold, FontWeight.W600)
    return remember(regular, semiBold) { FontFamily(regular, semiBold) }
}

@Composable
internal fun sonicMonoFontFamily(): FontFamily {
    val medium = composeFont(Res.font.source_code_pro_medium, FontWeight.W500)
    val semiBold = composeFont(Res.font.source_code_pro_semibold, FontWeight.W600)
    return remember(medium, semiBold) { FontFamily(medium, semiBold) }
}

@Composable
internal fun sonicDeckTypography(): Typography {
    val mulish = sonicMulishFontFamily()
    val instrument = sonicInstrumentFontFamily()
    val defaults = Typography()
    return defaults.copy(
        displayLarge = defaults.displayLarge.copy(
            fontFamily = mulish,
            fontWeight = FontWeight.W800,
            fontSize = 44.sp,
            lineHeight = 48.sp,
            letterSpacing = (-1).sp,
        ),
        displayMedium = defaults.displayMedium.copy(
            fontFamily = mulish,
            fontWeight = FontWeight.W800,
            fontSize = 32.sp,
            lineHeight = 36.sp,
            letterSpacing = (-0.5).sp,
        ),
        displaySmall = defaults.displaySmall.copy(
            fontFamily = mulish,
            fontWeight = FontWeight.W700,
            fontSize = 28.sp,
            lineHeight = 34.sp,
        ),
        headlineLarge = defaults.headlineLarge.copy(
            fontFamily = mulish,
            fontWeight = FontWeight.W700,
            fontSize = 28.sp,
            lineHeight = 34.sp,
            letterSpacing = (-0.5).sp,
        ),
        headlineMedium = defaults.headlineMedium.copy(
            fontFamily = mulish,
            fontWeight = FontWeight.W700,
            fontSize = 20.sp,
            lineHeight = 26.sp,
            letterSpacing = (-0.25).sp,
        ),
        headlineSmall = defaults.headlineSmall.copy(
            fontFamily = mulish,
            fontWeight = FontWeight.W700,
            fontSize = 18.sp,
            lineHeight = 24.sp,
        ),
        titleLarge = defaults.titleLarge.copy(
            fontFamily = mulish,
            fontWeight = FontWeight.W700,
            fontSize = 18.sp,
            lineHeight = 24.sp,
            letterSpacing = (-0.2).sp,
        ),
        titleMedium = defaults.titleMedium.copy(
            fontFamily = instrument,
            fontWeight = FontWeight.W600,
            fontSize = 15.sp,
            lineHeight = 20.sp,
            letterSpacing = 0.sp,
        ),
        titleSmall = defaults.titleSmall.copy(
            fontFamily = instrument,
            fontWeight = FontWeight.W600,
            fontSize = 13.sp,
            lineHeight = 18.sp,
        ),
        bodyLarge = defaults.bodyLarge.copy(
            fontFamily = instrument,
            fontWeight = FontWeight.W400,
            fontSize = 15.sp,
            lineHeight = 20.sp,
        ),
        bodyMedium = defaults.bodyMedium.copy(
            fontFamily = instrument,
            fontWeight = FontWeight.W400,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            letterSpacing = 0.sp,
        ),
        bodySmall = defaults.bodySmall.copy(
            fontFamily = instrument,
            fontWeight = FontWeight.W400,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            letterSpacing = 0.sp,
        ),
        labelLarge = defaults.labelLarge.copy(
            fontFamily = instrument,
            fontWeight = FontWeight.W600,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            letterSpacing = 0.2.sp,
        ),
        labelMedium = defaults.labelMedium.copy(
            fontFamily = instrument,
            fontWeight = FontWeight.W600,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            letterSpacing = 0.3.sp,
        ),
        labelSmall = defaults.labelSmall.copy(
            fontFamily = instrument,
            fontWeight = FontWeight.W600,
            fontSize = 11.sp,
            lineHeight = 14.sp,
            letterSpacing = 0.5.sp,
        ),
    )
}

@Composable
internal fun sonicMonoStyle(
    size: Int = 11,
    color: Color = SonicDeckColors.Outline,
    bold: Boolean = false,
): TextStyle {
    val mono = sonicMonoFontFamily()
    return TextStyle(
        fontFamily = mono,
        fontWeight = if (bold) FontWeight.W600 else FontWeight.W500,
        fontSize = size.sp,
        lineHeight = (size + 3).sp,
        letterSpacing = if (size >= 13) 0.5.sp else 0.4.sp,
        color = color,
        fontFeatureSettings = "tnum",
    )
}

/** Monospace telemetry pill (e.g. `FLAC 982 KBPS`, `24-BIT // 44.1 KHZ`, `BIT-PERFECT ACTIVE`). */
@Composable
internal fun SonicTelemetryBadge(
    text: String,
    modifier: Modifier = Modifier,
    highlight: Boolean = false,
    bordered: Boolean = true,
    background: Color = SonicDeckColors.SurfaceLowest,
) {
    val textColor = if (highlight) SonicDeckColors.Tertiary else SonicDeckColors.Outline
    Box(
        modifier = modifier
            .clip(SonicDeckShapes.Sm)
            .background(background)
            .then(
                if (bordered) Modifier.border(1.dp, SonicDeckColors.OutlineVariant, SonicDeckShapes.Sm)
                else Modifier,
            )
            .padding(horizontal = 8.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = sonicMonoStyle(size = 11, color = textColor, bold = highlight),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Hardware segmented tab bar (`tabs-horizontal`) matching SonicDeck's recessed tab track. */
@Composable
internal fun <T> SonicSegmentedTabs(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .clip(SonicDeckShapes.Default)
            .background(SonicDeckColors.SurfaceLowest)
            .border(1.dp, SonicDeckColors.OutlineVariant, SonicDeckShapes.Default)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        options.forEach { (value, label) ->
            val isSelected = value == selected
            val hoverSource = remember { MutableInteractionSource() }
            val hovered by hoverSource.collectIsHoveredAsState()
            Box(
                modifier = Modifier
                    .clip(SonicDeckShapes.Sm)
                    .background(
                        when {
                            isSelected -> SonicDeckColors.PrimaryContainer
                            hovered -> SonicDeckColors.SurfaceHigh
                            else -> Color.Transparent
                        },
                    )
                    .hoverable(hoverSource)
                    .clickable { onSelect(value) }
                    .padding(horizontal = 12.dp, vertical = 5.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = when {
                        isSelected -> SonicDeckColors.OnPrimaryContainer
                        hovered -> SonicDeckColors.OnSurface
                        else -> SonicDeckColors.OnSurfaceVariant
                    },
                    maxLines = 1,
                )
            }
        }
    }
}

/** Animated Winamp-style phosphor spectrum analyzer bars. */
@Composable
internal fun SonicSpectrumBars(
    barCount: Int,
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
    barSpacing: Dp = 4.dp,
    peakIndices: Set<Int> = emptySet(),
    seed: Int = 0,
) {
    val transition = rememberInfiniteTransition(label = "sonicSpectrum")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "spectrumPhase",
    )
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(barSpacing),
        verticalAlignment = Alignment.Bottom,
    ) {
        for (i in 0 until barCount) {
            val baseHeight = 0.28f + ((i * 7 + seed * 3) % 11) / 16f
            val level = if (isPlaying) {
                val wave = kotlin.math.sin(phase + i * 0.72f + seed * 0.4f) * 0.34f +
                    kotlin.math.cos(phase * 1.6f - i * 0.45f) * 0.18f
                (baseHeight + wave).coerceIn(0.18f, 1f)
            } else {
                (baseHeight * 0.35f).coerceIn(0.15f, 0.4f)
            }
            val isPeak = i in peakIndices || (barCount >= 16 && (i == 5 || i == 9 || i == 15))
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(level)
                    .clip(RoundedCornerShape(2.dp))
                    .background(if (isPeak) SonicDeckColors.PrimaryContainer else SonicDeckColors.Tertiary),
            )
        }
    }
}

/** Hardware slider (`6dp` recessed track, `#FB5474` or `#64DD90` active fill). */
@Composable
internal fun SonicHardwareSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color = SonicDeckColors.PrimaryContainer,
    trackColor: Color = SonicDeckColors.SurfaceHighest,
    enabled: Boolean = true,
) {
    val clamped = value.coerceIn(0f, 1f)
    BoxWithConstraints(
        modifier = modifier
            .height(18.dp)
            .then(
                if (enabled) {
                    Modifier
                        .pointerInput(onValueChange) {
                            detectTapGestures { offset ->
                                if (size.width > 0) {
                                    onValueChange((offset.x / size.width).coerceIn(0f, 1f))
                                }
                            }
                        }
                        .pointerInput(onValueChange) {
                            detectHorizontalDragGestures { change, _ ->
                                change.consume()
                                if (size.width > 0) {
                                    onValueChange((change.position.x / size.width).coerceIn(0f, 1f))
                                }
                            }
                        }
                } else {
                    Modifier
                },
            ),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape)
                .background(trackColor),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(clamped)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(if (enabled) accentColor else SonicDeckColors.Outline.copy(alpha = 0.4f)),
            )
        }
    }
}

@Composable
internal fun SonicPrimaryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    padding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
    content: @Composable RowScope.() -> Unit,
) {
    val hoverSource = remember { MutableInteractionSource() }
    val hovered by hoverSource.collectIsHoveredAsState()
    Row(
        modifier = modifier
            .clip(SonicDeckShapes.Default)
            .background(
                when {
                    !enabled -> SonicDeckColors.SurfaceHigh
                    hovered -> SonicDeckColors.Primary
                    else -> SonicDeckColors.PrimaryContainer
                },
            )
            .hoverable(hoverSource)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(padding),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

@Composable
internal fun SonicSecondaryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    padding: PaddingValues = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
    content: @Composable RowScope.() -> Unit,
) {
    val hoverSource = remember { MutableInteractionSource() }
    val hovered by hoverSource.collectIsHoveredAsState()
    Row(
        modifier = modifier
            .clip(SonicDeckShapes.Default)
            .background(if (hovered && enabled) SonicDeckColors.SurfaceVariant else SonicDeckColors.SurfaceHigh)
            .border(1.dp, SonicDeckColors.OutlineVariant, SonicDeckShapes.Default)
            .hoverable(hoverSource)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(padding),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

@Composable
internal fun SonicDestructiveButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    padding: PaddingValues = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
    content: @Composable RowScope.() -> Unit,
) {
    val hoverSource = remember { MutableInteractionSource() }
    val hovered by hoverSource.collectIsHoveredAsState()
    Row(
        modifier = modifier
            .clip(SonicDeckShapes.Default)
            .background(if (hovered) SonicDeckColors.Error else SonicDeckColors.ErrorContainer)
            .hoverable(hoverSource)
            .clickable(onClick = onClick)
            .padding(padding),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

internal fun formatSonicDuration(ms: Long): String {
    if (ms <= 0L) return "00:00"
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val min = totalSec / 60L
    val sec = totalSec % 60L
    return "%02d:%02d".format(min, sec)
}

internal fun formatSonicCodecBadge(format: DesktopStreamFormat?): Pair<String, String> {
    if (format == null) return "AAC 256 KBPS" to "44.1 KHZ"
    val codec = format.codecLabel?.uppercase()?.ifBlank { null } ?: "STREAM"
    val kbps = format.kbps?.let { "$it KBPS" }
    val left = listOfNotNull(codec, kbps).joinToString(" ")
    val khz = format.sampleRateHz?.let { String.format(java.util.Locale.US, "%.1f KHZ", it / 1000.0) } ?: "44.1 KHZ"
    val bitDepth = format.bitDepth?.let { "$it-BIT // " } ?: ""
    return left to "$bitDepth$khz"
}
