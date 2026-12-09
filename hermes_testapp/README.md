# Hermes Demo

Hermes 的 Android 示例工程，直接依赖仓库内的 `:hermes` 模块，包含以下 4 个示例页面：

- **最简示例**：最小代码接入并支持发送实时弹幕与清屏
- **时间轴同步**：模拟视频进度条、播放/暂停、Seek 与倍速同步
- **弹幕设置与过滤**：透明度、字号缩放、滚速、显示区域、防重叠及按类型/彩色/去重过滤
- **自定义绘制样式**：实现 `HermesDrawingCacheFiller` 绘制圆角胶囊背景弹幕

## 构建

```powershell
cd hermes_testapp
.\gradlew.bat :app:assembleDebug
```

APK 输出到 `hermes_testapp/app/build/outputs/apk/debug/app-debug.apk`。
