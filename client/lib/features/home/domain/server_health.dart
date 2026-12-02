class ServerHealth {
  const ServerHealth({
    required this.status,
    required this.application,
    required this.version,
    required this.env,
    required this.timestamp,
  });

  factory ServerHealth.fromJson(Map<String, dynamic> json) {
    return ServerHealth(
      status: json['status'] as String? ?? 'UNKNOWN',
      application: json['application'] as String? ?? '',
      version: json['version'] as String? ?? '',
      env: json['env'] as String? ?? '',
      timestamp:
          DateTime.tryParse(json['timestamp'] as String? ?? '') ??
          DateTime.now(),
    );
  }

  final String status;
  final String application;
  final String version;
  final String env;
  final DateTime timestamp;

  bool get isUp => status.toUpperCase() == 'UP';
}
