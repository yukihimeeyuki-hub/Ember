import 'package:flutter/foundation.dart';

import '../../../core/network/api_exception.dart';
import '../data/review_repository.dart';
import '../domain/review_models.dart';

class ReviewController extends ChangeNotifier {
  ReviewController(this._repository);

  final ReviewRepository _repository;

  List<ReviewItem> _items = const [];
  ReviewStats? _stats;
  bool _busy = false;
  String? _errorMessage;
  String _mode = 'DUE';

  List<ReviewItem> get items => _items;
  ReviewStats? get stats => _stats;
  bool get busy => _busy;
  String? get errorMessage => _errorMessage;
  String get mode => _mode;

  Future<void> load() async {
    _busy = true;
    _errorMessage = null;
    notifyListeners();
    try {
      _items = await _repository.today(mode: _mode);
      _stats = await _repository.stats();
    } on ApiException catch (error) {
      _errorMessage = error.message;
    } finally {
      _busy = false;
      notifyListeners();
    }
  }

  Future<void> setMode(String mode) async {
    if (_mode == mode) return;
    _mode = mode;
    await load();
  }

  Future<void> submitQuality(ReviewItem item, int quality) async {
    _busy = true;
    _errorMessage = null;
    notifyListeners();
    try {
      await _repository.review(item.questionId, quality);
      _items = _items.where((entry) => entry.questionId != item.questionId).toList();
      _stats = await _repository.stats();
    } on ApiException catch (error) {
      _errorMessage = error.message;
    } finally {
      _busy = false;
      notifyListeners();
    }
  }
}
