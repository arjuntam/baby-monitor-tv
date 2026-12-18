# 宝宝守护 · Android TV 正式版

[下载 2.1.0 安装包](https://github.com/arjuntam/baby-monitor-tv/releases/download/v2.1.0/baby-monitor-tv-2.1.0.apk) · [文件校验值](SHA256SUMS) · [安装与权限说明](../docs/setup.md) · [让 AI 带你配置](../prompts/README.md)

- 包名 `io.github.arjuntam.babymonitor`，版本号 5，Android 12 / API 31 起。自签名社区正式版，未在各类电视上完成实机测试。
- 从同签名的 2.0.1-beta1 或 2.1.0-beta1 可直接覆盖升级。全屏控制栏可以转到小窗，时长可选 30 秒或常驻。只填兼容的 H.264 流名就能先试低清，4K 可后加。保留原版预设流名。
- APK 内没有摄像头、米家授权或 go2rtc 服务。电视连接的是你自己的 go2rtc。通过全屏控制栏切换小窗，无需 Key Mapper。内置改键默认关闭。
- 只从本仓库获取应用。签名不同的自编译包无法直接覆盖，请先保留设置，不要清空应用数据来排错。PiPup 等同端口服务请勿同时运行。
- 家庭环境已验证哭声联动和床内持续活动提醒。社区版 2.1 在 Android TV 12 模拟器上验证了全屏、小窗、断流提醒和恢复。请按自己的电视、摄像头和机位分别验收。

## 可选校验

从 [发布页](https://github.com/arjuntam/baby-monitor-tv/releases/tag/v2.1.0) 下载 APK 和 SHA256SUMS 放在同一目录，在该目录运行 `shasum -a 256 -c SHA256SUMS`，或在 Windows 上用 `Get-FileHash .\baby-monitor-tv-2.1.0.apk -Algorithm SHA256` 对照文件。已安装 Android Build Tools 的用户还可以运行下列命令。

```sh
apksigner verify --print-certs baby-monitor-tv-2.1.0.apk
```

社区版签名证书 SHA-256 为 `05ee6a44f56d514deed92cf9d85d2c2bb4bdcf0f313f22de970dd15370092c0d`。这是公钥证书指纹，区别于每个版本的文件校验值。本地执行 build.py 使用单独生成的调试密钥，签名会不同。
