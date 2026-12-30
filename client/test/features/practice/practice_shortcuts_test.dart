import 'dart:convert';

import 'package:ember/core/network/api_client.dart';
import 'package:ember/core/theme/app_theme.dart';
import 'package:ember/features/practice/data/practice_repository.dart';
import 'package:ember/features/practice/data/subject_repository.dart';
import 'package:ember/features/practice/presentation/practice_controller.dart';
import 'package:ember/features/practice/presentation/practice_page.dart';
import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:http/http.dart' as http;
import 'package:http/testing.dart';
import 'package:provider/provider.dart';

const _paperJson = {
  'code': 0,
  'data': {
    'subjectId': 1,
    'categoryId': null,
    'requested': 2,
    'actual': 2,
    'questions': [
      {
        'questionId': 11,
        'subjectId': 1,
        'categoryId': null,
        'type': 'SINGLE',
        'stem': '<p>第一题</p>',
        'difficulty': 2,
        'language': 'zh-CN',
        'options': [
          {'key': 'A', 'content': '选项甲'},
          {'key': 'B', 'content': '选项乙'},
        ],
      },
      {
        'questionId': 12,
        'subjectId': 1,
        'categoryId': null,
        'type': 'SINGLE',
        'stem': '<p>第二题</p>',
        'difficulty': 2,
        'language': 'zh-CN',
        'options': [
          {'key': 'A', 'content': '选项丙'},
          {'key': 'B', 'content': '选项丁'},
        ],
      },
    ],
  },
};

ApiClient _client() {
  return ApiClient(
    baseUrl: 'http://localhost:8080',
    httpClient: MockClient((request) async {
      final path = request.url.path;
      final Object body;
      if (path.endsWith('/api/client/subjects')) {
        body = {
          'code': 0,
          'data': [
            {'id': 1, 'name': '英语词汇'},
          ],
        };
      } else if (path.endsWith('/api/client/papers/generate')) {
        body = _paperJson;
      } else {
        final questionId = path.contains('11') ? 11 : 12;
        body = {
          'code': 0,
          'data': {
            'questionId': questionId,
            'correct': true,
            'score': 1.0,
            'judgedBy': 'AUTO',
            'expectedAnswer': 'A',
            'matched': ['A'],
            'missed': <String>[],
            'note': null,
          },
        };
      }
      return http.Response(
        jsonEncode(body),
        200,
        headers: {'content-type': 'application/json'},
      );
    }),
  );
}

void main() {
  testWidgets('桌面端支持方向键切题与 Enter 提交选择题', (tester) async {
    tester.view.physicalSize = const Size(1400, 1000);
    tester.view.devicePixelRatio = 1.0;
    addTearDown(() {
      tester.view.resetPhysicalSize();
      tester.view.resetDevicePixelRatio();
    });
    final client = _client();
    final controller = PracticeController(
      PracticeRepository(client),
      SubjectRepository(client),
    );
    await tester.pumpWidget(
      MaterialApp(
        theme: AppTheme.light(),
        home: ChangeNotifierProvider<PracticeController>.value(
          value: controller,
          child: const Scaffold(body: PracticePage()),
        ),
      ),
    );
    await tester.pumpAndSettle();

    await tester.tap(find.text('开始练习'));
    await tester.pumpAndSettle();
    expect(controller.currentIndex, 0);

    await tester.sendKeyEvent(LogicalKeyboardKey.arrowRight);
    await tester.pumpAndSettle();
    expect(controller.currentIndex, 1);

    await tester.sendKeyEvent(LogicalKeyboardKey.arrowLeft);
    await tester.pumpAndSettle();
    expect(controller.currentIndex, 0);

    await tester.tap(find.text('选项甲'));
    await tester.pumpAndSettle();
    expect(controller.selectionOf(11), {'A'});

    await tester.sendKeyEvent(LogicalKeyboardKey.enter);
    await tester.pumpAndSettle();
    expect(controller.submitted, isTrue);
    expect(controller.results[11]?.correct, isTrue);
  });
}
