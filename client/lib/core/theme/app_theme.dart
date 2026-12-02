import 'package:flutter/material.dart';

import 'accent_palette.dart';
import 'app_tokens.dart';

class AppTheme {
  const AppTheme._();

  static ThemeData light([AccentPalette palette = AccentPalette.indigo]) =>
      _build(palette, Brightness.light);

  static ThemeData dark([AccentPalette palette = AccentPalette.indigo]) =>
      _build(palette, Brightness.dark);

  static ThemeData _build(AccentPalette palette, Brightness brightness) {
    final isDark = brightness == Brightness.dark;
    final scheme = ColorScheme.fromSeed(
      seedColor: palette.primary,
      brightness: brightness,
    ).copyWith(
      primary: palette.primary,
      secondary: palette.secondary,
      tertiary: palette.accent,
      surface: isDark ? const Color(0xFF14161C) : const Color(0xFFF7F8FC),
      surfaceContainerHighest: isDark ? const Color(0xFF1E222C) : Colors.white,
    );

    final tokens = AppTokens(
      brandGradient: [palette.primary, palette.secondary],
      accentGradient: [palette.accent, palette.secondary],
      heroGradient: isDark
          ? [palette.primary.withValues(alpha: 0.42), const Color(0xFF1B1F2A)]
          : [palette.primary, palette.secondary.withValues(alpha: 0.86)],
      surfaceElevated: isDark ? const Color(0xFF1B1F27) : Colors.white,
      surfaceSunken: isDark ? const Color(0xFF101319) : const Color(0xFFF1F3F9),
      outlineSoft: isDark ? const Color(0xFF2A2F3A) : const Color(0xFFE7EAF3),
      radiusSm: 10,
      radiusMd: 14,
      radiusLg: 20,
      radiusXl: 28,
      spaceXs: 6,
      spaceSm: 10,
      spaceMd: 16,
      spaceLg: 24,
      spaceXl: 32,
      cardShadow: [
        BoxShadow(
          color: isDark ? Colors.black.withValues(alpha: 0.35) : palette.primary.withValues(alpha: 0.06),
          blurRadius: 18,
          offset: const Offset(0, 8),
        ),
      ],
      heroShadow: [
        BoxShadow(
          color: palette.primary.withValues(alpha: isDark ? 0.28 : 0.32),
          blurRadius: 28,
          offset: const Offset(0, 14),
        ),
      ],
    );

    final base = ThemeData(
      colorScheme: scheme,
      useMaterial3: true,
      brightness: brightness,
      scaffoldBackgroundColor: scheme.surface,
      splashFactory: InkSparkle.splashFactory,
      visualDensity: VisualDensity.standard,
      extensions: [tokens],
    );

    final textTheme = _textTheme(base.textTheme, scheme);

    return base.copyWith(
      textTheme: textTheme,
      primaryTextTheme: textTheme,
      appBarTheme: AppBarTheme(
        backgroundColor: Colors.transparent,
        surfaceTintColor: Colors.transparent,
        foregroundColor: scheme.onSurface,
        elevation: 0,
        scrolledUnderElevation: 0,
        centerTitle: false,
        titleTextStyle: textTheme.titleLarge,
      ),
      cardTheme: CardThemeData(
        clipBehavior: Clip.antiAlias,
        elevation: 0,
        color: tokens.surfaceElevated,
        surfaceTintColor: Colors.transparent,
        margin: EdgeInsets.zero,
        shape: RoundedRectangleBorder(
          borderRadius: BorderRadius.circular(tokens.radiusLg),
          side: BorderSide(color: tokens.outlineSoft),
        ),
      ),
      filledButtonTheme: FilledButtonThemeData(
        style: FilledButton.styleFrom(
          minimumSize: const Size(0, 48),
          padding: const EdgeInsets.symmetric(horizontal: 22),
          shape: RoundedRectangleBorder(
            borderRadius: BorderRadius.circular(tokens.radiusMd),
          ),
          textStyle: const TextStyle(fontWeight: FontWeight.w600),
        ),
      ),
      outlinedButtonTheme: OutlinedButtonThemeData(
        style: OutlinedButton.styleFrom(
          minimumSize: const Size(0, 44),
          padding: const EdgeInsets.symmetric(horizontal: 18),
          side: BorderSide(color: tokens.outlineSoft),
          shape: RoundedRectangleBorder(
            borderRadius: BorderRadius.circular(tokens.radiusMd),
          ),
        ),
      ),
      textButtonTheme: TextButtonThemeData(
        style: TextButton.styleFrom(
          shape: RoundedRectangleBorder(
            borderRadius: BorderRadius.circular(tokens.radiusSm),
          ),
        ),
      ),
      inputDecorationTheme: InputDecorationTheme(
        filled: true,
        fillColor: tokens.surfaceSunken,
        contentPadding: const EdgeInsets.symmetric(horizontal: 16, vertical: 14),
        border: OutlineInputBorder(
          borderRadius: BorderRadius.circular(tokens.radiusMd),
          borderSide: BorderSide.none,
        ),
        enabledBorder: OutlineInputBorder(
          borderRadius: BorderRadius.circular(tokens.radiusMd),
          borderSide: BorderSide.none,
        ),
        focusedBorder: OutlineInputBorder(
          borderRadius: BorderRadius.circular(tokens.radiusMd),
          borderSide: BorderSide(color: scheme.primary, width: 1.6),
        ),
        errorBorder: OutlineInputBorder(
          borderRadius: BorderRadius.circular(tokens.radiusMd),
          borderSide: BorderSide(color: scheme.error),
        ),
      ),
      chipTheme: ChipThemeData(
        backgroundColor: tokens.surfaceSunken,
        side: BorderSide(color: tokens.outlineSoft),
        shape: RoundedRectangleBorder(
          borderRadius: BorderRadius.circular(tokens.radiusSm),
        ),
        labelStyle: textTheme.labelMedium,
        padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 2),
      ),
      dividerTheme: DividerThemeData(color: tokens.outlineSoft, thickness: 1, space: 1),
      sliderTheme: SliderThemeData(
        activeTrackColor: scheme.primary,
        inactiveTrackColor: palette.primary.withValues(alpha: 0.16),
        thumbColor: scheme.primary,
        overlayColor: palette.primary.withValues(alpha: 0.12),
      ),
      navigationBarTheme: NavigationBarThemeData(
        backgroundColor: tokens.surfaceElevated,
        indicatorColor: palette.primary.withValues(alpha: 0.14),
        surfaceTintColor: Colors.transparent,
        elevation: 0,
        labelBehavior: NavigationDestinationLabelBehavior.alwaysShow,
      ),
      snackBarTheme: SnackBarThemeData(
        behavior: SnackBarBehavior.floating,
        shape: RoundedRectangleBorder(
          borderRadius: BorderRadius.circular(tokens.radiusMd),
        ),
      ),
      dialogTheme: DialogThemeData(
        backgroundColor: tokens.surfaceElevated,
        surfaceTintColor: Colors.transparent,
        shape: RoundedRectangleBorder(
          borderRadius: BorderRadius.circular(tokens.radiusXl),
        ),
      ),
      progressIndicatorTheme: ProgressIndicatorThemeData(
        color: scheme.primary,
        linearTrackColor: palette.primary.withValues(alpha: 0.14),
        circularTrackColor: palette.primary.withValues(alpha: 0.14),
      ),
    );
  }

  static TextTheme _textTheme(TextTheme base, ColorScheme scheme) {
    TextStyle style(TextStyle? source, {double? size, FontWeight? weight, double? spacing, double? height}) {
      return (source ?? const TextStyle()).copyWith(
        fontSize: size,
        fontWeight: weight,
        letterSpacing: spacing,
        height: height,
        color: source?.color ?? scheme.onSurface,
      );
    }

    return base.copyWith(
      displaySmall: style(base.displaySmall, size: 34, weight: FontWeight.w700, spacing: -0.8),
      headlineMedium: style(base.headlineMedium, size: 27, weight: FontWeight.w700, spacing: -0.4),
      headlineSmall: style(base.headlineSmall, size: 23, weight: FontWeight.w700, spacing: -0.3),
      titleLarge: style(base.titleLarge, size: 19, weight: FontWeight.w700, spacing: -0.2),
      titleMedium: style(base.titleMedium, size: 16, weight: FontWeight.w600),
      titleSmall: style(base.titleSmall, size: 14, weight: FontWeight.w600, spacing: 0.1),
      bodyLarge: style(base.bodyLarge, size: 15, height: 1.55),
      bodyMedium: style(base.bodyMedium, size: 14, height: 1.5),
      bodySmall: style(base.bodySmall, size: 12.5, height: 1.45),
      labelLarge: style(base.labelLarge, size: 14, weight: FontWeight.w600),
      labelMedium: style(base.labelMedium, size: 12, weight: FontWeight.w500),
    );
  }
}
