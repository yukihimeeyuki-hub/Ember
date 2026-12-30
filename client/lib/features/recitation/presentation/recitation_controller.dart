import 'package:flutter/foundation.dart';

import '../../../core/network/api_exception.dart';
import '../../practice/data/subject_repository.dart';
import '../../practice/domain/practice_models.dart';
import '../data/recitation_repository.dart';
import '../domain/recitation_models.dart';

class RecitationController extends ChangeNotifier {
  RecitationController(this._repository, this._subjectRepository);

  final RecitationRepository _repository;
  final SubjectRepository _subjectRepository;

  List<RecitationCard> _cards = const [];
  List<PracticeSubject> _subjects = const [];
  int _index = 0;
  int? _subjectId;
  bool _busy = false;
  String? _errorMessage;
  RecitationResult? _result;
  DateTime? _startedAt;

  List<RecitationCard> get cards => _cards;
  List<PracticeSubject> get subjects => _subjects;
  int? get subjectId => _subjectId;
  bool get busy => _busy;
  String? get errorMessage => _errorMessage;
  RecitationResult? get result => _result;

  int get index => _index;

  int get remainingCount =>
      _index >= _cards.length ? 0 : _cards.length - _index;

  RecitationCard? get currentCard {
    if (_index >= _cards.length) return null;
    return _cards[_index];
  }

  Future<void> loadSubjects() async {
    try {
      _subjects = await _subjectRepository.list();
    } on ApiException {
      _subjects = const [];
    }
    notifyListeners();
  }

  Future<void> load() async {
    _busy = true;
    _errorMessage = null;
    notifyListeners();
    try {
      _cards = await _repository.today(subjectId: _subjectId);
      _index = 0;
      _result = null;
      _startedAt = DateTime.now();
    } on ApiException catch (error) {
      _errorMessage = error.message;
      _cards = const [];
      _index = 0;
      _result = null;
    } finally {
      _busy = false;
      notifyListeners();
    }
  }

  Future<void> selectSubject(int? id) async {
    _subjectId = id;
    await load();
  }

  Future<void> submit(String answer) async {
    final card = currentCard;
    if (card == null || _busy) return;
    _busy = true;
    _errorMessage = null;
    notifyListeners();
    try {
      final started = _startedAt ?? DateTime.now();
      _result = await _repository.submit(
        card.questionId,
        answer: answer.trim(),
        direction: card.direction,
        durationMs: DateTime.now().difference(started).inMilliseconds,
      );
    } on ApiException catch (error) {
      _errorMessage = error.message;
    } finally {
      _busy = false;
      notifyListeners();
    }
  }

  void advance() {
    if (_result == null) return;
    _result = null;
    _index++;
    _startedAt = DateTime.now();
    notifyListeners();
  }
}
