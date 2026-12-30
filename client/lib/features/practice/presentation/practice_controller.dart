import 'package:flutter/foundation.dart';

import '../../../core/network/api_exception.dart';
import '../data/practice_repository.dart';
import '../data/subject_repository.dart';
import '../domain/practice_models.dart';

class PracticeController extends ChangeNotifier {
  PracticeController(this._practiceRepository, this._subjectRepository);

  final PracticeRepository _practiceRepository;
  final SubjectRepository _subjectRepository;

  List<PracticeSubject> _subjects = const [];
  int? _subjectId;
  int _count = 5;
  Paper? _paper;
  bool _busy = false;
  String? _errorMessage;
  final Map<int, Set<String>> _selections = {};
  final Map<int, String> _textAnswers = {};
  final Map<int, GradeResult> _results = {};
  final Map<int, Duration> _durations = {};
  bool _submitted = false;
  DateTime? _questionStartedAt;
  int _currentIndex = 0;

  List<PracticeSubject> get subjects => _subjects;
  int? get subjectId => _subjectId;
  int get count => _count;
  Paper? get paper => _paper;
  bool get busy => _busy;
  String? get errorMessage => _errorMessage;
  bool get submitted => _submitted;
  Map<int, GradeResult> get results => _results;
  int get currentIndex => _currentIndex;

  PaperQuestion? get currentQuestion {
    final questions = _paper?.questions ?? const <PaperQuestion>[];
    if (questions.isEmpty) return null;
    final index = _currentIndex.clamp(0, questions.length - 1);
    return questions[index];
  }

  int get answeredCount {
    final questions = _paper?.questions ?? const <PaperQuestion>[];
    return questions.where((question) {
      if (question.isSingleChoice || question.isMultiChoice) {
        return (_selections[question.questionId] ?? const <String>{}).isNotEmpty;
      }
      return textAnswerOf(question.questionId).trim().isNotEmpty;
    }).length;
  }

  void goTo(int index) {
    final length = _paper?.questions.length ?? 0;
    if (length == 0) return;
    if (!_submitted) {
      _captureCurrentDuration();
    }
    _currentIndex = index.clamp(0, length - 1);
    _questionStartedAt = DateTime.now();
    notifyListeners();
  }

  void next() => goTo(_currentIndex + 1);

  void previous() => goTo(_currentIndex - 1);

  /// 清空当前试卷，回到组卷配置。
  void reset() {
    _paper = null;
    _submitted = false;
    _currentIndex = 0;
    _selections.clear();
    _textAnswers.clear();
    _results.clear();
    _durations.clear();
    _questionStartedAt = null;
    _errorMessage = null;
    notifyListeners();
  }

  int get correctCount => _results.values.where((result) => result.correct).length;

  Set<String> selectionOf(int questionId) => _selections[questionId] ?? <String>{};

  String textAnswerOf(int questionId) => _textAnswers[questionId] ?? '';

  Duration durationOf(int questionId) => _durations[questionId] ?? Duration.zero;

  void _captureCurrentDuration() {
    final question = currentQuestion;
    final started = _questionStartedAt;
    if (question == null || started == null) return;
    final elapsed = DateTime.now().difference(started);
    _durations.update(
      question.questionId,
      (value) => value + elapsed,
      ifAbsent: () => elapsed,
    );
    _questionStartedAt = DateTime.now();
  }

  Future<void> loadSubjects() async {
    _busy = true;
    _errorMessage = null;
    notifyListeners();
    try {
      _subjects = await _subjectRepository.list();
      _subjectId ??= _subjects.isEmpty ? null : _subjects.first.id;
    } on ApiException catch (error) {
      _errorMessage = error.message;
    } finally {
      _busy = false;
      notifyListeners();
    }
  }

  void selectSubject(int? id) {
    _subjectId = id;
    notifyListeners();
  }

  void setCount(int value) {
    _count = value;
    notifyListeners();
  }

  Future<void> generate() async {
    final subjectId = _subjectId;
    if (subjectId == null) {
      _errorMessage = '请先选择科目';
      notifyListeners();
      return;
    }
    _busy = true;
    _errorMessage = null;
    notifyListeners();
    try {
      _paper = await _practiceRepository.generatePaper(subjectId: subjectId, count: _count);
      _selections.clear();
      _textAnswers.clear();
      _results.clear();
      _durations.clear();
      _submitted = false;
      _currentIndex = 0;
      _questionStartedAt = DateTime.now();
    } on ApiException catch (error) {
      _errorMessage = error.message;
      _paper = null;
    } finally {
      _busy = false;
      notifyListeners();
    }
  }

  void toggleChoice(int questionId, String key, {required bool single}) {
    final selection = _selections.putIfAbsent(questionId, () => <String>{});
    if (single) {
      selection
        ..clear()
        ..add(key);
    } else if (!selection.remove(key)) {
      selection.add(key);
    }
    notifyListeners();
  }

  void setTextAnswer(int questionId, String value) {
    _textAnswers[questionId] = value;
  }

  Future<void> submit() async {
    final paper = _paper;
    if (paper == null) return;
    _busy = true;
    _errorMessage = null;
    notifyListeners();
    try {
      if (!_submitted) {
        _captureCurrentDuration();
      }
      for (final question in paper.questions) {
        final answers = question.isSingleChoice || question.isMultiChoice
            ? (_selections[question.questionId] ?? <String>{}).toList()
            : (textAnswerOf(question.questionId).split('\n').where((line) => line.trim().isNotEmpty))
                .map((line) => line.trim())
                .toList();
        _results[question.questionId] = await _practiceRepository.submitAnswer(
          questionId: question.questionId,
          answers: answers,
          durationMs: durationOf(question.questionId).inMilliseconds,
        );
      }
      _submitted = true;
      _questionStartedAt = null;
    } on ApiException catch (error) {
      _errorMessage = error.message;
    } finally {
      _busy = false;
      notifyListeners();
    }
  }
}
