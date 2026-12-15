# 搭建与排错

## 1 · 准备视频源

前提是电视可以访问你自己的 [go2rtc](https://github.com/AlexxIT/go2rtc) HTTP 接口。服务器可以独立运行，也可以使用 HA 的 go2rtc 加载项。需要转码时确认服务器有 [FFmpeg](https://github.com/AlexxIT/go2rtc/blob/v1.10.0/internal/ffmpeg/README.md)。只在受信任的局域网使用，先读 [网络限制](../SECURITY.md)。

小米用户在 go2rtc 的 WebUI 打开 Add → Xiaomi，按 [小米接入文档](https://github.com/AlexxIT/go2rtc/blob/v1.10.0/internal/xiaomi/README.md) 授权并选取自己的设备。先在服务端单独试播各路，确认实际编码和分辨率。不同机型的清晰度编号可能不同。按需在路由器上为设备保留 DHCP 地址。不要把米家凭据填到电视端或提交到仓库。

将 [流名示例](../examples/go2rtc.example.yaml) 合并进已有的 `streams` 节，替换两个源名称，避免同名循环引用。若已有完全匹配的输出，可以直接用下表的名称命名它们，省去重复转码。模板假设低清和高清源都有声音，并且高清源已经是 HEVC。转码会占用 CPU，需考虑预览、全屏低清、高清可能同时连接。

| 流名 | 视频 | 音频 | 使用场景 |
| --- | --- | --- | --- |
| `xiaomi_cam_h264` | H.264，848 × 480 | 无需 | 后台预览、活动分析、小窗 |
| `baby_camera_view` | H.264，848 × 480 | Opus 48 kHz | 全屏快速起播和回退 |
| `xiaomi_cam_4k` | HEVC，3840 × 2160 | Opus 48 kHz | 全屏优先 4K |

只具备低清源时可以先配前两条，删除模板的第三条，进入应用后选「流畅模式」。不支持直接粘贴 RTSP、私有账号、HTTPS、基础认证、域名或 IPv6。当前播放器按 go2rtc 的分片 MP4 格式解析，假设每片一个样本、视频轨 1、可选 Opus 轨 2，尺寸按上表初始化。其他尺寸、音频编码和服务版本需另测。

可用本地 ffprobe 逐路检查，示例中的 HOST 替换为 go2rtc 内网 IPv4。以下命令仅输出媒体信息。

```sh
ffprobe -v error -show_entries stream=codec_name,width,height,sample_rate 'http://HOST:1984/api/stream.mp4?src=xiaomi_cam_h264&video=h264'
ffprobe -v error -show_entries stream=codec_name,width,height,sample_rate 'http://HOST:1984/api/stream.mp4?src=baby_camera_view&video=h264&audio=opus'
ffprobe -v error -show_entries stream=codec_name,width,height,sample_rate 'http://HOST:1984/api/stream.mp4?src=xiaomi_cam_4k&video=h265&audio=opus'
```

## 2 · 编译和安装

使用 macOS 或 Linux、Python 3.9+、JDK 17、[Android SDK 命令行工具](https://developer.android.com/tools)。将 ANDROID_HOME 指向 SDK 根目录，将 JDK 的 bin、SDK 的 cmdline-tools/latest/bin 和 platform-tools 加入 PATH。在仓库根目录执行以下命令。

```sh
sdkmanager "platforms;android-35" "build-tools;35.0.0" "platform-tools"
python3 build.py
```

脚本先跑 JVM 测试，再编译、对齐和验证本地测试签名，生成 `build/baby-monitor-tv.apk`。签名钥匙仅保存在本地 build 目录，用于开发。保留它才能覆盖安装自己之前的构建。不要对外分发该调试签名包。无须 Gradle 或 Android Studio。当前仅提供源码。

在自己的电视上授权调试连接，按电视显示的方式配对，确认 `adb devices` 中只有目标电视在线后执行以下命令。也可以用电视文件管理器侧载 APK。

```sh
adb install -r build/baby-monitor-tv.apk
```

打开「宝宝守护」，输入 go2rtc 的内网 IPv4 或 IP:端口，默认端口 1984。HA 来源先留空。保存后确认全屏有画面。以后在全屏按方向下键，选择「连接设置」可以修改地址。

## 3 · 测试小窗

在系统设置里为宝宝守护允许「显示在其他应用上层」，允许前台服务运行。部分系统没有权限入口，可在已授权的电视上用 ADB 设置。完成后关闭不需要的调试连接。

```sh
adb shell appops set io.github.arjuntam.babymonitor SYSTEM_ALERT_WINDOW allow
```

按返回回到节目，按 [改键教程](key-mapper.md) 触发小窗。然后再按需接入 [哭声提醒](home-assistant.md)。

## 常见问题

| 现象 | 排查 |
| --- | --- |
| 开屏一直连接 | 查服务器地址、HTTP 端口、三个流名、FFmpeg 输出和编码。HA 的网页端口与 go2rtc 视频端口不同 |
| 有小窗无全屏，或相反 | 两条低清流不同，逐条对照表检查。预览还需要可用的 YUV 解码输出 |
| 画质不清楚 | 看控制栏实际分辨率，等高清解码启动。若持续回退，检查源是否真为 HEVC、电视的解码能力和服务器负载 |
| 小窗不弹 | 先重新打开一次应用并退出全屏，检查上层显示、后台限制、端口冲突及按键录制。PiPup 等同端口服务需停用 |
| 只在部分节目失效 | 分别测试桌面、普通视频应用和 HDMI。有些受保护画面或系统界面限制覆盖，不能承诺跨机型可用 |
| 待机后失效 | 待机暂停预览。唤醒后检查服务是否被清理，必要时重新启动应用。后台策略因系统而异 |
