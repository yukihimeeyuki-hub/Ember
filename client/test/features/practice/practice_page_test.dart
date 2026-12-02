import 'dart:convert';

import 'package:ember/core/network/api_client.dart';
import 'package:ember/core/theme/app_theme.dart';
import 'package:ember/features/practice/data/practice_repository.dart';
import 'package:ember/features/practice/data/subject_repository.dart';
import 'package:ember/features/practice/presentation/practice_controller.dart';
import 'package:ember/features/practice/presentation/practice_page.dart';
import 'package:flutter/material.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:http/http.dart' as http;
import 'package:http/testing.dart';
import 'package:provider/provider.dart';

const _paperJson = {
  'code': 0,
  'data': {
    'subjectId': 1,
    'categoryId': null,
    'requested': 1,
    'actual': 1,
    'questions': [
      {
        'questionId': 11,
        'subjectId': 1,
        'categoryId': null,
        'type': 'SINGLE',
        'stem': '<p>Which word means abundant?</p>',
        'difficulty': 2,
        'language': 'en-US',
        'options': [
          {'key': 'A', 'content': 'plentiful'},
          {'key': 'B', 'content': 'scarce'},
        ],
      },
    ],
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

Widget _app(PracticeController controller) {
  return MaterialApp(
    theme: AppTheme.light(),
    home: ChangeNotifierProvider<PracticeController>.value(
      value: controller,
      // 生产环境中 PracticePage 由 AppShell 的 Scaffold 承载
      child: const Scaffold(body: PracticePage()),
    ),
  );
}

PracticeController _controller() {
  return PracticeController(
    PracticeRepository(_client(_paperJson)),
    SubjectRepository(
      _client({
        'code': 0,
        'data': [
          {'id': 1, 'name': '英语词汇', 'language': 'en-US'},
        ],
      }),
    ),
  );
}

void main() {
  void useViewSize(WidgetTester tester, Size size) {
    tester.view.physicalSize = size;
    tester.view.devicePixelRatio = 1.0;
    addTearDown(() {
      tester.view.resetPhysicalSize();
      tester.view.resetDevicePixelRatio();
    });
  }

  testWidgets('桌面组卷后展示题干与选项', (tester) async {
    useViewSize(tester, const Size(1400, 1000));

    final controller = _controller();
    await tester.pumpWidget(_app(controller));
    await tester.pumpAndSettle();

    expect(find.text('开始练习'), findsOneWidget);

    await tester.tap(find.text('开始练习'));
    await tester.pumpAndSettle();

    expect(controller.errorMessage, isNull);
    expect(controller.paper, isNotNull);
    expect(find.text('本次练习'), findsOneWidget);
    expect(find.textContaining('abundant', findRichText: true), findsOneWidget);
    expect(find.text('plentiful'), findsOneWidget);
  });

  testWidgets('移动端单题视图可切换选项', (tester) async {
    useViewSize(tester, const Size(420, 900));

    final controller = _controller();
    await tester.pumpWidget(_app(controller));
    await tester.pumpAndSettle();

    await tester.tap(find.text('开始练习'));
    await tester.pumpAndSettle();

    expect(find.text('第 1 / 1 题'), findsOneWidget);

    await tester.tap(find.text('plentiful'));
    await tester.pumpAndSettle();

    expect(controller.selectionOf(11), {'A'});
  });
}
