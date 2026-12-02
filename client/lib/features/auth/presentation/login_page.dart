import 'package:flutter/material.dart';
import 'package:go_router/go_router.dart';
import 'package:provider/provider.dart';

import '../../../core/router/app_router.dart';
import '../../../core/theme/app_tokens.dart';
import '../presentation/auth_controller.dart';

class LoginPage extends StatefulWidget {
  const LoginPage({super.key});

  @override
  State<LoginPage> createState() => _LoginPageState();
}

class _LoginPageState extends State<LoginPage> {
  final _formKey = GlobalKey<FormState>();
  final _usernameController = TextEditingController();
  final _passwordController = TextEditingController();
  final _nicknameController = TextEditingController();

  bool _registering = false;
  bool _obscure = true;

  @override
  void dispose() {
    _usernameController.dispose();
    _passwordController.dispose();
    _nicknameController.dispose();
    super.dispose();
  }

  Future<void> _submit() async {
    if (!(_formKey.currentState?.validate() ?? false)) return;
    final controller = context.read<AuthController>();
    final ok = _registering
        ? await controller.register(
            _usernameController.text,
            _passwordController.text,
            _nicknameController.text,
          )
        : await controller.login(_usernameController.text, _passwordController.text);
    if (!mounted) return;
    if (ok) {
      if (context.canPop()) {
        context.pop(true);
      } else {
        context.go(AppRouter.home);
      }
      return;
    }
    if (controller.errorMessage != null) {
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(content: Text(controller.errorMessage!)),
      );
    }
  }

  @override
  Widget build(BuildContext context) {
    final controller = context.watch<AuthController>();
    final isWide = MediaQuery.sizeOf(context).width >= 900;
    return Scaffold(
      body: isWide
          ? Row(
              children: [
                const Expanded(flex: 5, child: _BrandPanel()),
                Expanded(
                  flex: 4,
                  child: Center(
                    child: SingleChildScrollView(
                      padding: const EdgeInsets.all(32),
                      child: ConstrainedBox(
                        constraints: const BoxConstraints(maxWidth: 400),
                        child: _buildForm(context, controller),
                      ),
                    ),
                  ),
                ),
              ],
            )
          : SafeArea(
              child: SingleChildScrollView(
                child: Column(
                  children: [
                    _BrandPanel(compact: true),
                    Padding(
                      padding: const EdgeInsets.fromLTRB(20, 20, 20, 28),
                      child: _buildForm(context, controller),
                    ),
                  ],
                ),
              ),
            ),
    );
  }

  Widget _buildForm(BuildContext context, AuthController controller) {
    final theme = Theme.of(context);
    final tokens = context.tokens;
    return Form(
      key: _formKey,
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.stretch,
        children: [
          if (context.canPop())
            Align(
              alignment: Alignment.centerLeft,
              child: IconButton(
                onPressed: () => context.pop(),
                icon: const Icon(Icons.arrow_back),
              ),
            ),
          Text(
            _registering ? '创建账号' : '欢迎回来',
            style: theme.textTheme.headlineMedium,
          ),
          const SizedBox(height: 6),
          Text(
            _registering ? '注册学生账号，学习进度云端同步' : '登录后继续你的学习与复习计划',
            style: theme.textTheme.bodyMedium?.copyWith(
              color: theme.colorScheme.onSurfaceVariant,
            ),
          ),
          const SizedBox(height: 26),
          TextFormField(
            controller: _usernameController,
            decoration: const InputDecoration(
              labelText: '用户名',
              prefixIcon: Icon(Icons.person_outline),
            ),
            autofillHints: const [AutofillHints.username],
            validator: (value) {
              final text = value?.trim() ?? '';
              if (text.isEmpty) return '请输入用户名';
              if (_registering && !RegExp(r'^[a-zA-Z0-9_-]{3,32}$').hasMatch(text)) {
                return '用户名需为 3-32 位字母、数字、下划线或连字符';
              }
              return null;
            },
          ),
          const SizedBox(height: 14),
          TextFormField(
            controller: _passwordController,
            obscureText: _obscure,
            decoration: InputDecoration(
              labelText: '密码',
              prefixIcon: const Icon(Icons.lock_outline),
              suffixIcon: IconButton(
                icon: Icon(_obscure ? Icons.visibility_off : Icons.visibility),
                onPressed: () => setState(() => _obscure = !_obscure),
              ),
            ),
            autofillHints: const [AutofillHints.password],
            validator: (value) {
              final text = value ?? '';
              if (text.isEmpty) return '请输入密码';
              if (_registering && text.length < 8) return '注册密码至少 8 位';
              return null;
            },
          ),
          if (_registering) ...[
            const SizedBox(height: 14),
            TextFormField(
              controller: _nicknameController,
              decoration: const InputDecoration(
                labelText: '昵称（可选）',
                prefixIcon: Icon(Icons.badge_outlined),
              ),
            ),
          ],
          const SizedBox(height: 24),
          FilledButton(
            onPressed: controller.busy ? null : _submit,
            child: controller.busy
                ? const SizedBox(
                    height: 20,
                    width: 20,
                    child: CircularProgressIndicator(strokeWidth: 2, color: Colors.white),
                  )
                : Text(_registering ? '注册并登录' : '登录'),
          ),
          const SizedBox(height: 6),
          TextButton(
            onPressed: controller.busy
                ? null
                : () => setState(() => _registering = !_registering),
            child: Text(_registering ? '已有账号？去登录' : '没有账号？立即注册'),
          ),
          const SizedBox(height: 10),
          Container(
            padding: const EdgeInsets.all(12),
            decoration: BoxDecoration(
              color: tokens.surfaceSunken,
              borderRadius: BorderRadius.circular(tokens.radiusMd),
            ),
            child: Row(
              children: [
                Icon(
                  Icons.info_outline,
                  size: 16,
                  color: theme.colorScheme.onSurfaceVariant,
                ),
                const SizedBox(width: 8),
                Expanded(
                  child: Text(
                    '学生账号与后台管理账号相互独立，请勿使用管理员密码登录',
                    style: theme.textTheme.bodySmall?.copyWith(
                      color: theme.colorScheme.onSurfaceVariant,
                    ),
                  ),
                ),
              ],
            ),
          ),
        ],
      ),
    );
  }
}

class _BrandPanel extends StatelessWidget {
  const _BrandPanel({this.compact = false});

  final bool compact;

  @override
  Widget build(BuildContext context) {
    final tokens = context.tokens;
    final theme = Theme.of(context);
    return Container(
      decoration: BoxDecoration(gradient: tokens.heroLinear),
      padding: EdgeInsets.all(compact ? 26 : 44),
      child: Stack(
        children: [
          Positioned(
            right: -50,
            top: -40,
            child: _Bubble(size: compact ? 130 : 220, opacity: 0.14),
          ),
          Positioned(
            left: -30,
            bottom: -60,
            child: _Bubble(size: compact ? 100 : 180, opacity: 0.1),
          ),
          Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            mainAxisAlignment:
                compact ? MainAxisAlignment.start : MainAxisAlignment.center,
            children: [
              Row(
                children: [
                  Container(
                    width: compact ? 42 : 52,
                    height: compact ? 42 : 52,
                    decoration: BoxDecoration(
                      color: Colors.white,
                      borderRadius: BorderRadius.circular(compact ? 13 : 16),
                    ),
                    alignment: Alignment.center,
                    child: Text(
                      'E',
                      style: TextStyle(
                        fontSize: compact ? 21 : 26,
                        fontWeight: FontWeight.w800,
                        color: tokens.brandGradient.first,
                      ),
                    ),
                  ),
                  const SizedBox(width: 12),
                  Text(
                    '智学刷题',
                    style: theme.textTheme.titleLarge?.copyWith(
                      color: Colors.white,
                      fontWeight: FontWeight.w700,
                    ),
                  ),
                ],
              ),
              SizedBox(height: compact ? 14 : 34),
              Text(
                compact ? '让每一次练习都更有效' : '灵活题型 · 智能判题\n把刷题变成记忆管理',
                style: (compact ? theme.textTheme.titleMedium : theme.textTheme.headlineMedium)
                    ?.copyWith(color: Colors.white, height: 1.35),
              ),
              if (!compact) ...[
                const SizedBox(height: 14),
                Text(
                  '基于改进版 SM-2 记忆曲线安排复习，\n客观题即时判分，翻译题语义评分。',
                  style: theme.textTheme.bodyMedium?.copyWith(
                    color: Colors.white.withValues(alpha: 0.9),
                    height: 1.7,
                  ),
                ),
                const SizedBox(height: 30),
                Wrap(
                  spacing: 10,
                  runSpacing: 10,
                  children: const [
                    _FeaturePill(icon: Icons.bolt, label: '即时判分'),
                    _FeaturePill(icon: Icons.trending_up, label: '记忆曲线'),
                    _FeaturePill(icon: Icons.devices, label: '多端同步'),
                  ],
                ),
              ],
            ],
          ),
        ],
      ),
    );
  }
}

class _Bubble extends StatelessWidget {
  const _Bubble({required this.size, required this.opacity});

  final double size;
  final double opacity;

  @override
  Widget build(BuildContext context) {
    return Container(
      width: size,
      height: size,
      decoration: BoxDecoration(
        shape: BoxShape.circle,
        color: Colors.white.withValues(alpha: opacity),
      ),
    );
  }
}

class _FeaturePill extends StatelessWidget {
  const _FeaturePill({required this.icon, required this.label});

  final IconData icon;
  final String label;

  @override
  Widget build(BuildContext context) {
    return Container(
      padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 7),
      decoration: BoxDecoration(
        color: Colors.white.withValues(alpha: 0.18),
        borderRadius: BorderRadius.circular(999),
      ),
      child: Row(
        mainAxisSize: MainAxisSize.min,
        children: [
          Icon(icon, size: 15, color: Colors.white),
          const SizedBox(width: 6),
          Text(label, style: const TextStyle(color: Colors.white, fontSize: 12.5)),
        ],
      ),
    );
  }
}
