import 'package:flutter/foundation.dart';

import '../../../core/network/api_exception.dart';
import '../data/report_repository.dart';
import '../domain/report_models.dart';

class ReportController extends ChangeNotifier {
  ReportController(this._repository);

  final ReportRepository _repository;

  LearningReport? _report;
  bool _busy = false;
  String? _errorMessage;

  LearningReport? get report => _report;
  bool get busy => _busy;
  String? get errorMessage => _errorMessage;

  Future<void> load({int days = 14}) async {
    _busy = true;
    _errorMessage = null;
    notifyListeners();
    try {
      _report = await _repository.overview(days: days);
    } on ApiException catch (error) {
      _errorMessage = error.message;
    } finally {
      _busy = false;
      notifyListeners();
    }
  }
}
