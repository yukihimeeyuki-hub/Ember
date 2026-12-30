import 'dart:convert';

import 'package:shared_preferences/shared_preferences.dart';

/// 轻量只读离线缓存：网络不可用时回退到上次成功加载的数据。
class OfflineCache {
  const OfflineCache(this._preferences);

  final SharedPreferences _preferences;

  Future<void> writeJson(String key, Object value) async {
    await _preferences.setString(_storageKey(key), jsonEncode(value));
  }

  Object? readJson(String key) {
    final raw = _preferences.getString(_storageKey(key));
    if (raw == null || raw.isEmpty) return null;
    try {
      return jsonDecode(raw);
    } on FormatException {
      return null;
    }
  }

  String _storageKey(String key) => 'cache_$key';
}
