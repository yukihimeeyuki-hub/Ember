import 'dart:convert';

import 'package:ember/core/network/api_client.dart';
import 'package:ember/core/theme/app_theme.dart';
import 'package:ember/features/practice/data/subject_repository.dart';
import 'package:ember/features/recitation/data/recitation_repository.dart';
import 'package:ember/features/recitation/presentation/recitation_controller.dart';
import 'package:ember/features/recitation/presentation/recitation_page.dart';
import 'package:flutter/material.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:http/http.dart' as http;
import 'package:http/testing.dart';
import 'package:provider/provider.dart';

Map<String, dynamic> _card({
  required int id,
  required String type,
  required String direction,
  required String front,
  required String back,
}) {
  return {
    'questionId': id,
    'questionType': type,
    'direction': direction,
    'front': front,
    'back': back,
    'language': 'en-US',
    'difficulty': 2,
    'subjectId': 1,
    'subjectName': '英语词汇',
    'state': 'NEW',
    'intervalDays': 0,
    'memoryStrength': 0.0,
    'reviewCount': 0,
  };
}

ApiClient _client({
  required List<Map<String, dynamic>> cards,
  required Map<String, dynamic> submitResult,
}) {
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
      } else if (path.endsWith('/api/client/recitation/today')) {
        body = {'code': 0, 'data': cards};
      } else {
        body = {'code': 0, 'data': submitResult};
      }
      return http.Response(
        jsonEncode(body),
        200,
        headers: {'content-type': 'application/json'},
      );
    }),
  );
}

Widget _app(RecitationController controller) {
  return MaterialApp(
    theme: AppTheme.light(),
    home: ChangeNotifierProvider<RecitationController>.value(
      value: controller,
      child: const Scaffold(body: RecitationPage()),
    ),
  );
}

RecitationController _controller(ApiClient client) {
  return RecitationController(
    RecitationRepository(client),
    SubjectRepository(client),
  );
}

void main() {
  void useDesktopView(WidgetTester tester) {
    tester.view.physicalSize = const Size(1400, 1100);
    tester.view.devicePixelRatio = 1.0;
    addTearDown(() {
      tester.view.resetPhysicalSize();
      tester.view.resetDevicePixelRatio();
    });
  }

  testWidgets('词汇卡片支持翻转、拼写判定并展示 SRS 更新', (tester) async {
    useDesktopView(tester);
    final client = _client(
      cards: [
        _card(
          id: 11,
          type: 'VOCAB',
          direction: 'FORWARD',
          front: '苹果',
          back: 'apple',
        ),
      ],
      submitResult: {
        'questionId': 11,
        'questionType': 'VOCAB',
        'correct': true,
        'score': 1.0,
        'judgedBy': 'AUTO',
        'feedback': '拼写完全正确',
        'expectedAnswer': 'apple',
        'missing': <String>[],
        'quality': 2,
        'state': 'LEARNING',
        'intervalDays': 1,
        'memoryStrength': 0.0476,
        'reviewCount': 1,
      },
    );
    final controller = _controller(client);
    await tester.pumpWidget(_app(controller));
    await tester.pumpAndSettle();

    expect(find.text('外语背诵'), findsOneWidget);
    expect(find.text('苹果'), findsOneWidget);
    expect(find.text('剩余 1 张'), findsOneWidget);

    await tester.tap(find.text('苹果'));
    await tester.pumpAndSettle();
    expect(find.text('apple'), findsOneWidget);
    expect(find.text('点击卡片返回提示面'), findsOneWidget);

    await tester.enterText(find.byType(TextField).first, 'apple');
    await tester.tap(find.text('检查拼写'));
    await tester.pumpAndSettle();

    expect(find.text('拼写正确'), findsOneWidget);
    expect(find.text('拼写完全正确'), findsOneWidget);
    expect(find.text('下次间隔 1 天'), findsOneWidget);
    expect(find.text('状态 学习中'), findsOneWidget);

    await tester.tap(find.text('下一张'));
    await tester.pumpAndSettle();
    expect(find.text('今日背诵已完成'), findsOneWidget);
  });

  testWidgets('翻译卡片提交后展示语义评分与遗漏要点', (tester) async {
    useDesktopView(tester);
    final client = _client(
      cards: [
        _card(
          id: 12,
          type: 'TRANSLATION',
          direction: 'FORWARD',
          front: '把 Hello 翻译成中文',
          back: '你好',
        ),
      ],
      submitResult: {
        'questionId': 12,
        'questionType': 'TRANSLATION',
        'correct': false,
        'score': 0.5,
        'judgedBy': 'SIMILARITY',
        'feedback': '与参考译文差异较大',
        'expectedAnswer': '你好',
        'missing': ['你好'],
        'quality': 1,
        'state': 'LEARNING',
        'intervalDays': 1,
        'memoryStrength': 0.0476,
        'reviewCount': 1,
      },
    );
    final controller = _controller(client);
    await tester.pumpWidget(_app(controller));
    await tester.pumpAndSettle();

    expect(find.text('翻译题'), findsOneWidget);
    expect(find.textContaining('正向'), findsOneWidget);
    expect(find.textContaining('Hello'), findsOneWidget);

    await tester.enterText(find.byType(TextField).first, 'Hello');
    await tester.tap(find.text('提交评分'));
    await tester.pumpAndSettle();

    expect(find.text('翻译需要加强'), findsOneWidget);
    expect(find.textContaining('本地相似度评分'), findsOneWidget);
    expect(find.textContaining('遗漏要点：你好'), findsOneWidget);
  });
}
