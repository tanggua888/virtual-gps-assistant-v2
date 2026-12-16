# 虚拟 GPS 助手 2.0（Android 测试项目）

## 功能
- 在线地图点击选点（OpenStreetMap）
- 手动输入经纬度
- 定点 GPS mock provider 更新
- 精度、速度、方向参数
- 模拟授权状态检查与运行错误提示
- GitHub Actions 自动构建 APK

## 构建
将本项目所有文件上传到 GitHub 仓库根目录（不是把外层文件夹整体再套一层）。
确认 `.github/workflows/build-apk.yml` 位于仓库根目录下。
进入 Actions，运行 `Build Virtual GPS APK`，下载 `virtual-gps-assistant-debug` artifact。

## 手机设置
1. 安装 APK。
2. 打开系统设置的开发者选项。
3. 在“选择模拟位置信息应用”中选择“虚拟 GPS 助手”。
4. 打开本应用，联网等待地图加载，点击地图选点。
5. 点击“应用坐标”，再点击“开始模拟”。

## 重要限制
- 本项目使用 Android 官方模拟位置测试接口，不隐藏 mock 标记，不修改或注入第三方应用。
- 微信、云闪付、高德等应用是否接受模拟位置由各自版本和服务端策略决定；本项目不绕过其风控或到场验证。
- 地图依赖网络及 OpenStreetMap/Leaflet 服务；地图无法加载时可手动输入经纬度。
- 本源码未在用户的 OPPO ColorOS 16 实机上验证。请先在测试设备上验证，勿用于真实签到、支付或考勤。
