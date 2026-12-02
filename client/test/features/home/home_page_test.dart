import 'dart:convert';

import 'package:ember/core/network/api_client.dart';
import 'package:ember/core/network/api_exception.dart';
import 'package:ember/core/theme/app_theme.dart';
import 'package:ember/features/auth/data/auth_repository.dart';
import 'package:ember/features/auth/presentation/auth_controller.dart';
import 'package:ember/features/home/data/health_repository.dart';
import 'package:ember/features/home/domain/server_health.dart';
import 'package:ember/features/home/presentation/home_page.dart';
import 'package:ember/features/review/data/review_repository.dart';
import 'package:ember/features/review/presentation/review_controller.dart';
import 'package:flutter/material.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:http/http.dart' as http;
import 'package:http/testing.dart';
import 'package:provider/provider.dart';
import 'package:shared_preferences/shared_preferences.dart';

class _FakeHealthRepository implements HealthRepository {
  _FakeHealthRepository(this._handler);

  final Future<ServerHealth> Function() _handler;

  @override
  Future<ServerHealth> fetchHealth() => _handler();
}

ServerHealth _health() => ServerHealth(
      status: 'UP',
      application: 'ember_server',
      version: '0.0.1-SNAPSHOT',
      env: 'dev',
      timestamp: DateTime.utc(2026, 1, 1),
    );

/// 复习接口返回空数据，避免测试中发起真实网络请求。
ApiClient _offlineReviewClient() {
  return ApiClient(
    baseUrl: 'http://localhost:8080',
    httpClient: MockClient((request) async {
      final body = request.url.path.endsWith('/stats')
          ? {
              'code': 0,
              'data': {
                'total': 0,
                'dueCount': 0,
                'newCount': 0,
                'learningCount': 0,
                'matureCount': 0,
                'criticalCount': 0,
              },
            }
          : {'code': 0, 'data': <dynamic>[]};
      return http.Response(
        jsonEncode(body),
        200,
        headers: {'content-type': 'application/json'},
      );
    }),
  );
}

Future<Widget> _app(HealthRepository healthRepository) async {
  SharedPreferences.setMockInitialValues({});
  final preferences = await SharedPreferences.getInstance();
  final auth = AuthController(
    AuthRepository(ApiClient(baseUrl: 'http://localhost:8080')),
    preferences,
  );
  final review = ReviewController(ReviewRepository(_offlineReviewClient()));
  return MaterialApp(
    theme: AppTheme.light(),
    home: MultiProvider(
      providers: [
        Provider<HealthRepository>.value(value: healthRepository),
        ChangeNotifierProvider<AuthController>.value(value: auth),
        ChangeNotifierProvider<ReviewController>.value(value: review),
      ],
      child: const HomePage(),
    ),
  );
}

void main() {
  Future<void> pumpApp(WidgetTester tester, Widget app) async {
    await tester.binding.setSurfaceSize(const Size(1200, 1800));
    addTearDown(() => tester.binding.setSurfaceSize(null));
    await tester.pumpWidget(app);
  }

  testWidgets('加载成功后展示服务端信息', (tester) async {
    await pumpApp(tester, await _app(_FakeHealthRepository(() async => _health())));

    await tester.pumpAndSettle();

    expect(find.text('服务已连接'), findsOneWidget);
    expect(find.textContaining('ember_server'), findsOneWidget);
    expect(find.textContaining('dev'), findsOneWidget);
  });

  testWidgets('请求失败时展示错误并允许重试', (tester) async {
    var attempts = 0;
    await pumpApp(
      tester,
      await _app(
        _FakeHealthRepository(() async {
          attempts++;
          if (attempts == 1) {
            throw ApiException(message: '网络异常：拒绝连接');
          }
          return _health();
        }),
      ),
    );

    await tester.pumpAndSettle();

    expect(find.text('无法连接服务端'), findsOneWidget);

    await tester.tap(find.text('重试'));
    await tester.pumpAndSettle();

    expect(find.text('服务已连接'), findsOneWidget);
    expect(attempts, 2);
  });
}
