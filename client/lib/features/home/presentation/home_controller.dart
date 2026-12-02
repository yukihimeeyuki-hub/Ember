import 'package:flutter/foundation.dart';

import '../../../core/network/api_exception.dart';
import '../data/health_repository.dart';
import '../domain/server_health.dart';

enum LoadStatus { idle, loading, success, failure }

class HomeController extends ChangeNotifier {
  HomeController(this._repository);

  final HealthRepository _repository;

  LoadStatus _status = LoadStatus.idle;
  ServerHealth? _health;
  String? _error;

  LoadStatus get status => _status;
  ServerHealth? get health => _health;
  String? get error => _error;

  Future<void> load() async {
    if (_status == LoadStatus.loading) return;
    _status = LoadStatus.loading;
    _error = null;
    notifyListeners();

    try {
      _health = await _repository.fetchHealth();
      _status = LoadStatus.success;
    } on ApiException catch (error) {
      _error = error.message;
      _status = LoadStatus.failure;
    } catch (error) {
      _error = '未知错误：$error';
      _status = LoadStatus.failure;
    }
    notifyListeners();
  }
}
