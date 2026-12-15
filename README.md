# 宝宝守护 · Baby Monitor TV

在 Android TV 上看节目时，长按一个闲置键，在右上角看一眼摄像头。小窗默认静音，30 秒后收起。双击同一个键切到全屏，按返回键继续看节目。

**社区版 2.0 · 源码发布 · Android 12+ · [MIT](LICENSE)**

[搭建与排错](docs/setup.md) · [遥控器改键](docs/key-mapper.md) · [哭声联动](docs/home-assistant.md) · [参与开发](CONTRIBUTING.md)

## 先看需要什么

| 想做什么 | 需要准备 |
| --- | --- |
| 在电视上看画面 | 可安装 APK 的 Android TV、能输出兼容视频的摄像头，以及常开的 [go2rtc](https://github.com/AlexxIT/go2rtc) |
| 看节目时弹小窗 | 系统允许「显示在其他应用上层」，允许前台服务运行。无需 PiPup |
| 长按、双击遥控器 | 电视上安装 [Key Mapper](https://github.com/keymapperorg/KeyMapper/releases/tag/v4.7.2)，开启其无障碍服务。123 只是一个例子 |
| 全屏 4K 和声音 | HEVC 主码流、电视解码能力、Opus 音轨。根据源格式可能需要服务器运行 FFmpeg |
| 断流和持续活动提醒 | 应用在电视本地分析低清预览，亮屏时持续取流 |
| 哭声自动弹窗 | 摄像头或其他设备提供独立哭声事件，[Home Assistant](https://www.home-assistant.io/) 将事件转给电视 |

**播放依赖 go2rtc。** 可装在 NAS、独立主机或 HA 虚拟机中。只要视频服务独立运行，手动查看不要求 HA。如果关掉承载 go2rtc 的虚拟机，视频也会停。小米接入按 [上游说明](https://github.com/AlexxIT/go2rtc/blob/v1.10.0/internal/xiaomi/README.md) 要在每次新建摄像头连接时联网获取密钥，视频在局域网传输。电视端没有米家登录入口。

## 从零开始

1. 在 go2rtc 里先确认低清和高清源可播放。按 [视频示例](examples/go2rtc.example.yaml) 配好三个流名。
2. 按 [搭建指南](docs/setup.md) 编译并安装，首次运行输入 go2rtc 的内网 IPv4，暂时留空 HA。先确认全屏有画面。
3. 授予悬浮窗权限，返回节目，按 [Key Mapper 教程](docs/key-mapper.md) 测试小窗和全屏。
4. 可选，配置 [HA 自动化](docs/home-assistant.md)。不用哭声联动可跳过这一步。

全屏按下方向键显示控制栏，左右选择、确认执行。支持声音开关、优先 4K / 流畅模式、裁切、活动提醒、重新连接及修改连接设置。每次进入默认静音。优先 4K 时先拉流畅画面，再尝试切换主流，切换失败可保留或退回流畅画面。以控制栏的解码分辨率为准。

## 提醒的边界

- **持续活动** 默认开启。固定观察画面中下部偏左区域的亮度变化，明显活动持续约 4.5 秒并达到阈值时触发，连续连接下冷却 2 分钟。成人、被子、光影都可能影响判断。换机位要重新验证。没有做身份、翻身、呼吸或危险识别。
- **预览中断** 约 10 秒收不到新解码帧时提示，自动重连。全屏播放时约 3.5 秒无新帧会遮住旧画面。持续发送重复帧的冻结视频可能无法识别。
- **哭声** 依赖外部识别。全屏时在画面内提示，看节目时弹小窗。待机不唤醒，服务被杀、断网、系统禁止覆盖等情况会漏报。应用不录制视频。
- 仅供辅助查看。不要把没有提醒当成安全信号，不能代替现场照看。请只连接自己获授权的摄像头，在可信内网使用，详见 [隐私与网络限制](SECURITY.md)。

## 验证范围

| 组合 | 已验证 | 仍需验证 |
| --- | --- | --- |
| 家庭原型，国行索尼 XR-55A80J、Android 12、小米智能摄像机 4 4K、go2rtc、Key Mapper 4.7.2 | 123 快捷键、静音小窗、全屏返回、3840 × 2160 HEVC、声音、服务中断与恢复、手动运行 HA 动作 | 真实哭声端到端、活动误报率。HDMI 小窗曾在早期版本验证 |
| 本仓库社区版 | 移除家庭地址，新增连接设置，独立包名。本地编译、签名校验、地址校验和模拟活动测试 | 社区版完整实机回归、其他电视、遥控器和机型、不同固件的后台限制 |

欢迎通过 [Issues](https://github.com/arjuntam/baby-monitor-tv/issues) 报告适配结果，或提交 [Pull Request](CONTRIBUTING.md)。请使用合成测试素材，不要上传儿童影像、家庭配置、设备 ID 或令牌。

感谢 [go2rtc](https://github.com/AlexxIT/go2rtc)、[Key Mapper](https://github.com/keymapperorg/KeyMapper) 和 [Home Assistant](https://www.home-assistant.io/)。索尼遥控器的选键思路参考了 [sony-bravia-remote-assistant](https://github.com/liuxiaohui628/sony-bravia-remote-assistant)。这些独立项目和设备各有自己的许可和使用条件，仓库不包含其安装包或 SDK。
