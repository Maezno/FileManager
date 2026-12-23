package com.maez.qubitexplorer.ui.components

import com.maez.qubitexplorer.R
import androidx.compose.ui.res.stringResource
import androidx.compose.runtime.withFrameNanos
import kotlinx.coroutines.isActive
import kotlinx.coroutines.coroutineScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.animation.core.animate
import kotlinx.coroutines.Job
import kotlinx.coroutines.CoroutineScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.DisposableEffect
import kotlinx.coroutines.withTimeoutOrNull
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.launch
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.gestures.ScrollableState
import com.maez.qubitexplorer.ui.theme.Motion
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Lan
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SliderColors
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maez.qubitexplorer.ui.theme.Aqua
import com.maez.qubitexplorer.ui.theme.BgBottom
import com.maez.qubitexplorer.ui.theme.BgMid
import com.maez.qubitexplorer.ui.theme.BgTop
import com.maez.qubitexplorer.ui.theme.CardDark
import com.maez.qubitexplorer.ui.theme.QubitExplorerTheme
import com.maez.qubitexplorer.ui.theme.GlassBorder
import com.maez.qubitexplorer.ui.theme.GlassButtonShape
import com.maez.qubitexplorer.ui.theme.GlassCardShape
import com.maez.qubitexplorer.ui.theme.GlassChipShape
import com.maez.qubitexplorer.ui.theme.GlassFill
import com.maez.qubitexplorer.ui.theme.GlassFloatingBarShape
import com.maez.qubitexplorer.ui.theme.GlassTint
import com.maez.qubitexplorer.ui.theme.GlowAqua
import com.maez.qubitexplorer.ui.theme.GlowViolet
import com.maez.qubitexplorer.ui.theme.NavBg
import com.maez.qubitexplorer.ui.theme.ButtonDisabledBorder
import com.maez.qubitexplorer.ui.theme.ButtonDisabledBg
import com.maez.qubitexplorer.ui.theme.ButtonSecondaryBorder
import com.maez.qubitexplorer.ui.theme.ButtonSecondaryBg
import com.maez.qubitexplorer.ui.theme.SwitchUncheckedThumb
import com.maez.qubitexplorer.ui.theme.OnAccent
import com.maez.qubitexplorer.ui.theme.NavSelectedPill
import com.maez.qubitexplorer.ui.theme.PopupBorder
import com.maez.qubitexplorer.ui.theme.PopupSurface
import com.maez.qubitexplorer.ui.theme.SelectedAqua
import com.maez.qubitexplorer.ui.theme.SelectedAquaBorder
import com.maez.qubitexplorer.ui.theme.SelectedViolet
import com.maez.qubitexplorer.ui.theme.SelectedVioletBorder
import com.maez.qubitexplorer.ui.theme.TextMuted
import com.maez.qubitexplorer.ui.theme.TextPrimary
import com.maez.qubitexplorer.ui.theme.Violet
import android.os.Build
import android.view.WindowManager
import androidx.compose.material3.AlertDialog
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider
val CardShape = GlassCardShape
val ControlShape = GlassChipShape

/** Fondo global sobrio con degradado limpio sin orbes estridentes. */
@Composable
fun AppBackground(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(BgTop, BgMid, BgBottom)
                )
            )
    ) {
        content()
    }
}

/** Superficie estilizada de alto contraste y aspecto moderno y sobrio. */
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = GlassCardShape,
    fillColor: Color = GlassTint,
    borderColor: Color = GlassBorder,
    borderWidth: Dp = 1.dp,
    content: @Composable () -> Unit
) {
    val baseModifier = modifier
        .clip(shape)
        .background(fillColor)
        .border(borderWidth, borderColor, shape)

    Box(modifier = baseModifier) {
        content()
    }
}

/** Tarjeta de vidrio tipo GlassCard. */
@Composable
fun SectionCard(
    title: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    iconTint: Color = Violet,
    trailing: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    GlassSurface(
        shape = GlassCardShape,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconBubble(icon = icon, tint = iconTint)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = title,
                        color = TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (subtitle != null) {
                        Text(
                            text = subtitle,
                            color = TextMuted,
                            fontSize = 13.sp,
                            lineHeight = 16.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (trailing != null) {
                    Spacer(Modifier.width(8.dp))
                    trailing()
                }
            }
            content()
        }
    }
}

/** Burbuja de icono (42dp, fondo al 18% del tinte, radio 13dp). */
@Composable
fun IconBubble(
    icon: ImageVector,
    tint: Color = Violet,
    size: Dp = 42.dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(13.dp))
            .background(tint.copy(alpha = 0.18f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size((size.value * 0.55f).dp)
        )
    }
}

@Composable
fun IconBadge(icon: ImageVector, tint: Color, size: Int = 36) {
    IconBubble(icon = icon, tint = tint, size = size.dp)
}

@Composable
fun FieldLabel(text: String, trailing: String? = null, trailingColor: Color = Aqua) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text.lowercase(),
            color = Violet,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f)
        )
        if (trailing != null) {
            Text(trailing, color = trailingColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
    }
}

/** Botón principal con diseño sólido y tipografía legible. */
@Composable
fun PrimaryButton(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: List<Color> = listOf(Color(0xFF4F46E5), Color(0xFF4338CA))
) {
    val bgColor = if (enabled) colors[0] else ButtonDisabledBg
    val contentColor = if (enabled) Color.White else TextMuted

    Box(
        modifier = modifier
            .heightIn(min = 44.dp)
            .clip(GlassButtonShape)
            .background(bgColor)
            .border(1.dp, if (enabled) Color(0xFF6366F1).copy(alpha = 0.5f) else ButtonDisabledBorder, GlassButtonShape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                text = text,
                color = contentColor,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun PrimaryGlassButton(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    PrimaryButton(text = text, icon = icon, onClick = onClick, modifier = modifier, enabled = enabled)
}

@Composable
fun SecondaryGlassButton(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tint: Color = Aqua
) {
    SecondaryButton(text = text, icon = icon, onClick = onClick, modifier = modifier, enabled = enabled, tint = tint)
}

@Composable
fun GlassSegmentedControl(
    options: List<Pair<String, ImageVector?>>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    SegmentedTabs(options = options, selectedIndex = selectedIndex, onSelect = onSelect, modifier = modifier)
}

/** Botón secundario sobrio con fondo sutil y borde nítido. */
@Composable
fun SecondaryButton(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tint: Color = Aqua
) {
    val bgColor = ButtonSecondaryBg
    val contentColor = if (enabled) tint else TextMuted

    Box(
        modifier = modifier
            .heightIn(min = 44.dp)
            .clip(GlassButtonShape)
            .background(bgColor)
            .border(1.dp, ButtonSecondaryBorder, GlassButtonShape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(17.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                text = text,
                color = contentColor,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** Botón icono con marco de vidrio (48dp). */
@Composable
fun GlassIconButton(
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = TextPrimary,
    contentDescription: String? = null
) {
    GlassSurface(
        shape = GlassButtonShape,
        fillColor = GlassTint,
        modifier = modifier
            .size(48.dp)
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            Icon(icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(20.dp))
        }
    }
}

/** Selector segmentado tipo vidrio. */
@Composable
fun SegmentedTabs(
    options: List<Pair<String, ImageVector?>>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    GlassSurface(
        shape = GlassCardShape,
        fillColor = GlassTint,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            options.forEachIndexed { index, (label, icon) ->
                val selected = index == selectedIndex
                val bg by animateColorAsState(if (selected) NavSelectedPill else Color.Transparent, animationSpec = Motion.fade(), label = "segBg")
                val border by animateColorAsState(if (selected) SelectedVioletBorder else Color.Transparent, animationSpec = Motion.fade(), label = "segBorder")
                val fg by animateColorAsState(if (selected) TextPrimary else TextMuted, animationSpec = Motion.fade(), label = "segFg")

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(38.dp)
                        .clip(GlassChipShape)
                        .background(bg)
                        .border(if (selected) 1.dp else 0.dp, border, GlassChipShape)
                        .clickable { onSelect(index) },
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 6.dp)
                    ) {
                        if (icon != null) {
                            Icon(icon, contentDescription = null, tint = if (selected) Aqua else fg, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(6.dp))
                        }
                        Text(
                            text = label,
                            color = fg,
                            fontSize = 12.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

/** Chip seleccionable de vidrio. */
@Composable
fun SelectChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    caption: String? = null,
    accent: Color = Violet,
    onClear: (() -> Unit)? = null,
    shape: androidx.compose.ui.graphics.Shape = GlassChipShape,
    startInset: androidx.compose.ui.unit.Dp = 0.dp
) {
    val bg by animateColorAsState(if (selected) SelectedViolet else GlassTint, animationSpec = Motion.fade(), label = "chipBg")
    val border by animateColorAsState(if (selected) SelectedVioletBorder else GlassBorder, animationSpec = Motion.fade(), label = "chipBorder")

    GlassSurface(
        shape = shape,
        fillColor = bg,
        borderColor = border,
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(start = 12.dp + startInset, end = 12.dp, top = 8.dp, bottom = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (icon != null) {
                    Icon(icon, contentDescription = null, tint = if (selected) accent else TextMuted, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(6.dp))
                }
                Text(
                    text = text,
                    color = if (selected) TextPrimary else TextMuted,
                    fontSize = 13.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (onClear != null) {
                    Spacer(Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(if (selected) accent.copy(alpha = 0.25f) else GlassFill)
                            .clickable { onClear() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = stringResource(R.string.explorer_limpiar),
                            tint = if (selected) accent else TextMuted,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }
            if (caption != null) {
                Text(caption, color = TextMuted, fontSize = 11.sp, maxLines = 1, textAlign = TextAlign.Center)
            }
        }
    }
}

/** Campo de búsqueda de vidrio (48dp). */
@Composable
fun GlassSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    height: Dp = 48.dp,
    focusRequester: FocusRequester? = null,
    onClose: (() -> Unit)? = null
) {
    var isFocused by remember { mutableStateOf(false) }
    val borderColor = if (isFocused) Aqua else GlassBorder

    GlassSurface(
        shape = GlassChipShape,
        borderColor = borderColor,
        fillColor = GlassTint,
        modifier = modifier
            .height(height)
            .fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = null,
                tint = if (isFocused) Aqua else TextMuted,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(10.dp))
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        color = TextMuted,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        color = TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    cursorBrush = SolidColor(Aqua),
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
                        .onFocusChanged { isFocused = it.isFocused }
                )
            }
            if (value.isNotEmpty() || onClose != null) {
                Spacer(Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .clickable { if (value.isNotEmpty()) onValueChange("") else onClose?.invoke() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(R.string.explorer_limpiar),
                        tint = TextMuted,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun CompactSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    height: Dp = 48.dp
) {
    GlassSearchField(
        value = value,
        onValueChange = onValueChange,
        placeholder = placeholder,
        modifier = modifier,
        height = height
    )
}

/** Fila con interruptor de vidrio. */
@Composable
fun SettingSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    subtitle: String? = null,
    icon: ImageVector? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(GlassChipShape)
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 8.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            IconBubble(icon = icon, tint = Violet, size = 40.dp)
            Spacer(Modifier.width(12.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            if (subtitle != null) Text(subtitle, color = TextMuted, fontSize = 12.sp, lineHeight = 16.sp)
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = OnAccent,
                checkedTrackColor = Aqua,
                checkedBorderColor = Aqua,
                uncheckedThumbColor = SwitchUncheckedThumb,
                uncheckedTrackColor = TextPrimary.copy(alpha = 0.12f),
                uncheckedBorderColor = GlassBorder
            )
        )
    }
}

@Composable
fun appTextFieldColors(): TextFieldColors = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = Aqua,
    unfocusedBorderColor = GlassBorder,
    focusedContainerColor = GlassFill,
    unfocusedContainerColor = GlassFill,
    disabledContainerColor = GlassFill,
    focusedLabelColor = Aqua,
    unfocusedLabelColor = TextMuted,
    cursorColor = Aqua,
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary,
    focusedPlaceholderColor = TextMuted,
    unfocusedPlaceholderColor = TextMuted,
    focusedLeadingIconColor = Aqua,
    unfocusedLeadingIconColor = TextMuted,
    focusedTrailingIconColor = TextPrimary,
    unfocusedTrailingIconColor = TextMuted
)

@Composable
fun appSliderColors(): SliderColors = SliderDefaults.colors(
    thumbColor = Aqua,
    activeTrackColor = Aqua,
    inactiveTrackColor = GlassFill,
    activeTickColor = Color.Transparent,
    inactiveTickColor = Color.Transparent
)

@Composable
fun <T> DropdownField(
    label: String,
    value: T,
    options: List<T>,
    optionLabel: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null
) {
    var expanded by remember { mutableStateOf(false) }
    val borderColor by animateColorAsState(if (expanded) Aqua else GlassBorder, animationSpec = Motion.fade(), label = "ddBorder")

    Column(modifier = modifier) {
        GlassSurface(
            shape = GlassChipShape,
            borderColor = borderColor,
            fillColor = GlassTint,
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .clickable { expanded = !expanded }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    if (icon != null) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (expanded) Aqua else TextMuted,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                    }
                    Text(
                        text = "$label:",
                        color = TextMuted,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = optionLabel(value),
                        color = TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    contentDescription = null,
                    tint = if (expanded) Aqua else TextMuted,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        AnimatedVisibility(visible = expanded, enter = Motion.panelEnter, exit = Motion.panelExit) {
            GlassSurface(

                fillColor = GlassTint,
                shape = GlassChipShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp)
            ) {
                Column(Modifier.padding(6.dp)) {
                    options.forEach { opt ->
                        val selected = opt == value
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 44.dp)
                                .clip(GlassChipShape)
                                .background(if (selected) SelectedAqua else Color.Transparent)
                                .border(if (selected) 1.dp else 0.dp, if (selected) SelectedAquaBorder else Color.Transparent, GlassChipShape)
                                .clickable {
                                    onSelect(opt)
                                    expanded = false
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Text(
                                text = optionLabel(opt),
                                color = if (selected) Aqua else TextPrimary,
                                fontSize = 14.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Atenuado de sistema detrás de un Dialog. */
@Composable
fun DialogWindowBlur(dim: Float = 0.55f) {
    val view = LocalView.current
    SideEffect {
        val window = (view.parent as? DialogWindowProvider)?.window ?: return@SideEffect
        window.setDimAmount(dim)
    }
}

/** Diálogo emergente de vidrio opaco (PopupSurface) con desenfoque de ventana de sistema. */
@Composable
fun GlassAlertDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: (@Composable () -> Unit)? = null,
    icon: (@Composable () -> Unit)? = null,
    title: (@Composable () -> Unit)? = null,
    text: (@Composable () -> Unit)? = null
) {
    AlertDialog(
        onDismissRequest = onDismissRequest,
        confirmButton = confirmButton,
        modifier = modifier,
        dismissButton = dismissButton,
        icon = icon,
        title = title,
        text = {
            DialogWindowBlur()
            text?.invoke()
        },
        shape = RoundedCornerShape(20.dp),
        containerColor = PopupSurface,
        iconContentColor = Violet,
        titleContentColor = TextPrimary,
        textContentColor = TextMuted,
        tonalElevation = 0.dp
    )
}

/** Panel contenedor interno de vidrio suave. */
@Composable
fun GlassPanel(
    modifier: Modifier = Modifier,
    padding: Dp = 14.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    GlassSurface(
        shape = GlassChipShape,
        fillColor = TextPrimary.copy(alpha = 0.05f),
        borderColor = GlassBorder,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(padding),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            content = content
        )
    }
}

/** Menú desplegable emergente de vidrio (PopupSurface). */
@Composable
fun GlassDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        shape = RoundedCornerShape(16.dp),
        containerColor = PopupSurface,
        border = BorderStroke(1.dp, PopupBorder),
        tonalElevation = 0.dp,
        shadowElevation = 8.dp,
        modifier = modifier,
        content = content
    )
}

@Composable
fun AppProgressBar(progress: Float, modifier: Modifier = Modifier, color: Color = Aqua) {
    val animated by animateFloatAsState((progress / 100f).coerceIn(0f, 1f), label = "progress")
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(8.dp)
            .clip(CircleShape)
            .background(GlassFill)
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(animated)
                .clip(CircleShape)
                .background(Brush.horizontalGradient(listOf(Violet, color)))
        )
    }
}

/** Estado vacío con burbuja de icono de 64dp en aqua. */
@Composable
fun EmptyState(icon: ImageVector, title: String, message: String, tint: Color = Aqua) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 32.dp, horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        IconBubble(icon = icon, tint = tint, size = 64.dp)
        Spacer(Modifier.height(4.dp))
        Text(title, color = TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        Text(message, color = TextMuted, fontSize = 13.sp, textAlign = TextAlign.Center, lineHeight = 18.sp)
    }
}

@Composable
fun StatTile(value: String, label: String, color: Color, modifier: Modifier = Modifier) {
    GlassSurface(
        shape = GlassChipShape,
        fillColor = color.copy(alpha = 0.12f),
        borderColor = color.copy(alpha = 0.35f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Text(value, color = color, fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            Text(label, color = TextMuted, fontSize = 12.sp, maxLines = 1)
        }
    }
}

@Composable
fun Tag(text: String, color: Color) {
    Text(
        text = text,
        color = color,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(color.copy(alpha = 0.16f))
            .padding(horizontal = 8.dp, vertical = 4.dp)
    )
}

private data class BottomTabItem(
    val index: Int,
    @androidx.annotation.StringRes val labelRes: Int,
    val icon: ImageVector
)

/** Barra de navegación inferior flotante tipo vidrio con animación de píldora de traslación. */
@Composable
fun GlassBottomBar(
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val items = remember {
        listOf(
            BottomTabItem(0, R.string.components_inicio, Icons.Default.Home),
            BottomTabItem(1, R.string.components_pesados, Icons.Default.Storage),
            BottomTabItem(2, R.string.components_red_lan, Icons.Default.Lan),
            BottomTabItem(3, R.string.components_ajustes, Icons.Default.Settings)
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        GlassSurface(
            shape = GlassFloatingBarShape,
            fillColor = NavBg,
            borderColor = GlassBorder,
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(3.dp)
            ) {
                // Asignamos proporcionalmente un poco más de ancho a la pestaña seleccionada que muestra texto
                val totalWeight = (items.size - 1) * 1.0f + 1.45f
                val baseInactiveWidth = maxWidth / totalWeight
                val activeWidth = baseInactiveWidth * 1.45f

                // Cálculo de la posición x para cada pestaña
                fun getTabOffset(index: Int): Dp {
                    return if (index <= selectedTab) {
                        baseInactiveWidth * index
                    } else {
                        baseInactiveWidth * (index - 1) + activeWidth
                    }
                }

                val indicatorOffset by animateDpAsState(
                    targetValue = getTabOffset(selectedTab),
                    animationSpec = Motion.indicator(),
                    label = "indicatorOffset"
                )

                Box(
                    modifier = Modifier
                        .offset(x = indicatorOffset)
                        .width(activeWidth)
                        .fillMaxHeight()
                        .padding(vertical = 2.dp, horizontal = 2.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(NavSelectedPill)
                        .border(1.dp, SelectedVioletBorder, RoundedCornerShape(16.dp))
                )

                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items.forEach { item ->
                        val selected = item.index == selectedTab
                        val tabItemWidth = if (selected) activeWidth else baseInactiveWidth
                        val iconColor by animateColorAsState(if (selected) Aqua else TextMuted, animationSpec = Motion.fade(), label = "iconColor")
                        val textColor by animateColorAsState(if (selected) TextPrimary else TextMuted, animationSpec = Motion.fade(), label = "textColor")

                        Box(
                            modifier = Modifier
                                .width(tabItemWidth)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(18.dp))
                                .clickable { onTabSelected(item.index) },
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            ) {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = stringResource(item.labelRes),
                                    tint = iconColor,
                                    modifier = Modifier.size(19.dp)
                                )
                                AnimatedVisibility(
                                    visible = selected,
                                    enter = Motion.inlineEnter,
                                    exit = Motion.inlineExit
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = stringResource(item.labelRes),
                                            color = textColor,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AppBottomNavigationBar(
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    GlassBottomBar(
        selectedTab = selectedTab,
        onTabSelected = onTabSelected,
        modifier = modifier
    )
}

@Preview(showBackground = true)
@Composable
fun AppBottomNavigationBarPreview() {
    QubitExplorerTheme {
        AppBottomNavigationBar(
            selectedTab = 0,
            onTabSelected = {}
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF120B26)
@Composable
fun SectionCardPreview() {
    QubitExplorerTheme {
        SectionCard(
            title = stringResource(R.string.components_almacenamiento_local),
            icon = Icons.Default.Folder,
            subtitle = stringResource(R.string.components_muestra_carpetas_y_archivos_en),
            iconTint = Violet
        ) {
            PrimaryButton(
                text = stringResource(R.string.components_explorar_archivos),
                icon = Icons.Default.Folder,
                onClick = {}
            )
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF120B26)
@Composable
fun EmptyStatePreview() {
    QubitExplorerTheme {
        EmptyState(
            icon = Icons.Default.Folder,
            title = stringResource(R.string.components_carpeta_vacia),
            message = stringResource(R.string.components_no_hay_archivos_en_esta)
        )
    }
}

/**
 * Estado de un arrastre de selección. Recuerda la selección previa para que, al volver sin soltar, los elementos que
 * salen del rango recuperen el estado que tenían antes del arrastre.
 */
class DragSelection {
    private var base: Set<String> = emptySet()
    private var current: Set<String> = emptySet()
    private var select = true

    /** Llamar al iniciar el arrastre, antes de alternar [startKey]. */
    fun begin(startKey: String, selected: Set<String>) {
        base = selected
        select = startKey !in selected
        current = if (select) selected + startKey else selected - startKey
    }

    /** Aplica el rango actual y llama a [toggle] con el índice de cada elemento que debe cambiar. */
    fun update(keys: List<String>, startKey: Any, currentKey: Any, toggle: (Int) -> Unit) {
        val a = keys.indexOf(startKey as? String)
        val b = keys.indexOf(currentKey as? String)
        if (a < 0 || b < 0) return
        val range = minOf(a, b)..maxOf(a, b)
        keys.forEachIndexed { i, key ->
            val wanted = if (i in range) select else key in base
            if ((key in current) != wanted) {
                current = if (wanted) current + key else current - key
                toggle(i)
            }
        }
    }
}

/**
 * Mantener pulsado y arrastrar para seleccionar varios elementos de una lista.
 * Escucha en el pase Initial para adelantarse a los clics de cada tarjeta y consume el arrastre para que la lista
 * no haga scroll por su cuenta; si se pasa [scrollState], al acercar el dedo al borde superior o inferior la lista se
 * desplaza sola (acelera de forma suave según la cercanía al borde y el tiempo que el dedo sigue ahí) y sigue
 * seleccionando lo que pasa bajo el dedo.
 */
fun Modifier.dragToSelect(
    keyAt: (Offset) -> Any?,
    onSelectionStart: (Any) -> Unit,
    onDragOver: (startKey: Any, currentKey: Any) -> Unit,
    scrollState: ScrollableState? = null
): Modifier = pointerInput(scrollState) {
    coroutineScope {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            val endedEarly = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                while (true) {
                    val changes = awaitPointerEvent(PointerEventPass.Initial).changes
                    // Con un segundo dedo es un pellizco, no una pulsación larga
                    if (changes.count { it.pressed } > 1) return@withTimeoutOrNull true
                    val change = changes.firstOrNull { it.id == down.id } ?: return@withTimeoutOrNull true
                    if (!change.pressed) return@withTimeoutOrNull true
                    if ((change.position - down.position).getDistance() > viewConfiguration.touchSlop) {
                        return@withTimeoutOrNull true
                    }
                }
                @Suppress("UNREACHABLE_CODE")
                true
            }
            if (endedEarly != null) return@awaitEachGesture

            val startKey = keyAt(down.position) ?: return@awaitEachGesture
            onSelectionStart(startKey)
            var lastKey: Any = startKey
            var pointer = down.position
            val selectUnderPointer = {
                val key = keyAt(pointer)
                if (key != null && key != lastKey) {
                    lastKey = key
                    onDragOver(startKey, key)
                }
            }

            // Desplazamiento automático mientras el dedo está cerca de un borde
            val edge = 72.dp.toPx()
            val minTopSpeed = 260.dp.toPx()
            val maxTopSpeed = 900.dp.toPx()
            val autoScroll = scrollState?.let { state ->
                launch {
                    var speed = 0f
                    var heldSeconds = 0f
                    var lastFrame = withFrameNanos { it }
                    while (isActive) {
                        val frame = withFrameNanos { it }
                        val dt = (frame - lastFrame) / 1_000_000_000f
                        lastFrame = frame

                        // Con signo: negativo hacia arriba, positivo hacia abajo
                        val proximity = when {
                            pointer.y < edge -> -((edge - pointer.y) / edge).coerceIn(0f, 1f)
                            pointer.y > size.height - edge -> ((pointer.y - (size.height - edge)) / edge).coerceIn(0f, 1f)
                            else -> 0f
                        }
                        heldSeconds = if (proximity == 0f) 0f else heldSeconds + dt
                        val topSpeed = minTopSpeed + (maxTopSpeed - minTopSpeed) * (heldSeconds / 3f).coerceIn(0f, 1f)
                        val targetSpeed = topSpeed * proximity * kotlin.math.abs(proximity)

                        // Arranca despacio y frena enseguida al salir del borde
                        val response = if (proximity == 0f) 0.08f else 0.35f
                        speed += (targetSpeed - speed) * (1f - kotlin.math.exp(-dt / response))
                        if (proximity == 0f && kotlin.math.abs(speed) < 1f) speed = 0f

                        if (speed != 0f && state.scrollBy(speed * dt) != 0f) selectUnderPointer()
                    }
                }
            }

            while (true) {
                val change = awaitPointerEvent(PointerEventPass.Initial).changes
                    .firstOrNull { it.id == down.id } ?: break
                change.consume()
                if (!change.pressed) break
                pointer = change.position
                selectUnderPointer()
            }
            autoScroll?.cancel()
        }
    }
}


/**
 * Desplazamiento vertical animado de lo que la barra de selección empuja hacia arriba al aparecer
 * (o devuelve hacia abajo al irse). El valor cambia en el mismo frame que el scroll, sin parpadeo,
 * y luego vuelve a cero con el resorte de indicador del motor de animaciones.
 */
class SelectionBarShift internal constructor(private val scope: CoroutineScope) {
    var offset by mutableFloatStateOf(0f)
        private set
    private var job: Job? = null

    internal fun play(from: Float) {
        job?.cancel()
        offset = from
        job = scope.launch {
            animate(from, 0f, animationSpec = Motion.indicator()) { value, _ -> offset = value }
        }
    }
}

@Composable
fun rememberSelectionBarShift(): SelectionBarShift {
    val scope = rememberCoroutineScope()
    return remember { SelectionBarShift(scope) }
}

/** Elemento de lista situado encima de la barra de selección: acompaña su desplazamiento con una animación suave. */
fun LazyListScope.shiftedItem(
    shift: SelectionBarShift,
    key: Any? = null,
    content: @Composable LazyItemScope.() -> Unit
) = item(key = key) {
    Box(Modifier.graphicsLayer { translationY = shift.offset }) { content() }
}

/**
 * Para una barra que aparece dentro de una lista (elemento con clave [barKey]) por encima de lo que se está tocando:
 * compensa su altura en el mismo frame en que aparece y en el que desaparece, así las tarjetas de debajo no se
 * mueven ni parpadean, y lo que está arriba se desliza con [shift]. Si la barra está fijada arriba (su lugar quedó
 * fuera de pantalla) no desplaza nada. Se coloca dentro del contenido de la barra.
 */
@Composable
fun KeepListStillWhileShown(state: LazyListState, barKey: Any, barHeight: Dp, shift: SelectionBarShift) {
    val heightPx = with(LocalDensity.current) { barHeight.roundToPx() }
    DisposableEffect(Unit) {
        if (state.shiftAboveBar(barKey, heightPx)) shift.play(heightPx.toFloat())
        onDispose { if (state.shiftAboveBar(barKey, -heightPx)) shift.play(-heightPx.toFloat()) }
    }
}

private fun LazyListState.shiftAboveBar(barKey: Any, delta: Int): Boolean {
    val bar = layoutInfo.visibleItemsInfo.firstOrNull { it.key == barKey } ?: return false
    // Barra fijada arriba o por encima del primer elemento visible: la lista ya mantiene su posición sola
    if (firstVisibleItemIndex >= bar.index && bar.offset <= 0) return false
    requestScrollToItem(firstVisibleItemIndex, (firstVisibleItemScrollOffset + delta).coerceAtLeast(0))
    return true
}
