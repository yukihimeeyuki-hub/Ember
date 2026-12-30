import 'dart:convert';

import 'package:ember/core/network/api_client.dart';
import 'package:ember/core/storage/offline_cache.dart';
import 'package:ember/core/theme/app_theme.dart';
import 'package:ember/features/report/data/report_repository.dart';
import 'package:ember/features/report/presentation/report_controller.dart';
import 'package:ember/features/report/presentation/report_page.dart';
import 'package:flutter/material.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:http/http.dart' as http;
import 'package:http/testing.dart';
import 'package:provider/provider.dart';
import 'package:shared_preferences/shared_preferences.dart';

const _reportJson = {
  'code': 0,
  'data': {
    'summary': {
      'totalAnswers': 40,
      'correctAnswers': 30,
      'accuracy': 0.75,
      'studyDays': 5,
      'currentStreakDays': 3,
      'totalDurationMs': 240000,
      'averageDurationMs': 6000,
      'todayAnswers': 8,
    },
    'daily': [
      {'date': '2026-12-29', 'answers': 4, 'correct': 3, 'accuracy': 0.75, 'durationMs': 20000},
      {'date': '2026-12-30', 'answers': 8, 'correct': 6, 'accuracy': 0.75, 'durationMs': 40000},
    ],
    'subjects': [
      {'subjectId': 1, 'subjectName': '英语词汇', 'answers': 25, 'correct': 20, 'accuracy': 0.8},
      {'subjectId': 2, 'subjectName': '高等数学', 'answers': 15, 'correct': 10, 'accuracy': 0.6667},
    ],
    'types': [
      {'type': 'VOCAB', 'answers': 20, 'correct': 17, 'accuracy': 0.85},
      {'type': 'TRANSLATION', 'answers': 5, 'correct': 3, 'accuracy': 0.6},
    ],
    'weakQuestions': [
      {
        'questionId': 9,
        'stem': '把 Hello 翻译成中文',
        'type': 'TRANSLATION',
        'subjectName': '英语词汇',
        'wrongCount': 3,
        'lastWrongAt': '2026-12-30T10:00:00Z',
      },
    ],
    'review': {
      'total': 12,
      'dueCount': 4,
      'newCount': 2,
      'learningCount': 5,
      'matureCount': 3,
      'criticalCount': 2,
    },
    'generatedAt': '2026-12-30T10:00:00Z',
  },
};

ApiClient _client(Object payload) {
  return ApiClient(
    baseUrl: 'http://localhost:8080',
    httpClient: MockClient((request) async {
      return http.Response(
        jsonEncode(payload),
        200,
        headers: {'content-type': 'application/json'},
      );
    }),
  );
}

Widget _app(ReportController controller) {
  return MaterialApp(
    theme: AppTheme.light(),
    home: ChangeNotifierProvider<ReportController>.value(
      value: controller,
      child: const Scaffold(body: ReportPage()),
    ),
  );
}

void main() {
  TestWidgetsFlutterBinding.ensureInitialized();

  testWidgets('学习报告展示汇总、趋势、科目与薄弱题目', (tester) async {
    tester.view.physicalSize = const Size(1400, 1200);
    tester.view.devicePixelRatio = 1.0;
    addTearDown(() {
      tester.view.resetPhysicalSize();
      tester.view.resetDevicePixelRatio();
    });
    final controller = ReportController(ReportRepository(_client(_reportJson)));
    await tester.pumpWidget(_app(controller));
    await tester.pumpAndSettle();

    expect(find.text('学习报告'), findsOneWidget);
    expect(find.text('8'), findsWidgets);
    expect(find.text('连续学习'), findsOneWidget);
    expect(find.text('3 天'), findsOneWidget);
    expect(find.text('75%'), findsOneWidget);
    expect(find.text('近 2 天学习趋势'), findsOneWidget);
    expect(find.text('科目正确率'), findsOneWidget);
    expect(find.text('英语词汇'), findsWidgets);
    expect(find.textContaining('20/25'), findsOneWidget);
    expect(find.text('题型分布'), findsOneWidget);
    expect(find.text('词汇题'), findsOneWidget);
    expect(find.text('复习计划概况'), findsOneWidget);
    expect(find.text('薄弱题目'), findsOneWidget);
    expect(find.text('把 Hello 翻译成中文'), findsOneWidget);
    expect(find.text('错 3 次'), findsOneWidget);
    expect(find.text('离线缓存'), findsNothing);
  });

  testWidgets('学习报告在窄屏下可正常渲染', (tester) async {
    tester.view.physicalSize = const Size(420, 1400);
    tester.view.devicePixelRatio = 1.0;
    addTearDown(() {
      tester.view.resetPhysicalSize();
      tester.view.resetDevicePixelRatio();
    });
    final controller = ReportController(ReportRepository(_client(_reportJson)));
    await tester.pumpWidget(_app(controller));
    await tester.pumpAndSettle();

    expect(find.text('学习报告'), findsWidgets);
    expect(find.text('科目正确率'), findsOneWidget);
  });

  test('网络异常时学习报告回退到离线缓存', () async {
    SharedPreferences.setMockInitialValues({});
    final preferences = await SharedPreferences.getInstance();
    final cache = OfflineCache(preferences);

    final online = ReportRepository(_client(_reportJson), cache: cache);
    final first = await online.overview();
    expect(first.fromCache, isFalse);
    expect(first.summary.totalAnswers, 40);

    final offlineClient = ApiClient(
      baseUrl: 'http://localhost:8080',
      httpClient: MockClient((request) async {
        throw Exception('network unreachable');
      }),
    );
    final offline = ReportRepository(offlineClient, cache: cache);
    final cached = await offline.overview();
    expect(cached.fromCache, isTrue);
    expect(cached.summary.totalAnswers, 40);
    expect(cached.subjects.first.subjectName, '英语词汇');
  });
}
