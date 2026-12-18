# 搭建与排错

## 1 · 先把一路画面跑通

- **已用 go2rtc**　先在 WebUI 确认摄像头能播放，记下流名和编码。符合 H.264 848 × 480 可直接去第 2 步。只有 RTSP 地址、米家画面或 HA 实体时，还需在 go2rtc 中建立可用流。
- **只有 HA**　先区分 [HA 托管的 go2rtc](https://www.home-assistant.io/integrations/go2rtc/) 和自己管理的服务器。内置服务的 11984 是调试入口，别为电视长期开启 debug_ui。HA OS 用户可检查 [go2rtc 社区加载项](https://github.com/AlexxIT/hassio-addons) 的视频端口是否在可信内网对电视可用。HA Container 用户可在宿主机另行运行 go2rtc。
- **有 NAS 或电脑**　按 [go2rtc 上游说明](https://github.com/AlexxIT/go2rtc) 选适配系统的二进制或容器，确认配置持久化及自动启动。主机休眠会断流。只向可信设备开放必要端口，确保电视能访问流并且中转服务能访问摄像头。不要为了本应用移除现有认证或向公网开放整个管理接口。

前提是电视可以访问你自己的 [go2rtc](https://github.com/AlexxIT/go2rtc) HTTP 接口。服务器可以独立运行，也可以使用 HA 的 go2rtc 加载项。需要转码时确认服务器有 [FFmpeg](https://github.com/AlexxIT/go2rtc/blob/v1.10.0/internal/ffmpeg/README.md)。只在受信任的局域网使用，先读 [网络限制](../SECURITY.md)。

小米用户在 go2rtc 的 WebUI 打开 Add → Xiaomi，按 [小米接入文档](https://github.com/AlexxIT/go2rtc/blob/v1.10.0/internal/xiaomi/README.md) 授权并选取自己的设备。先在服务端单独试播各路，确认实际编码和分辨率。不同机型的清晰度编号可能不同。按需在路由器上为设备保留 DHCP 地址。不要把米家凭据填到电视端或提交到仓库。

### 推荐 · 新版只配一路

假设已有可播放的流名为 `room_cam`，但分辨率或编码不匹配。确认服务器有 FFmpeg，先备份，再把下面的 nursery 行合并进现有 streams 节。已有同名流时换个未占用的名字，保留原配置。只有画面没有声音时去掉 `#audio=opus`。

```yaml
streams:
  nursery: "ffmpeg:room_cam#video=h264#width=848#height=480#audio=opus"
```

应用配置后在 go2rtc 先试播。已有服务可能短时断流，避开需要监看的时段。电视上填 `nursery` 即可共用一路，4K 留空。服务器本机或受信任电脑可用以下命令检查输出，HOST 换成实际服务器 IPv4，端口按实际值。预期 h264、848、480，有声音则还应有 opus、48000。只看摘要，别把包含个人信息的错误日志公开。

```sh
ffprobe -v error -show_entries stream=codec_name,width,height,sample_rate 'http://HOST:1984/api/stream.mp4?src=nursery&video=h264&audio=opus'
```

想加高清时，在「4K 流名」一栏填写同一摄像头的 HEVC 3840 × 2160 主流名。可选 Opus 48 kHz。流名用 1 至 64 位英文字母、数字、下划线、横线或点，不能以点开头。别填整条 URL。不能直接使用 HTTPS、基础认证、域名或 IPv6。4K 失败可回到低清。画面上显示的是实际解码分辨率。

### 兼容 · 已用 2.0 的三流配置

**两个流名都留空**才使用下列预设。若使用自定义 H.264 流名，留空 4K 只会播放这一条。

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

## 2 · 直接安装

[下载测试 APK](https://github.com/arjuntam/baby-monitor-tv/releases/download/v2.1.0-beta1/baby-monitor-tv-2.1.0-beta1.apk)，请核对 [文件与签名说明](../downloads/README.md)。用 U 盘或文件管理器打开 APK，按电视提示允许本次安装。装完可以撤销文件管理器的安装权限。若不允许侧载，先确认型号限制。普通用户跳过下方开发选项。

<details>
<summary>可选 · 用已授权的 ADB 安装测试版</summary>

在下载 APK 的目录连接自己的电视，先用 `adb devices` 确认只连接了目标设备。完成后关闭不需要的调试连接。

```sh
adb install -r baby-monitor-tv-2.1.0-beta1.apk
```

</details>

<details>
<summary>开发者 · 从源码构建调试版</summary>

使用 macOS 或 Linux、Python 3.9+、JDK 17、[Android SDK 命令行工具](https://developer.android.com/tools)。将 ANDROID_HOME 指向 SDK 根目录，将 JDK 的 bin、SDK 的 cmdline-tools/latest/bin 和 platform-tools 加入 PATH。在仓库根目录执行以下命令。

```sh
sdkmanager "platforms;android-35" "build-tools;35.0.0" "platform-tools"
python3 build.py
```

脚本先跑 JVM 测试，再编译、对齐和验证本地测试签名，生成 `build/baby-monitor-tv.apk`。签名钥匙仅保存在本地 build 目录，用于开发。保留它才能覆盖安装自己之前的构建。不要对外分发该调试签名包。无须 Gradle 或 Android Studio。调试签名和下载版不同，无法直接覆盖安装。

在自己的电视上授权调试连接，按电视显示的方式配对，确认 `adb devices` 中只有目标电视在线后执行以下命令。也可以用电视文件管理器侧载 APK。

```sh
adb install -r build/baby-monitor-tv.apk
```

</details>

### 首次填写

[![连接设置，图中示例地址不能照抄](images/setup-tv.jpg)](images/setup.jpg)

打开「宝宝守护」，输入 go2rtc 的内网 IPv4 或 IP:端口，默认端口 1984。H.264 填第 1 步实际验证过的流名，HA 来源和 4K 先留空。按返回收起软键盘，再用方向键移到「保存并查看」，确认全屏画面持续更新。以后在全屏按方向下键，选择「更多设置 → 连接设置」可以修改地址。

## 3 · 测试小窗

在系统设置里为宝宝守护允许「显示在其他应用上层」，允许前台服务运行。部分系统没有权限入口，可在已授权的电视上用 ADB 设置。完成后关闭不需要的调试连接。

```sh
adb shell appops set io.github.arjuntam.babymonitor SYSTEM_ALERT_WINDOW allow
```

1. 打开电视桌面的「宝宝守护」。按方向下键显示控制栏，左右选择，确认执行。
2. 选「切到小窗」，检查右上角静音画面、原应用操作和约 30 秒后自动收起。如果从桌面打开应用，切小窗后可再进入想看的节目。
3. 想一直看时，在全屏选择「时长 · 30 秒」，按确认改成「时长 · 常驻」，再选「切到小窗」。偏好会保留。待机或服务停止后小窗会关闭，唤醒后需手动打开。
4. 再次从应用列表打开宝宝守护就能回到全屏，按返回可结束查看。小窗不接管方向键。自动提醒单独出现约 30 秒，已经常驻时只更新提示。

[内置遥控器快捷键或 Key Mapper](key-mapper.md) 和 [哭声提醒](home-assistant.md) 都可跳过。

## 常见问题

| 现象 | 排查 |
| --- | --- |
| 开屏一直连接 | 查服务器地址、HTTP 端口、当前填写的流名、FFmpeg 输出和编码。HA 的网页端口与 go2rtc 视频端口不同 |
| 有小窗无全屏，或相反 | 若使用旧版预设，逐条对照表检查。单路模式检查该流是否能同时用于预览和全屏。预览还需要可用的 YUV 解码输出 |
| 画质不清楚 | 看控制栏实际分辨率，等高清解码启动。若持续回退，检查源是否真为 HEVC、电视的解码能力和服务器负载 |
| 小窗不弹 | 先重新打开一次应用并退出全屏，检查上层显示、后台限制、端口冲突及按键录制。PiPup 等同端口服务需停用 |
| 只在部分节目失效 | 分别测试桌面、普通视频应用和 HDMI。有些受保护画面或系统界面限制覆盖，不能承诺跨机型可用 |
| 待机后失效 | 待机暂停预览。唤醒后检查服务是否被清理，必要时重新启动应用。后台策略因系统而异 |
