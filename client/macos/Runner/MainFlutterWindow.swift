import Cocoa
import FlutterMacOS

class MainFlutterWindow: NSWindow {
  override func awakeFromNib() {
    let flutterViewController = FlutterViewController()
    self.contentViewController = flutterViewController

    // 桌面端默认以桌面尺寸居中打开，避免沿用 xib 里的 800x600 落入移动端布局。
    let defaultSize = NSSize(width: 1280, height: 820)
    if let visible = (self.screen ?? NSScreen.main)?.visibleFrame {
      let width = min(defaultSize.width, visible.width)
      let height = min(defaultSize.height, visible.height)
      let frame = NSRect(
        x: visible.midX - width / 2,
        y: visible.midY - height / 2,
        width: width,
        height: height
      )
      self.setFrame(frame, display: true)
    } else {
      self.setContentSize(defaultSize)
    }
    // 保证窗口不会缩到桌面断点（980）以下，macOS 上始终是桌面布局。
    self.contentMinSize = NSSize(width: 1000, height: 640)

    RegisterGeneratedPlugins(registry: flutterViewController)

    super.awakeFromNib()
  }
}
