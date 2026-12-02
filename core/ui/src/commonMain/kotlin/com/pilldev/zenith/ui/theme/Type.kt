package com.pilldev.zenith.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

public val GoogleSansFlexFamily: FontFamily = FontFamily.SansSerif

public val DefaultTypography: Typography =
    Typography().run {
        Typography(
            displayLarge = displayLarge.copy(fontFamily = GoogleSansFlexFamily),
            displayMedium = displayMedium.copy(fontFamily = GoogleSansFlexFamily),
            displaySmall = displaySmall.copy(fontFamily = GoogleSansFlexFamily),
            headlineLarge = headlineLarge.copy(fontFamily = GoogleSansFlexFamily),
            headlineMedium = headlineMedium.copy(fontFamily = GoogleSansFlexFamily),
            headlineSmall = headlineSmall.copy(fontFamily = GoogleSansFlexFamily),
            titleLarge = titleLarge.copy(fontFamily = GoogleSansFlexFamily),
            titleMedium = titleMedium.copy(fontFamily = GoogleSansFlexFamily),
            titleSmall = titleSmall.copy(fontFamily = GoogleSansFlexFamily),
            bodyLarge = bodyLarge.copy(fontFamily = GoogleSansFlexFamily),
            bodyMedium = bodyMedium.copy(fontFamily = GoogleSansFlexFamily),
            bodySmall = bodySmall.copy(fontFamily = GoogleSansFlexFamily),
            labelLarge = labelLarge.copy(fontFamily = GoogleSansFlexFamily),
            labelMedium = labelMedium.copy(fontFamily = GoogleSansFlexFamily),
            labelSmall = labelSmall.copy(fontFamily = GoogleSansFlexFamily),
        )
    }

public val CustomTypography: Typography =
    Typography(
        displayLarge =
            TextStyle(
                fontFamily = GoogleSansFlexFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 57.sp,
                lineHeight = 64.sp,
                letterSpacing = (-0.25).sp,
            ),
        displayMedium =
            TextStyle(
                fontFamily = GoogleSansFlexFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 45.sp,
                lineHeight = 52.sp,
                letterSpacing = 0.sp,
            ),
        displaySmall =
            TextStyle(
                fontFamily = GoogleSansFlexFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 36.sp,
                lineHeight = 44.sp,
                letterSpacing = 0.sp,
            ),
        headlineLarge =
            TextStyle(
                fontFamily = GoogleSansFlexFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 32.sp,
                lineHeight = 40.sp,
                letterSpacing = 0.sp,
            ),
        headlineMedium =
            TextStyle(
                fontFamily = GoogleSansFlexFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 28.sp,
                lineHeight = 36.sp,
                letterSpacing = 0.sp,
            ),
        headlineSmall =
            TextStyle(
                fontFamily = GoogleSansFlexFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 24.sp,
                lineHeight = 32.sp,
                letterSpacing = 0.sp,
            ),
        titleLarge =
            TextStyle(
                fontFamily = GoogleSansFlexFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 22.sp,
                lineHeight = 28.sp,
                letterSpacing = 0.sp,
            ),
        titleMedium =
            TextStyle(
                fontFamily = GoogleSansFlexFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 16.sp,
                lineHeight = 24.sp,
                letterSpacing = 0.15.sp,
            ),
        titleSmall =
            TextStyle(
                fontFamily = GoogleSansFlexFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                letterSpacing = 0.1.sp,
            ),
        bodyLarge =
            TextStyle(
                fontFamily = GoogleSansFlexFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 16.sp,
                lineHeight = 24.sp,
                letterSpacing = 0.5.sp,
            ),
        bodyMedium =
            TextStyle(
                fontFamily = GoogleSansFlexFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                letterSpacing = 0.25.sp,
            ),
        bodySmall =
            TextStyle(
                fontFamily = GoogleSansFlexFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                letterSpacing = 0.4.sp,
            ),
        labelLarge =
            TextStyle(
                fontFamily = GoogleSansFlexFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                letterSpacing = 0.1.sp,
            ),
        labelMedium =
            TextStyle(
                fontFamily = GoogleSansFlexFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                letterSpacing = 0.5.sp,
            ),
        labelSmall =
            TextStyle(
                fontFamily = GoogleSansFlexFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 11.sp,
                lineHeight = 16.sp,
                letterSpacing = 0.5.sp,
            ),
    )

public val EmphasizedTypography: Typography =
    Typography(
        displayLarge = CustomTypography.displayLarge.copy(fontWeight = FontWeight.Medium, letterSpacing = 0.sp),
        displayMedium = CustomTypography.displayMedium.copy(fontWeight = FontWeight.Medium, letterSpacing = 0.sp),
        displaySmall = CustomTypography.displaySmall.copy(fontWeight = FontWeight.Medium, letterSpacing = 0.sp),
        headlineLarge = CustomTypography.headlineLarge.copy(fontWeight = FontWeight.Medium, letterSpacing = 0.sp),
        headlineMedium = CustomTypography.headlineMedium.copy(fontWeight = FontWeight.Medium, letterSpacing = 0.sp),
        headlineSmall = CustomTypography.headlineSmall.copy(fontWeight = FontWeight.Medium, letterSpacing = 0.sp),
        titleLarge = CustomTypography.titleLarge.copy(fontWeight = FontWeight.Medium, letterSpacing = 0.sp),
        titleMedium = CustomTypography.titleMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.15.sp),
        titleSmall = CustomTypography.titleSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.1.sp),
        bodyLarge = CustomTypography.bodyLarge.copy(fontWeight = FontWeight.Medium, letterSpacing = 0.15.sp),
        bodyMedium = CustomTypography.bodyMedium.copy(fontWeight = FontWeight.Medium, letterSpacing = 0.25.sp),
        bodySmall = CustomTypography.bodySmall.copy(fontWeight = FontWeight.Medium, letterSpacing = 0.4.sp),
        labelLarge = CustomTypography.labelLarge.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.1.sp),
        labelMedium = CustomTypography.labelMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp),
        labelSmall = CustomTypography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp),
    )

public val LocalEmphasizedTypography: ProvidableCompositionLocal<Typography> = staticCompositionLocalOf { EmphasizedTypography }
