package com.cobaem.app.core.designsystem

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CobaemTopBar(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    navigationIcon: (@Composable () -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        TopAppBar(
            title = {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            },
            navigationIcon = {
                when {
                    navigationIcon != null -> navigationIcon()
                    onBack != null -> {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.size(CobaemSpacing.TouchTarget)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Regresar",
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }
                }
            },
            actions = actions,
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.background,
                scrolledContainerColor = CobaemSurface,
                titleContentColor = MaterialTheme.colorScheme.onBackground,
                navigationIconContentColor = MaterialTheme.colorScheme.onBackground,
                actionIconContentColor = MaterialTheme.colorScheme.onBackground
            )
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 1.dp)
    }
}

/** Nivel 1 — Contenedor base 100% sólido. */
@Composable
fun CobaemCard(
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.large,
    shadowElevation: Dp = 0.dp,
    borderColor: Color = MaterialTheme.colorScheme.outline,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        color = containerColor,
        border = if (shape == RectangleShape) null else BorderStroke(1.dp, borderColor),
        shadowElevation = shadowElevation
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            content = content
        )
    }
}

/** Nivel 2 — Superficie elevada 100% sólida para KPIs, héroes y bloques protagonistas. */
@Composable
fun CobaemElevatedCard(
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.large,
    borderColor: Color = CobaemBorderStrong,
    containerColor: Color = CobaemSurfaceElevated,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        color = containerColor,
        border = if (shape == RectangleShape) null else BorderStroke(1.dp, borderColor),
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            content = content
        )
    }
}

/** Nivel 2 con cabecera vino sólida reservada para bloques protagonistas/héroe. */
@Composable
fun CobaemBandedCard(
    headerTitle: String,
    modifier: Modifier = Modifier,
    headerTrailing: (@Composable () -> Unit)? = null,
    shape: Shape = MaterialTheme.shapes.large,
    shadowElevation: Dp = 0.dp,
    uppercaseHeader: Boolean = false,
    headerColor: Color = CobaemWine,
    containerColor: Color = CobaemSurfaceElevated,
    borderColor: Color = CobaemBorderStrong,
    content: @Composable ColumnScope.() -> Unit
) {
    val displayTitle = if (uppercaseHeader) {
        headerTitle.uppercase(Locale.getDefault())
    } else {
        headerTitle
    }
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        color = containerColor,
        border = if (shape == RectangleShape) null else BorderStroke(1.dp, borderColor),
        shadowElevation = shadowElevation
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(headerColor)
                    .padding(horizontal = CobaemSpacing.Sm, vertical = CobaemSpacing.Sm),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = displayTitle,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = CobaemOnWine,
                    modifier = Modifier.weight(1f)
                )
                if (headerTrailing != null) {
                    Spacer(Modifier.width(CobaemSpacing.Xs))
                    headerTrailing()
                }
            }
            content()
        }
    }
}

/** Nivel 3 — Superficie de overlay/diálogo 100% sólida. */
@Composable
fun CobaemDialogSurface(
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.extraLarge,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        color = CobaemSurfaceOverlay,
        border = BorderStroke(1.dp, CobaemBorderAccent),
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            content = content
        )
    }
}

@Composable
fun CobaemSectionHeader(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = CobaemTextPrimary
        )
        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** Fila de directorio agrupado (Nivel 1) para reemplazar tarjetas repetitivas idénticas. */
@Composable
fun CobaemDirectoryRow(
    title: String,
    subtitle: String? = null,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    badge: String? = null,
    iconTint: Color = CobaemGold,
    iconContainer: Color = CobaemSurfaceElevated
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = CobaemSpacing.Sm, vertical = CobaemSpacing.Sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(CobaemSpacing.Sm)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(MaterialTheme.shapes.medium)
                .background(iconContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = iconTint,
                modifier = Modifier.size(22.dp)
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (!badge.isNullOrBlank()) {
            CobaemStatusPill(
                text = badge,
                containerColor = CobaemGoldSoft,
                contentColor = CobaemGold,
                borderColor = CobaemGradeYellowBorder
            )
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = CobaemTextMuted,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
fun InstitutionalHeader(
    modifier: Modifier = Modifier,
    showBanner: Boolean = true
) {
    CobaemElevatedCard(
        modifier = modifier,
        shape = MaterialTheme.shapes.large
    ) {
        // Placa sólida clara para conservar contraste óptimo de los escudos oficiales
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(CobaemLogoPlate)
                .padding(horizontal = CobaemSpacing.Sm, vertical = CobaemSpacing.Sm),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                painter = painterResource(id = R.drawable.logo_cobaem),
                contentDescription = "Logo COBAEM",
                modifier = Modifier.height(40.dp),
                contentScale = ContentScale.Fit
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "COBAEM",
                    style = MaterialTheme.typography.titleMedium,
                    color = CobaemWineDark,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Portal Escolar",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF5A5656)
                )
            }
            Image(
                painter = painterResource(id = R.drawable.logo_edomex),
                contentDescription = "Logo Estado de México",
                modifier = Modifier.height(40.dp),
                contentScale = ContentScale.Fit
            )
        }
        if (showBanner) {
            Image(
                painter = painterResource(id = R.drawable.banner_cobaem),
                contentDescription = "Banner COBAEM",
                modifier = Modifier
                    .fillMaxWidth()
                    .height(144.dp),
                contentScale = ContentScale.Crop
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CobaemWineDark)
                    .padding(horizontal = CobaemSpacing.Sm, vertical = CobaemSpacing.Xs)
            ) {
                Text(
                    text = "Colegio de Bachilleres del Estado de México",
                    style = MaterialTheme.typography.labelMedium,
                    color = CobaemOnWine,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun SectionTileCard(
    title: String,
    subtitle: String? = null,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    badge: String? = null,
    iconTint: Color = CobaemOnWine,
    iconContainer: Color = CobaemWine
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 120.dp)
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(CobaemSpacing.Sm),
            verticalArrangement = Arrangement.spacedBy(CobaemSpacing.Sm)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(MaterialTheme.shapes.medium)
                        .background(iconContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = iconTint,
                        modifier = Modifier.size(24.dp)
                    )
                }
                if (!badge.isNullOrBlank()) {
                    CobaemStatusPill(
                        text = badge,
                        containerColor = CobaemGoldSoft,
                        contentColor = CobaemGold,
                        borderColor = CobaemGradeYellowBorder
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(CobaemSpacing.Micro)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun CobaemFeaturedActionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    badge: String? = null
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.large,
        color = CobaemWine,
        border = BorderStroke(1.dp, CobaemBorderStrong),
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(CobaemSpacing.Sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(CobaemSpacing.Sm)
        ) {
            Box(
                modifier = Modifier
                    .size(CobaemSpacing.TouchTarget)
                    .clip(MaterialTheme.shapes.medium)
                    .background(CobaemWineDark),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = CobaemOnWine,
                    modifier = Modifier.size(24.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(CobaemSpacing.Micro)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(CobaemSpacing.Xs)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = CobaemOnWine,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (!badge.isNullOrBlank()) {
                        CobaemStatusPill(
                            text = badge,
                            containerColor = CobaemWineDark,
                            contentColor = CobaemGold,
                            borderColor = CobaemGradeYellowBorder
                        )
                    }
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = CobaemOnWineMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = CobaemGold,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
fun CobaemStatusPill(
    text: String,
    modifier: Modifier = Modifier,
    containerColor: Color = CobaemSurfaceSubtle,
    contentColor: Color = CobaemTextPrimary,
    borderColor: Color? = CobaemBorder
) {
    Surface(
        modifier = modifier,
        color = containerColor,
        shape = MaterialTheme.shapes.small,
        border = borderColor?.let { BorderStroke(1.dp, it) }
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = CobaemSpacing.Xs, vertical = CobaemSpacing.Micro)
        )
    }
}

@Composable
fun CobaemNoticeBanner(
    text: String,
    modifier: Modifier = Modifier,
    isError: Boolean = false,
    isSuccess: Boolean = false,
    isWarning: Boolean = false
) {
    val bgColor = when {
        isError -> CobaemGradeFailSoft
        isSuccess -> CobaemGradePassSoft
        isWarning -> CobaemGradeYellowSoft
        else -> CobaemSurfaceElevated
    }
    val fgColor = when {
        isError -> CobaemGradeFail
        isSuccess -> CobaemGradePass
        isWarning -> CobaemGradeYellow
        else -> CobaemTextPrimary
    }
    val borderColor = when {
        isError -> CobaemGradeFailBorder
        isSuccess -> CobaemGradePassBorder
        isWarning -> CobaemGradeYellowBorder
        else -> CobaemBorderStrong
    }
    val icon = when {
        isError -> Icons.Rounded.ErrorOutline
        isSuccess -> Icons.Rounded.CheckCircle
        else -> Icons.Rounded.Info
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = bgColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = CobaemSpacing.Sm, vertical = CobaemSpacing.Xs + CobaemSpacing.Micro),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(CobaemSpacing.Xs)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = fgColor,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = fgColor
            )
        }
    }
}

@Composable
fun CobaemEmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    CobaemCard(
        modifier = modifier,
        shape = MaterialTheme.shapes.large
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = CobaemSpacing.Md, vertical = CobaemSpacing.Lg),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(CobaemSpacing.Xs)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(CobaemWine),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = CobaemOnWine,
                    modifier = Modifier.size(28.dp)
                )
            }
            Spacer(Modifier.height(CobaemSpacing.Micro))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun cobaemOutlinedTextFieldColors(): TextFieldColors = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = CobaemSurface,
    unfocusedContainerColor = CobaemSurface,
    disabledContainerColor = CobaemCanvas,
    focusedTextColor = CobaemTextPrimary,
    unfocusedTextColor = CobaemTextPrimary,
    disabledTextColor = CobaemTextMuted,
    focusedBorderColor = CobaemGold,
    unfocusedBorderColor = CobaemBorderStrong,
    focusedLabelColor = CobaemGold,
    unfocusedLabelColor = CobaemTextSecondary,
    focusedLeadingIconColor = CobaemGold,
    unfocusedLeadingIconColor = CobaemTextMuted,
    focusedPlaceholderColor = CobaemTextMuted,
    unfocusedPlaceholderColor = CobaemTextMuted,
    cursorColor = CobaemGold
)

@Composable
fun cobaemPrimaryButtonColors(): ButtonColors = ButtonDefaults.buttonColors(
    containerColor = CobaemWine,
    contentColor = CobaemOnWine,
    disabledContainerColor = CobaemSurfaceSubtle,
    disabledContentColor = CobaemTextMuted
)

@Composable
fun cobaemAccentButtonColors(): ButtonColors = ButtonDefaults.buttonColors(
    containerColor = CobaemGold,
    contentColor = CobaemOnGold,
    disabledContainerColor = CobaemSurfaceSubtle,
    disabledContentColor = CobaemTextMuted
)

@Composable
fun cobaemSwitchColors(): SwitchColors = SwitchDefaults.colors(
    checkedThumbColor = CobaemOnGold,
    checkedTrackColor = CobaemGold,
    checkedBorderColor = CobaemGold,
    uncheckedThumbColor = CobaemTextSecondary,
    uncheckedTrackColor = CobaemSurfaceSubtle,
    uncheckedBorderColor = CobaemBorderStrong
)
