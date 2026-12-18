# 宝宝守护 · Baby Monitor TV

宝宝睡着后，想看会儿电视，又惦记着房间里的动静？从电视桌面打开「宝宝守护」，全屏看一眼，或者把画面缩到节目右上角。小窗默认 30 秒，也能一直留着。

**[下载 Android TV 测试版 APK](https://github.com/arjuntam/baby-monitor-tv/releases/download/v2.1.0-beta1/baby-monitor-tv-2.1.0-beta1.apk)**　·　[新手整合包](https://github.com/arjuntam/baby-monitor-tv/releases/download/v2.1.0-beta1/baby-monitor-tv-2.1.0-beta1-starter.zip)　·　[复制给 AI 的安装提示词](prompts/README.md)　·　[Release 说明](https://github.com/arjuntam/baby-monitor-tv/releases/tag/v2.1.0-beta1)　·　[校验](downloads/README.md)　·　[MIT](LICENSE)

适用 Android 12 及以上，需有一台运行 go2rtc 的设备提供视频。已有兼容视频流可直接安装，**不需要自己编译**。全屏和小窗都能用方向键和确认键操作，**无需 Key Mapper 或无障碍权限**。小窗需要悬浮窗权限。哭声联动需要 Home Assistant（HA）和可用的哭声事件。

[![电视小窗示意，点击查看模拟器截图](docs/images/mini-tv.jpg)](docs/images/mini.jpg)

| 全屏控制栏 | 首次连接设置 | 预览中断与重连 |
| :---: | :---: | :---: |
| [![全屏播放](docs/images/full-tv.jpg)](docs/images/full.jpg) | [![视频地址和流名](docs/images/setup-tv.jpg)](docs/images/setup.jpg) | [![画面中断提示](docs/images/offline-tv.jpg)](docs/images/offline.jpg) |

点击样机查看无边框截图。界面截自本仓库 APK 在 Android TV 12 模拟器上的运行画面。火车和空婴儿床是 AI 生成的测试素材，外框参考索尼 A80J 绘制，仅作展示。图中地址属于模拟器，请换成自己的服务器地址。

## 从电视桌面开始

- **全屏 → 小窗**　按方向下键显示控制栏，选「切到小窗」。小窗静音，不抢节目遥控器焦点。从桌面启动时可以再打开想看的节目。
- **30 秒或常驻**　选「时长 · 30 秒」，按确认切换成常驻，再选「切到小窗」。应用记住手动小窗的时长。待机后窗口关闭。
- **小窗 → 全屏**　重新打开桌面上的「宝宝守护」。看完按返回即可关闭。无需对准小窗操作。
- **可选快捷键**　想在节目里直接唤出小窗，再到「更多设置 → 遥控器快捷键」选闲置键。长按开关小窗，双击全屏。需自行开启无障碍，选中的键会失去单击功能。[查看设置与撤销方法](docs/key-mapper.md)

## 第一次来，选最接近你家的情况

| 我现在有什么 | 下一步 |
| --- | --- |
| 还没买设备，或只有电视和摄像头 | [先判断兼容性](prompts/README.md#buy)。先试电视原有功能，没有常开设备时不要急着买配件 |
| go2rtc 已能输出 H.264 848 × 480 | [直接装 APK](prompts/README.md#apk)，填地址和流名 |
| 有 HA，能在手机看，电视还看不了 | [让 AI 帮忙检查 HA 和 go2rtc](prompts/README.md#ha) |
| 没有 HA，有 NAS、迷你主机或常开电脑 | [单独部署 go2rtc](prompts/README.md#nas) |
| 全屏能看了，还想在其他节目上弹小窗 | [从全屏切到小窗，按需添加快捷键](prompts/README.md#remote) |
| 想在摄像头报告哭声时弹窗 | [检查 HA 事件并配置联动](prompts/README.md#cry) |
| 已安装，出现黑屏、没声音或无法切换 4K | [按症状排查](prompts/README.md#fix) |

## 不知道什么是 go2rtc？复制这段话给 AI

点代码块右上角复制，粘贴给 WorkBuddy、豆包等助手。无需提前填地址。助手读不了链接时，可以直接复制 [无需联网读取的完整提示词](prompts/start.txt)。

```text
我想在客厅看电视时，按遥控器就能看到房间里的摄像头。
请读 https://github.com/arjuntam/baby-monitor-tv
安装向导 https://raw.githubusercontent.com/arjuntam/baby-monitor-tv/main/prompts/start.txt
第一轮只问电视型号与系统、摄像头型号、有没有 HA、go2rtc、NAS 或常开电脑。
不知道的教我查。先判断能否用原有设备，优先用 Releases 的 APK，不要让我编译或盲买。
电视需 Android 12+。先验证 go2rtc 能提供 H.264 848×480，填地址和流名看全屏。
先用全屏控制栏切小窗，不改键。之后按需配遥控器快捷键、4K 和哭声提醒。看不到我的设备就一次教一步，等我反馈。
只操作我授权的设备，修改前备份，重启前先征求同意。不索取密码、令牌、
验证码或家庭画面，不开公网端口。打不开链接就请我粘贴 prompts/start.txt。
```

## 只想先看到画面

1. 确认电视能访问 go2rtc 的 HTTP 接口。用现有的 **H.264 848 × 480** 流，或按 [单路配置示例](examples/go2rtc-minimal.example.yaml) 准备名为 `nursery` 的视频流。先不需要 4K、HA、Key Mapper 或 PiPup。
2. [下载 2.1.0-beta1](https://github.com/arjuntam/baby-monitor-tv/releases/download/v2.1.0-beta1/baby-monitor-tv-2.1.0-beta1.apk) 到电脑，用 U 盘或电视文件管理器安装。首次打开填 **go2rtc 的内网 IPv4**（默认 1984）和 **H.264 流名**（如 `nursery`），4K 和 HA 先留空。摄像头地址、米家分享链接和 HA 网页地址不能直接填。
3. 选「保存并查看」。确认画面持续刷新，返回再打开一次。然后按需看 [详细搭建与排错](docs/setup.md)、[遥控器改键](docs/key-mapper.md) 和 [哭声联动](docs/home-assistant.md)。

全屏按方向下键显示控制栏，左右选择、确认执行。可以开声音、切换画质、裁切、开关活动提醒、重新连接和修改设置。每次进入默认静音。只填 H.264 流名时不会自动请求其他摄像头的 4K 画面。

## 先看需要什么

| 想做什么 | 需要准备 |
| --- | --- |
| 在电视上看画面 | 可安装 APK 的 Android TV、能输出兼容视频的摄像头，以及常开的 [go2rtc](https://github.com/AlexxIT/go2rtc) |
| 看节目时弹小窗 | 系统允许「显示在其他应用上层」，允许前台服务运行。无需 PiPup |
| 长按、双击遥控器 | 可选内置快捷键或已有的 Key Mapper。需要对应的无障碍服务和系统能传递的按键，两者选一 |
| 全屏 4K 和声音 | HEVC 主码流、电视解码能力、Opus 音轨。根据源格式可能需要服务器运行 FFmpeg |
| 断流和持续活动提醒 | 应用在电视本地分析低清预览，亮屏时持续取流 |
| 哭声自动弹窗 | 摄像头或其他设备提供独立哭声事件，[Home Assistant](https://www.home-assistant.io/) 将事件转给电视 |

**播放依赖 go2rtc。** 可装在 NAS、独立主机或 HA 虚拟机中。只要视频服务独立运行，手动查看不要求 HA。如果关掉承载 go2rtc 的虚拟机，视频也会停。小米接入按 [上游说明](https://github.com/AlexxIT/go2rtc/blob/v1.10.0/internal/xiaomi/README.md) 要在每次新建摄像头连接时联网获取密钥，视频在局域网传输。电视端没有米家登录入口。

## 提醒的边界

- **持续活动** 默认开启。固定观察画面中下部偏左区域的亮度变化，明显活动持续约 4.5 秒并达到阈值时触发，连续连接下冷却 2 分钟。成人、被子、光影都可能影响判断。换机位要重新验证。没有做身份、翻身、呼吸或危险识别。
- **预览中断** 约 10 秒收不到新解码帧时提示，自动重连。全屏播放时约 3.5 秒无新帧会遮住旧画面。持续发送重复帧的冻结视频可能无法识别。
- **哭声** 依赖外部识别。全屏时在画面内提示，看节目时弹小窗。待机不唤醒，服务被杀、断网、系统禁止覆盖等情况会漏报。应用不录制视频。
- 仅供辅助查看。不要把没有提醒当成安全信号，不能代替现场照看。请只连接自己获授权的摄像头，在可信内网使用，详见 [隐私与网络限制](SECURITY.md)。

## 验证范围

| 组合 | 已验证 | 仍需验证 |
| --- | --- | --- |
| 家庭原型，国行索尼 XR-55A80J、Android 12、小米智能摄像机 4 4K、go2rtc、Key Mapper 4.7.2 | 123 快捷键、静音小窗、全屏返回、3840 × 2160 HEVC、声音、服务中断与恢复、手动运行 HA 动作 | 真实哭声端到端、活动误报率。HDMI 小窗曾在早期版本验证 |
| 2.1.0-beta1，Android TV 12 模拟器，go2rtc 1.10.0 | 从 2.0.1-beta1 覆盖升级、H.264 全屏、小窗计时与常驻、重开回全屏、常驻时断流提醒与恢复、虚拟遥控器长按和双击、签名及 JVM 测试 | 本版实体电视和遥控器、4K 硬解和声音、实际 HA 事件、不同固件及待机策略 |

欢迎通过 [Issues](https://github.com/arjuntam/baby-monitor-tv/issues) 报告适配结果，或提交 [Pull Request](CONTRIBUTING.md)。请使用合成测试素材，不要上传儿童影像、家庭配置、设备 ID 或令牌。

感谢 [go2rtc](https://github.com/AlexxIT/go2rtc)、[Key Mapper](https://github.com/keymapperorg/KeyMapper) 和 [Home Assistant](https://www.home-assistant.io/)。索尼遥控器的选键思路参考了 [sony-bravia-remote-assistant](https://github.com/liuxiaohui628/sony-bravia-remote-assistant)。这些独立项目和设备各有自己的许可和使用条件，仓库不包含其安装包或 SDK。
