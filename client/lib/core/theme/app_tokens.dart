import 'package:flutter/material.dart';

/// 设计令牌：统一圆角、间距、渐变与阴影，供全应用引用。
@immutable
class AppTokens extends ThemeExtension<AppTokens> {
  const AppTokens({
    required this.brandGradient,
    required this.accentGradient,
    required this.heroGradient,
    required this.surfaceElevated,
    required this.surfaceSunken,
    required this.outlineSoft,
    required this.radiusSm,
    required this.radiusMd,
    required this.radiusLg,
    required this.radiusXl,
    required this.spaceXs,
    required this.spaceSm,
    required this.spaceMd,
    required this.spaceLg,
    required this.spaceXl,
    required this.cardShadow,
    required this.heroShadow,
  });

  final List<Color> brandGradient;
  final List<Color> accentGradient;
  final List<Color> heroGradient;
  final Color surfaceElevated;
  final Color surfaceSunken;
  final Color outlineSoft;
  final double radiusSm;
  final double radiusMd;
  final double radiusLg;
  final double radiusXl;
  final double spaceXs;
  final double spaceSm;
  final double spaceMd;
  final double spaceLg;
  final double spaceXl;
  final List<BoxShadow> cardShadow;
  final List<BoxShadow> heroShadow;

  LinearGradient get brandLinear => LinearGradient(
        colors: brandGradient,
        begin: Alignment.topLeft,
        end: Alignment.bottomRight,
      );

  LinearGradient get heroLinear => LinearGradient(
        colors: heroGradient,
        begin: Alignment.topLeft,
        end: Alignment.bottomRight,
      );

  LinearGradient get accentLinear => LinearGradient(
        colors: accentGradient,
        begin: Alignment.centerLeft,
        end: Alignment.centerRight,
      );

  @override
  AppTokens copyWith({
    List<Color>? brandGradient,
    List<Color>? accentGradient,
    List<Color>? heroGradient,
    Color? surfaceElevated,
    Color? surfaceSunken,
    Color? outlineSoft,
    double? radiusSm,
    double? radiusMd,
    double? radiusLg,
    double? radiusXl,
    double? spaceXs,
    double? spaceSm,
    double? spaceMd,
    double? spaceLg,
    double? spaceXl,
    List<BoxShadow>? cardShadow,
    List<BoxShadow>? heroShadow,
  }) {
    return AppTokens(
      brandGradient: brandGradient ?? this.brandGradient,
      accentGradient: accentGradient ?? this.accentGradient,
      heroGradient: heroGradient ?? this.heroGradient,
      surfaceElevated: surfaceElevated ?? this.surfaceElevated,
      surfaceSunken: surfaceSunken ?? this.surfaceSunken,
      outlineSoft: outlineSoft ?? this.outlineSoft,
      radiusSm: radiusSm ?? this.radiusSm,
      radiusMd: radiusMd ?? this.radiusMd,
      radiusLg: radiusLg ?? this.radiusLg,
      radiusXl: radiusXl ?? this.radiusXl,
      spaceXs: spaceXs ?? this.spaceXs,
      spaceSm: spaceSm ?? this.spaceSm,
      spaceMd: spaceMd ?? this.spaceMd,
      spaceLg: spaceLg ?? this.spaceLg,
      spaceXl: spaceXl ?? this.spaceXl,
      cardShadow: cardShadow ?? this.cardShadow,
      heroShadow: heroShadow ?? this.heroShadow,
    );
  }

  @override
  AppTokens lerp(ThemeExtension<AppTokens>? other, double t) {
    if (other is! AppTokens) return this;
    return AppTokens(
      brandGradient: _lerpColors(brandGradient, other.brandGradient, t),
      accentGradient: _lerpColors(accentGradient, other.accentGradient, t),
      heroGradient: _lerpColors(heroGradient, other.heroGradient, t),
      surfaceElevated: Color.lerp(surfaceElevated, other.surfaceElevated, t)!,
      surfaceSunken: Color.lerp(surfaceSunken, other.surfaceSunken, t)!,
      outlineSoft: Color.lerp(outlineSoft, other.outlineSoft, t)!,
      radiusSm: _lerpDouble(radiusSm, other.radiusSm, t),
      radiusMd: _lerpDouble(radiusMd, other.radiusMd, t),
      radiusLg: _lerpDouble(radiusLg, other.radiusLg, t),
      radiusXl: _lerpDouble(radiusXl, other.radiusXl, t),
      spaceXs: _lerpDouble(spaceXs, other.spaceXs, t),
      spaceSm: _lerpDouble(spaceSm, other.spaceSm, t),
      spaceMd: _lerpDouble(spaceMd, other.spaceMd, t),
      spaceLg: _lerpDouble(spaceLg, other.spaceLg, t),
      spaceXl: _lerpDouble(spaceXl, other.spaceXl, t),
      cardShadow: BoxShadow.lerpList(cardShadow, other.cardShadow, t) ?? cardShadow,
      heroShadow: BoxShadow.lerpList(heroShadow, other.heroShadow, t) ?? heroShadow,
    );
  }

  static List<Color> _lerpColors(List<Color> a, List<Color> b, double t) {
    final length = a.length < b.length ? a.length : b.length;
    return List<Color>.generate(
      length,
      (index) => Color.lerp(a[index], b[index], t)!,
    );
  }

  static double _lerpDouble(double a, double b, double t) => a + (b - a) * t;
}

/// 便捷读取令牌：`context.tokens`。
extension AppTokensX on BuildContext {
  AppTokens get tokens => Theme.of(this).extension<AppTokens>()!;
}
