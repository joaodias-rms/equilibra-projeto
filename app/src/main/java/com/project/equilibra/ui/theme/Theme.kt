package com.project.equilibra.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val DarkColorScheme = darkColorScheme(
    primary = EquilibraPrimaryDark,
    onPrimary = EquilibraOnPrimaryDark,
    primaryContainer = EquilibraPrimaryContainerDark,
    onPrimaryContainer = EquilibraOnPrimaryContainerDark,
    secondary = EquilibraSecondaryDark,
    onSecondary = EquilibraOnSecondaryDark,
    secondaryContainer = EquilibraSecondaryContainerDark,
    onSecondaryContainer = EquilibraOnSecondaryContainerDark,
    tertiary = EquilibraTertiaryDark,
    onTertiary = EquilibraOnTertiaryDark,
    tertiaryContainer = EquilibraTertiaryContainerDark,
    onTertiaryContainer = EquilibraOnTertiaryContainerDark,
    background = EquilibraBackgroundDark,
    onBackground = EquilibraOnBackgroundDark,
    surface = EquilibraSurfaceDark,
    onSurface = EquilibraOnSurfaceDark,
    surfaceVariant = EquilibraSurfaceVariantDark,
    onSurfaceVariant = EquilibraOnSurfaceVariantDark,
    outline = EquilibraOutlineDark,
    error = EquilibraExpenseDark,
    errorContainer = EquilibraExpenseContainerDark,
)

private val LightColorScheme = lightColorScheme(
    primary = EquilibraPrimaryLight,
    onPrimary = EquilibraOnPrimaryLight,
    primaryContainer = EquilibraPrimaryContainerLight,
    onPrimaryContainer = EquilibraOnPrimaryContainerLight,
    secondary = EquilibraSecondaryLight,
    onSecondary = EquilibraOnSecondaryLight,
    secondaryContainer = EquilibraSecondaryContainerLight,
    onSecondaryContainer = EquilibraOnSecondaryContainerLight,
    tertiary = EquilibraTertiaryLight,
    onTertiary = EquilibraOnTertiaryLight,
    tertiaryContainer = EquilibraTertiaryContainerLight,
    onTertiaryContainer = EquilibraOnTertiaryContainerLight,
    background = EquilibraBackgroundLight,
    onBackground = EquilibraOnBackgroundLight,
    surface = EquilibraSurfaceLight,
    onSurface = EquilibraOnSurfaceLight,
    surfaceVariant = EquilibraSurfaceVariantLight,
    onSurfaceVariant = EquilibraOnSurfaceVariantLight,
    outline = EquilibraOutlineLight,
    error = EquilibraExpenseLight,
    errorContainer = EquilibraExpenseContainerLight,
)

@Composable
fun EquilibraTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        typography = Typography,
        content = content,
    )
}
