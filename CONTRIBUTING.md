# 一起改进宝宝守护

欢迎补充电视与遥控器适配记录、改进断流恢复、增加测试和修订文档。对新设备，优先提供可重复的测试结果。大改动可先开 Issue 讨论。

1. Fork 仓库，从 main 创建短分支。一次 PR 聚焦一个问题。Java 文件可用 google-java-format 1.22.0 排版。
2. 运行 `python3 build.py --test`（JDK 17 与 Python 3.9+ 即可）。应用代码改动还应按 [构建说明](docs/setup.md) 执行 `python3 build.py`。目前是脚本构建，无需 Android Studio。
3. 如有测试电视，用合成画面或空场景验证首次设置、不开无障碍时的全屏与小窗切换、30 秒收起和常驻、可选快捷键的长按和双击、音频开关、返回、待机恢复和中断重连。按实际情况记录 HDMI 和 HA 测试。无设备可明确标注未测。
4. 检查 `git diff --cached`，勿上传真实视频、账号、设备 ID、签名文件、日志、APK 或个人配置。提交 PR 时说明影响和测试范围。贡献代码随本项目按 MIT 许可提供。

## 代码导航

| 文件 | 职责 |
| --- | --- |
| src/Setup.java、Lan.java | 首次连接、来源地址校验 |
| src/MainActivity.java、Panel.java | 电视焦点、全屏与预览界面 |
| src/Watch.java、Boot.java | 开机与亮屏生命周期、悬浮窗、超时重连 |
| src/Gate.java | 本机按键与可选 HA 的 HTTP 请求 |
| src/Feed.java | go2rtc 分片 MP4、MediaCodec、Opus 音频 |
| src/Motion.java | 固定区域的活动阈值与冷却 |
| tests | 纯 Java 合成帧测试、内网地址与端口校验 |

优先欢迎可配置的监测区域、针对分片解析的合成样本、更多 TV 的焦点与权限兼容性报告。请勿把未经验证的检测能力表述为安全保证。
