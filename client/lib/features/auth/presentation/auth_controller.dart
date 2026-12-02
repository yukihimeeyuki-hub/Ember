import 'package:flutter/foundation.dart';
import 'package:shared_preferences/shared_preferences.dart';

import '../../../core/network/api_exception.dart';
import '../../../core/storage/preference_keys.dart';
import '../data/auth_repository.dart';
import '../domain/auth_session.dart';

class AuthController extends ChangeNotifier {
  AuthController(this._repository, this._preferences) {
    _token = _preferences.getString(PreferenceKeys.authToken);
    _username = _preferences.getString(PreferenceKeys.username) ?? '';
    _nickname = _preferences.getString(PreferenceKeys.nickname) ?? '';
  }

  final AuthRepository _repository;
  final SharedPreferences _preferences;

  String? _token;
  String _username = '';
  String _nickname = '';
  bool _busy = false;
  String? _errorMessage;

  String? get token => _token;
  String get username => _username;
  String get nickname => _nickname.isEmpty ? _username : _nickname;
  bool get busy => _busy;
  String? get errorMessage => _errorMessage;
  bool get isLoggedIn => _token != null && _token!.isNotEmpty;

  Future<bool> login(String username, String password) =>
      _run(() => _repository.login(username.trim(), password));

  Future<bool> register(String username, String password, String? nickname) =>
      _run(() => _repository.register(username.trim(), password, nickname?.trim()));

  Future<void> logout() async {
    _token = null;
    _username = '';
    _nickname = '';
    await _preferences.remove(PreferenceKeys.authToken);
    await _preferences.remove(PreferenceKeys.username);
    await _preferences.remove(PreferenceKeys.nickname);
    notifyListeners();
  }

  Future<bool> _run(Future<AuthSession> Function() action) async {
    _busy = true;
    _errorMessage = null;
    notifyListeners();
    try {
      final session = await action();
      _token = session.token;
      _username = session.username;
      _nickname = session.nickname;
      await _preferences.setString(PreferenceKeys.authToken, session.token);
      await _preferences.setString(PreferenceKeys.username, session.username);
      await _preferences.setString(PreferenceKeys.nickname, session.nickname);
      return true;
    } on ApiException catch (error) {
      _errorMessage = error.message;
      return false;
    } catch (error) {
      _errorMessage = '登录失败：$error';
      return false;
    } finally {
      _busy = false;
      notifyListeners();
    }
  }
}
