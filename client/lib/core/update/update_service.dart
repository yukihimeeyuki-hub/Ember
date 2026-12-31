import 'dart:async';
import 'dart:convert';
import 'dart:io';

import 'package:flutter/foundation.dart';
import 'package:http/http.dart' as http;
import 'package:path_provider/path_provider.dart';

import '../config/update_config.dart';

class UpdateInfo {
  const UpdateInfo({
    required this.version,
    required this.downloadUrl,
    this.notes = '',
  });

  final String version;
  final String downloadUrl;
  final String notes;
}

enum UpdateCheckStatus { upToDate, available, failed }

class UpdateCheckResult {
  const UpdateCheckResult(this.status, {this.info, this.message});

  final UpdateCheckStatus status;
  final UpdateInfo? info;
  final String? message;

  bool get hasUpdate => status == UpdateCheckStatus.available && info != null;
}

/// 跨平台桌面端自动更新：拉取 JSON 清单 → 比较版本 → 下载安装包 → 调起安装。
/// 不依赖 Sparkle/WinSparkle，macOS / Windows / Linux 走同一套逻辑。
class UpdateService {
  const UpdateService._();

  static Future<UpdateCheckResult> checkForUpdate() async {
    final url = UpdateConfig.manifestUrl;
    if (url.isEmpty) {
      return const UpdateCheckResult(UpdateCheckStatus.failed, message: '未配置更新源');
    }
    try {
      final response = await http
          .get(Uri.parse(url))
          .timeout(const Duration(seconds: 8));
      if (response.statusCode != 200) {
        return UpdateCheckResult(
          UpdateCheckStatus.failed,
          message: '更新检查失败（HTTP ${response.statusCode}）',
        );
      }
      final decoded = jsonDecode(utf8.decode(response.bodyBytes));
      if (decoded is! Map<String, dynamic>) {
        return const UpdateCheckResult(UpdateCheckStatus.failed, message: '更新清单格式不正确');
      }
      // 服务端 `/api/client/app/update` 统一返回 {code, message, data}；
      // 也兼容直接返回清单的静态 JSON 文件。
      var manifest = decoded;
      final data = decoded['data'];
      if (data is Map<String, dynamic>) {
        final code = decoded['code'];
        if (code is num && code != 0) {
          return UpdateCheckResult(
            UpdateCheckStatus.failed,
            message: (decoded['message'] ?? '更新检查失败').toString(),
          );
        }
        manifest = data;
      }
      final version = (manifest['version'] ?? '').toString().trim();
      if (version.isEmpty || compareVersions(version, UpdateConfig.currentVersion) <= 0) {
        return const UpdateCheckResult(UpdateCheckStatus.upToDate);
      }
      final downloadUrl = _resolveDownloadUrl(manifest);
      if (downloadUrl.isEmpty) {
        return const UpdateCheckResult(UpdateCheckStatus.failed, message: '更新清单缺少下载地址');
      }
      return UpdateCheckResult(
        UpdateCheckStatus.available,
        info: UpdateInfo(
          version: version,
          downloadUrl: downloadUrl,
          notes: (manifest['notes'] ?? '').toString(),
        ),
      );
    } on TimeoutException {
      return const UpdateCheckResult(UpdateCheckStatus.failed, message: '检查更新超时');
    } catch (_) {
      return const UpdateCheckResult(UpdateCheckStatus.failed, message: '无法连接更新服务');
    }
  }

  static String _resolveDownloadUrl(Map<String, dynamic> manifest) {
    final urls = manifest['urls'];
    String? platformUrl;
    if (urls is Map) {
      final key = switch (defaultTargetPlatform) {
        TargetPlatform.macOS => 'macos',
        TargetPlatform.windows => 'windows',
        TargetPlatform.linux => 'linux',
        _ => null,
      };
      if (key != null) platformUrl = urls[key]?.toString();
    }
    if (platformUrl != null && platformUrl.trim().isNotEmpty) return platformUrl.trim();
    return (manifest['url'] ?? '').toString().trim();
  }

  /// 比较两个语义化版本号（忽略 `+build` 与 `-pre` 后缀），a > b 返回正数。
  static int compareVersions(String a, String b) {
    List<int> parse(String v) {
      final core = v.split('+').first.split('-').first.trim();
      return core.split('.').map((part) => int.tryParse(part) ?? 0).toList();
    }

    final pa = parse(a);
    final pb = parse(b);
    final length = pa.length > pb.length ? pa.length : pb.length;
    for (var i = 0; i < length; i++) {
      final x = i < pa.length ? pa[i] : 0;
      final y = i < pb.length ? pb[i] : 0;
      if (x != y) return x - y;
    }
    return 0;
  }

  /// 下载安装包到临时目录，返回本地文件。
  static Future<File> download(
    UpdateInfo info, {
    void Function(double progress)? onProgress,
  }) async {
    final uri = Uri.parse(info.downloadUrl);
    final name = uri.pathSegments.isNotEmpty && uri.pathSegments.last.isNotEmpty
        ? uri.pathSegments.last
        : 'ember-update';
    final dir = Directory('${(await getTemporaryDirectory()).path}/ember_update');
    await dir.create(recursive: true);
    final file = File('${dir.path}/$name');
    final client = http.Client();
    try {
      final request = http.Request('GET', uri);
      final response = await client.send(request).timeout(const Duration(seconds: 30));
      if (response.statusCode != 200) {
        throw Exception('下载失败（HTTP ${response.statusCode}）');
      }
      final total = response.contentLength ?? 0;
      final sink = file.openWrite();
      var received = 0;
      await for (final chunk in response.stream) {
        sink.add(chunk);
        received += chunk.length;
        if (total > 0) onProgress?.call(received / total);
      }
      await sink.flush();
      await sink.close();
      onProgress?.call(1);
      return file;
    } finally {
      client.close();
    }
  }

  static const Set<String> _installerSuffixes = {
    '.dmg',
    '.pkg',
    '.zip',
    '.exe',
    '.msi',
    '.appimage',
    '.deb',
    '.rpm',
  };

  /// 调起安装：能识别的安装包直接打开/运行，否则退回浏览器打开发布地址。
  static Future<void> install(File file, UpdateInfo info) async {
    final path = file.path;
    final lower = path.toLowerCase();
    final isInstaller = _installerSuffixes.any(lower.endsWith);
    if (!isInstaller) {
      await openUrl(info.downloadUrl);
      return;
    }
    if (Platform.isMacOS) {
      await Process.start('open', [path], mode: ProcessStartMode.detached);
    } else if (Platform.isWindows) {
      if (lower.endsWith('.msi')) {
        await Process.start('msiexec', ['/i', path], mode: ProcessStartMode.detached);
      } else {
        await Process.start(path, const [], mode: ProcessStartMode.detached);
      }
    } else if (Platform.isLinux) {
      if (lower.endsWith('.appimage')) {
        await Process.run('chmod', ['+x', path]);
        await Process.start(path, const [], mode: ProcessStartMode.detached);
      } else {
        await Process.start('xdg-open', [file.parent.path], mode: ProcessStartMode.detached);
      }
    }
  }

  static Future<void> openUrl(String url) async {
    if (Platform.isMacOS) {
      await Process.start('open', [url], mode: ProcessStartMode.detached);
    } else if (Platform.isWindows) {
      await Process.start('cmd', ['/c', 'start', '', url], mode: ProcessStartMode.detached);
    } else if (Platform.isLinux) {
      await Process.start('xdg-open', [url], mode: ProcessStartMode.detached);
    }
  }
}
