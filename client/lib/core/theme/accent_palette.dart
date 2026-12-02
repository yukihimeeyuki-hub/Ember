import 'package:flutter/material.dart';

/// 可选的个性化主题色。
enum AccentPalette {
  indigo('靛蓝', Color(0xFF6366F1), Color(0xFF8B5CF6), Color(0xFFFB923C)),
  ocean('海蓝', Color(0xFF0EA5E9), Color(0xFF22D3EE), Color(0xFFF472B6)),
  emerald('青绿', Color(0xFF10B981), Color(0xFF34D399), Color(0xFFF59E0B)),
  coral('珊瑚', Color(0xFFF97316), Color(0xFFFB7185), Color(0xFF8B5CF6)),
  rose('玫红', Color(0xFFF43F5E), Color(0xFFFB7185), Color(0xFF6366F1));

  const AccentPalette(this.label, this.primary, this.secondary, this.accent);

  final String label;
  final Color primary;
  final Color secondary;

  /// 强调色（用于次要徽标、进度、警示）。
  final Color accent;

  static AccentPalette fromName(String? name) {
    return AccentPalette.values.firstWhere(
      (palette) => palette.name == name,
      orElse: () => AccentPalette.indigo,
    );
  }
}
