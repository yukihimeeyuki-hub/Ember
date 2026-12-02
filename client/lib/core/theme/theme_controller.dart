import 'package:flutter/material.dart';
import 'package:shared_preferences/shared_preferences.dart';

import '../storage/preference_keys.dart';
import 'accent_palette.dart';

class ThemeController extends ChangeNotifier {
  ThemeController(this._preferences)
      : _mode = _read(_preferences),
        _accent = AccentPalette.fromName(
          _preferences.getString(PreferenceKeys.accent),
        );

  final SharedPreferences _preferences;
  ThemeMode _mode;
  AccentPalette _accent;

  ThemeMode get mode => _mode;

  AccentPalette get accent => _accent;

  Future<void> setMode(ThemeMode mode) async {
    if (mode == _mode) return;
    _mode = mode;
    notifyListeners();
    await _preferences.setString(PreferenceKeys.themeMode, mode.name);
  }

  Future<void> setAccent(AccentPalette accent) async {
    if (accent == _accent) return;
    _accent = accent;
    notifyListeners();
    await _preferences.setString(PreferenceKeys.accent, accent.name);
  }

  static ThemeMode _read(SharedPreferences preferences) {
    return switch (preferences.getString(PreferenceKeys.themeMode)) {
      'light' => ThemeMode.light,
      'dark' => ThemeMode.dark,
      _ => ThemeMode.system,
    };
  }
}
