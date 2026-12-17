# JdcrCompose

四个独立的 Kotlin Multiplatform 组件库，支持 Android、iOS arm64、JVM、JS 和 Wasm JS。Android 示例在 [app](app)。

运行 **JDCR Market**，点耳机并使用演示账号登录，再加入收藏。打开「体验指南」可按子库复现断网、翻页失败、登录过期等情况。详见[自测路径与 API 对照](docs/自测与覆盖清单.md)。

| 模块 | 共享职责 | 平台边界 |
| --- | --- | --- |
| [jdcrnavigation](jdcrnavigation/src/commonMain/kotlin/com/jdcr/navigation) | Navigation3 返回栈、守卫、外部指令、转场与可选登录流程 | Android 使用 Lifecycle 的导航装饰器。其他端按页面 contentKey 持有 ViewModelStore，页面出栈后清理 |
| [jdcrpullrefresh](jdcrpullrefresh/src/commonMain/kotlin/com/jdcr/jdcrpullrefresh) | 嵌套滚动、阻尼、刷新周期、回弹与自定义刷新头 | 由调用方请求数据、获取权限和判断刷新结果 |
| [jdcrloadmore](jdcrloadmore/src/commonMain/kotlin/com/jdcr/jdcrloadmore) | 页脚、错误重试及空闲、加载、失败、到底四种状态 | Android 的 Paging 3 映射和 LazyListScope 扩展位于 [androidMain](jdcrloadmore/src/androidMain/kotlin/com/jdcr/jdcrloadmore) |
| [jdcrmultistate](docs/多状态容器.md) | 七种状态、分层模板、重试与业务操作 | 由调用方决定状态与请求时机，全部在 commonMain 实现 |

## 中文文档

| 我要做什么 | 从这里开始 |
| --- | --- |
| 接入或升级 SDK | [使用指南](docs/使用指南.md) · 导航与登录、下拉刷新、分页页脚 |
| 了解设计取舍或扩展功能 | [架构设计与演进](docs/架构设计与演进.md) · 变更背景、关键提交、调用链和职责边界 |
| 验证改动、定位故障或发版 | [维护与验证](docs/维护与验证.md) · 测试入口、排查顺序和发布检查 |

新增组件见[多状态容器](docs/多状态容器.md)。导航、刷新、分页的历史实现基线为 `f6af4c8`。执行 `git show f6af4c8` 可查看这一轮的源码和测试差异。

[升级与行为变更](docs/升级与行为变更.md) · [自测与覆盖清单](docs/自测与覆盖清单.md)
