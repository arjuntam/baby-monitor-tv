# 可选 · 哭声事件联动

相机集成负责报告哭声，HA 负责转发，电视只显示提示。示例使用专门报告哭声的 `event.*` 实体，其状态是每次事件的时间戳。若只有通用事件、声音传感器或开关，需要先按自身集成过滤类型并改写触发条件。

1. 在 HA 的开发者工具 → 状态里确认哭声实体和时间戳。没有对应事件时，先跳过本功能。
2. 电视全屏 → 连接设置 → Home Assistant 来源 IPv4，填电视实际看到的 HA 请求来源地址，不带端口。使用容器、反向代理或 NAT 时这个地址可能和 HA 网页地址不同。避免允许多用户共享的代理出口。保存后返回节目。
3. 复制 [示例](../examples/home-assistant.example.yaml)，把两处 `192.0.2.10` 换成电视内网地址，把 `event.replace_with_your_babycry_event` 换成实体 ID。这个地址仅用于文档示例。
4. 已启用 [HA Packages](https://www.home-assistant.io/docs/configuration/packages/) 时，把修改后的文件保存为 packages 目录下的 `baby_monitor_tv.yaml`。如果已有分文件配置，把 `rest_command` 下的两项放到现有 REST 命令映射里，将 `automation` 下的列表项放入自动化列表。不要重复定义顶层键。示例使用支持 actions 和 response_variable 的现代 HA 语法。
5. 检查配置并按需重载或重启 HA。若 go2rtc 在同一主机上，安排在方便短暂中断时操作。参考 [RESTful Command](https://www.home-assistant.io/integrations/rest_command/)。

## 分开验证

- **动作链路**　电视亮屏且在普通节目中，手动运行自动化的动作。HA 请求 GET /state，只有 screenOn 为 true 才 POST /notify。电视应弹出「宝宝可能在哭」，30 秒后收起。单次执行后冷却 120 秒。
- **事件链路**　等冷却结束，在没有宝宝在场时用测试音源确认相机有上报，再核对实体时间戳、自动化跟踪和电视。示例只接受最近 30 秒内的新事件。手动运行动作会跳过事件触发和顶层条件，无法验证相机识别。
- **停止联动**　停用自动化并清空电视的 HA 来源地址。此后请求端口只监听电视本机，遥控器仍可用。

遇到失败先看自动化跟踪。连接失败时核对电视地址、服务、端口和来源地址。状态请求成功但没有画面时检查上层显示权限、全屏状态和视频源。
