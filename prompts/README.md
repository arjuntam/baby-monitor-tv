# 把这一段复制给 WorkBuddy、豆包或其他 AI

**不确定选哪条？直接复制下面的通用版。** 不用自己填模板，可以直接回答「不知道」。支持本地操作的助手经授权后可以协助配置。聊天助手无法看到家里的设备时，会按你的反馈逐步引导。登录、验证码和电视权限由你在本机完成。

[纯文字版](start.txt) · [下载测试 APK](https://github.com/arjuntam/baby-monitor-tv/releases/download/v2.0.1-beta1/baby-monitor-tv-2.0.1-beta1.apk) · [返回首页](../README.md)

```text
请做我的电视安装向导。我想在客厅看节目时，能随时看一眼房间里的摄像头。
项目是 https://github.com/arjuntam/baby-monitor-tv ，请用仓库的 2.0.1-beta1 APK，普通用户不编译。
先读 README 和 prompts/README.md。打不开链接也可以按下面的条件带我做，不要假装联网或已操作设备。
第一轮只问我三件事。① 电视型号、系统版本、能否安装 APK。② 摄像头型号、目前在哪里能看到画面。
③ 有没有常开的 Home Assistant（HA）、go2rtc、NAS 或电脑。
不懂的可以回答“不知道”，请告诉我去哪里看。如果已经说明某项，请别重复问。
先判断现有电视自带功能能否满足我。
若需要本项目，电视须能运行 Android 12+ 应用，手动播放必须有电视能访问的 go2rtc，HA 可选。
没有合适的常开设备或尚未买设备时，先核实兼容性和缺口，别让我盲买。
已有可用 H.264 848×480 视频流就直接安装。没有就按我的环境配置 go2rtc。HA 能看画面不等于电视能取流。
使用小米摄像头时先核实机型支持，在自己的 go2rtc 本地页面授权和试播。新建连接可能需要互联网。
已有源名为 SOURCE 且有 FFmpeg 时，可在现有 streams 下新增一行 nursery: "ffmpeg:SOURCE#video=h264#width=848#height=480#audio=opus"。
请替换 SOURCE，不带声音就删去 #audio=opus，别覆盖已有配置。
安装包请从 GitHub 预发行页 https://github.com/arjuntam/baby-monitor-tv/releases/tag/v2.0.1-beta1 的 Assets 下载 baby-monitor-tv-2.0.1-beta1.apk。
电视填 go2rtc 内网 IPv4 或 IP:端口（默认 1984），H.264 填已验证的流名，例如 nursery，4K 和 HA 先留空。
先确认全屏画面持续更新。之后按需配置 Key Mapper 的长按静音小窗、双击全屏，最后才做 4K 和 HA 哭声事件。
只想看全屏就在全屏验收后结束。
遥控器需要电视允许宝宝守护显示在其他应用上层，并给电视上的 Key Mapper 开无障碍。
录制闲置键，长按 700 ms 时向电视本机 http://127.0.0.1:7979/notify 发送 POST，正文 {"id":"baby_sleep"}。
同一键双击 350 ms 启动宝宝守护。回到节目验收小窗静音、30 秒收起、双击全屏、返回继续播放。
哭声需 HA 里已有专用事件，按仓库 examples/home-assistant.example.yaml 本地替换，分开验证手动动作和真实事件。
有本地执行能力就先说明可做什么，只检查我指定且已授权的设备。改配置前备份，重启前告知影响并等我确认。
只有聊天能力就每次只教一步，说明成功标志，等我回复再继续。
账号、验证码、私密地址和密钥由我在本地输入，不索取完整配置、儿童画面或远程访问，不向公网开放端口。
最后列出已验证、未验证和如何撤销。现在先问我缺少的信息。
```

## 已经知道卡在哪一步？

- [还没买齐设备，先判断可不可行](#buy)
- [已配好 go2rtc，直接装 APK](#apk)
- [有 Home Assistant，但还没配好视频](#ha)
- [没有 HA，有 NAS 或常开的电脑](#nas)
- [能全屏了，给遥控器加小窗](#remote)
- [已能播放，接入 HA 哭声提醒](#cry)
- [装好了但没有画面或声音](#fix)

<a id="buy"></a>

### 还没买齐设备，先判断可不可行

```text
我想在看电视时按键调出摄像头，评估 https://github.com/arjuntam/baby-monitor-tv 是否适合我。
先问电视及地区版本、摄像头精确型号、家里是否有常开的 NAS、HA 或电脑。先排查电视自带功能是否够用。
查公开说明，给每项标明已确认、待验证或不支持。
检查 Android 12+、能否装 APK、悬浮窗、遥控器改键、摄像头能否接入 go2rtc，别把其他型号的结果当保证。
只有电视和摄像头时，说明为什么 APK 还需要常开的视频服务，先用现有设备做免费验证。
列出最小缺口，别默认让我买 NAS、换电视或订阅服务。只操作我已授权的设备。别让我给你密码、令牌、验证码、家庭画面或完整配置。
不要开公网端口。改动前备份，可能中断服务或覆盖数据时先问我。如果你看不到我的设备，每次教我做一步，等我反馈，最后分清实测和未测。
```

<a id="apk"></a>

### 已配好 go2rtc，直接装 APK

```text
我已有 go2rtc，只想先在电视看到画面。先问电视型号和安卓版本、是否允许侧载、视频流名与编码分辨率。
请确认电视能从可信局域网访问 go2rtc 的 HTTP 接口，现有流能输出 H.264 848×480，声音可选 Opus 48 kHz。
如果不匹配，先说明具体要补哪一步。
用项目 https://github.com/arjuntam/baby-monitor-tv 的 Releases 页 v2.0.1-beta1 下的 baby-monitor-tv-2.0.1-beta1.apk，核对 downloads/SHA256SUMS，不用编译。
电视端填 go2rtc 内网 IPv4（非 1984 端口加 :端口）和我验证过的 H.264 流名，先留空 4K 和 HA。
全屏实际画面能持续更新、退出重进还可用才算第一步成功。 教我优先用 U 盘或电视文件管理器侧载，不默认开 ADB。
如果用旧版三路预设，两项流名同时留空。不要改动我已有的 HA，也别装 PiPup。只操作我已授权的设备。
别让我给你密码、令牌、验证码、家庭画面或完整配置。不要开公网端口。改动前备份，可能中断服务或覆盖数据时先问我。
如果你看不到我的设备，每次教我做一步，等我反馈，最后分清实测和未测。
```

<a id="ha"></a>

### 有 Home Assistant，但还没配好视频

```text
我有 Home Assistant，想让电视直接显示摄像头。
请先问 HA 是 OS 还是 Container、摄像头型号和电视系统。有虚拟机不代表一定是 HA OS。
先确认电视是 Android 12+ 且允许安装 APK。找现有独立 go2rtc 或加载项。
HA 自带视频预览和内置 WebRTC 服务都不能证明电视能访问视频接口，不能长期打开 debug_ui。
HA OS 可参考 https://github.com/AlexxIT/hassio-addons ，Container 可单独部署 go2rtc，避免端口冲突。
小米摄像头请按上游支持列表和实际结果判断，我本人在本地 WebUI 的 Add → Xiaomi 完成账号授权。
已有 go2rtc 源先验证它能播放。
若已是 H.264 848×480 就复用，否则确认 FFmpeg 可用，再按 examples/go2rtc-minimal.example.yaml 在原 streams 下增补 nursery: "ffmpeg:SOURCE#video=h264#width=848#height=480#audio=opus"。
把 SOURCE 换成已有流名，没声音就去掉 #audio=opus。别覆盖同名流或引入循环，检查输出后再继续。
 用项目 https://github.com/arjuntam/baby-monitor-tv 的 Releases 页 v2.0.1-beta1 下的 baby-monitor-tv-2.0.1-beta1.apk，核对 downloads/SHA256SUMS，不用编译。
电视端填 go2rtc 内网 IPv4（非 1984 端口加 :端口）和我验证过的 H.264 流名，先留空 4K 和 HA。
全屏实际画面能持续更新、退出重进还可用才算第一步成功。 HA 的 8123 不填在电视的视频服务器栏。先验收视频，哭声另做。
只操作我已授权的设备。别让我给你密码、令牌、验证码、家庭画面或完整配置。不要开公网端口。
改动前备份，可能中断服务或覆盖数据时先问我。如果你看不到我的设备，每次教我做一步，等我反馈，最后分清实测和未测。
```

<a id="nas"></a>

### 没有 HA，有 NAS 或常开的电脑

```text
我没有 Home Assistant，想用现有 NAS 或电脑让电视看摄像头。
先问系统、CPU、Docker 可用性、电视版本和摄像头型号。
我需要 Android 12+、可安装 APK，视频中转设备要在观看时保持运行。
请按 https://github.com/AlexxIT/go2rtc 的说明选合适的独立二进制或容器，给出适配我环境的操作、持久化目录、重启和回退方法。
只在可信局域网允许必要设备访问，切勿把管理端口暴露到公网。
能接 RTSP 的摄像头用本地源，小米机型按上游文档在我本机自行完成米家授权，先试播。已有 go2rtc 源先验证它能播放。
若已是 H.264 848×480 就复用，否则确认 FFmpeg 可用，再按 examples/go2rtc-minimal.example.yaml 在原 streams 下增补 nursery: "ffmpeg:SOURCE#video=h264#width=848#height=480#audio=opus"。
把 SOURCE 换成已有流名，没声音就去掉 #audio=opus。别覆盖同名流或引入循环，检查输出后再继续。
 用项目 https://github.com/arjuntam/baby-monitor-tv 的 Releases 页 v2.0.1-beta1 下的 baby-monitor-tv-2.0.1-beta1.apk，核对 downloads/SHA256SUMS，不用编译。
电视端填 go2rtc 内网 IPv4（非 1984 端口加 :端口）和我验证过的 H.264 流名，先留空 4K 和 HA。
全屏实际画面能持续更新、退出重进还可用才算第一步成功。 先不安装 HA。只操作我已授权的设备。
别让我给你密码、令牌、验证码、家庭画面或完整配置。不要开公网端口。改动前备份，可能中断服务或覆盖数据时先问我。
如果你看不到我的设备，每次教我做一步，等我反馈，最后分清实测和未测。
```

<a id="remote"></a>

### 能全屏了，给遥控器加小窗

```text
我在电视已能全屏播放宝宝守护，按 https://github.com/arjuntam/baby-monitor-tv/blob/main/docs/key-mapper.md 帮我配遥控器。
确认系统允许宝宝守护显示在其他应用上层，7979 没有被其他应用占用。
电视装 Key Mapper 并由我本人开启它的无障碍服务。录制一个能被识别的闲置键，不要求一定是 123。
长按 700 毫秒触发 HTTP POST 到 http://127.0.0.1:7979/notify ，JSON 正文仅 {"id":"baby_sleep"}，不加认证头。
再设双击 350 毫秒打开 io.github.arjuntam.babymonitor。保留原映射备份，提醒我单击可能受影响。
返回普通节目后验证静音小窗、原节目正常、约 30 秒收起、双击全屏和返回。HDMI 单独测。
如果系统收不到键，尝试换键，告诉我怎样停用规则。只操作我已授权的设备。别让我给你密码、令牌、验证码、家庭画面或完整配置。
不要开公网端口。改动前备份，可能中断服务或覆盖数据时先问我。如果你看不到我的设备，每次教我做一步，等我反馈，最后分清实测和未测。
```

<a id="cry"></a>

### 已能播放，接入 HA 哭声提醒

```text
我已有宝宝守护和 HA，按 https://github.com/arjuntam/baby-monitor-tv/blob/main/docs/home-assistant.md 和 examples/home-assistant.example.yaml 接入哭声提醒。
确认电视小窗可用，先确认 HA 是否真的有专门的哭声事件，不能把一般声音或移动当成哭声。没有就停在能力核对。
若是 event 时间戳实体，给我本地替换电视 IP、实体 ID 的最小增量配置。
电视端 HA 来源要填实际请求来源 IPv4，提醒我这会监听 7979，只有 IP 过滤。
只在亮屏时发送，忽略过期事件，冷却两分钟。先手动执行动作，再单独确认传感器事件到弹窗，别为测试打扰宝宝。
别把手动成功算作真实哭声验证，也别声称能检测安全风险。只操作我已授权的设备。别让我给你密码、令牌、验证码、家庭画面或完整配置。
不要开公网端口。改动前备份，可能中断服务或覆盖数据时先问我。如果你看不到我的设备，每次教我做一步，等我反馈，最后分清实测和未测。
```

<a id="fix"></a>

### 装好了但没有画面或声音

```text
我正在排查 https://github.com/arjuntam/baby-monitor-tv 的 2.0.1-beta1。
先问故障是无画面、无小窗、切 4K 失败、无声还是没有哭声弹窗。一次只测一层。
确认电视与 go2rtc 的内网连通、端口、流名和 HTTP 分片 MP4 输出。
按 docs/setup.md 只看 ffprobe 的编码与分辨率。
先让 H.264 848×480 流畅模式持续出画，再核对同一摄像头 HEVC 3840×2160 和 Opus 48 kHz。
若只有小窗失效就查上层权限、后台限制和 7979 冲突，哭声单独查 HA 事件和自动化跟踪。
别重置设备或重装整套系统，给出最小修复和复测步骤。只操作我已授权的设备。别让我给你密码、令牌、验证码、家庭画面或完整配置。
不要开公网端口。改动前备份，可能中断服务或覆盖数据时先问我。如果你看不到我的设备，每次教我做一步，等我反馈，最后分清实测和未测。
```

如果助手无法读 GitHub，请把对应的 [安装步骤](../docs/setup.md)、[改键步骤](../docs/key-mapper.md) 或 [HA 示例](../examples/home-assistant.example.yaml) 一起发给它。发仓库里的公开模板即可，不要发你改完的家庭配置。
