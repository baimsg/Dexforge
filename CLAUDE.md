# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

通用的仓库约定（编码风格、命名、提交前缀、PR 要求）见 `AGENTS.md`，产品背景与 Task 协议说明见 `README.md`。本文件只补充跨文件才能看出的信息。

## 常用命令

在仓库根目录使用 Gradle wrapper（JDK 21，compile/target SDK 37，min SDK 24，已启用 configuration cache）：

```bash
./gradlew :app:dexforge:assembleDebug          # 构建应用 APK
./gradlew :app:dexforge:installDebug           # 安装到已连接设备
./gradlew test                                 # 所有模块 JVM 单元测试
./gradlew :platform:system:testDebugUnitTest   # 单模块测试
./gradlew :data:models:testDebugUnitTest --tests "com.baimsg.model.task.TaskProtocolTest"   # 单个测试类
./gradlew lint
```

现有单元测试集中在 `platform:system`、`data:models`、`framework:mcp`。

## 架构要点

**模块与依赖方向**（`settings.gradle.kts` 为准）：`app:dexforge` → `feature:*` → `data:domain` / `data:core` → `data:database` / `data:datastore` / `data:models`；`platform:system` 提供 Root/系统能力，`platform:hidden-api` 是仅编译期使用的系统隐藏 API 存根。注意 README 中的 `platform/android` 已更名为 `platform:system`。

**构建逻辑**：`build-logic/` 下的预编译脚本插件分两层——`dexforge.primitive.*`（compose、metro、room、lint、licensee、rikka-refine 单项能力）与 `dexforge.convention.*`（android-application / android-library / android-libraryCompose / android-feature）。新模块应套用 convention 插件，而不是手写 Android/Kotlin 配置。模块 namespace 由路径自动生成：`com.baimsg` + 模块路径（去掉 `-`），见 `build-logic/.../NamespaceUtils.kt`。模块间依赖使用 type-safe 访问器（`projects.data.core`）。

**UI：Circuit + Metro**
- 页面文件拆分为 `XxxPresenter.kt` / `XxxUi.kt` / `XxxUiState.kt`，子组件放 `composable/`，文案放 `strings/`（`Strings` 密封类，简中/繁中/英文三语）；Presenter 只输出状态或消息密封类型，不拼接展示文案。
- 路由（`Screen`）统一定义在 `framework/routing/.../AppRoutes.kt`。
- 每个界面由 Presenter + Ui 组成，用 `@CircuitInject(XxxScreen::class, AppScope::class)` 注解；`android-feature` 插件已配置 KSP `circuit.codegen.mode=metro`，生成的工厂通过 Metro 多绑定汇入 `app/dexforge/.../app/AppGraph.kt` 中的 `Circuit`。
- `AppGraph` 是唯一的 `@DependencyGraph(AppScope)`；其他模块通过 `@ContributesTo(AppScope::class)` / `@Inject` 贡献绑定，database/datastore 以 binding container 显式列出。
- 启动流程：`MainActivity` 在 splash 期间调用 `InitialScreenResolver.resolve()` 决定根 Screen（引导页或主页），然后挂载 `NavigableCircuitContent`。

**特权层（platform:system）**
- `ipc/DexForgeRootService` 是基于 libsu `RootService` 的 Root 进程服务：通过 `ProxyBinder` 在 Root 进程中代理系统 Binder 调用（uid=0 绕过权限校验），并暴露 libsu-nio `FileSystemManager` 供跨沙箱文件读写。
- feature 层不直接依赖 `platform:system`：Root 授权与 RootService 连接走 `data:core` 的 `environment/PrivilegeRepository`，环境探测与配置清理走 `EnvironmentRepository`。
- `compat/` 是对 AMS/PMS/AppOps/DeviceIdle 等系统服务的兼容封装，`root/RootFileUtils` 为 Root 文件操作工具。需要兼容澎湃 OS 等受限环境，失败时应有降级路径。

**Task 协议（data:core/task）**
- `TaskCoordinator` 负责构造 `task.json` 配置、注入目标应用私有目录、冷启动目标进程；`TaskObserver` 解析 `manifest.json` / `checkpoint.json` / `events.jsonl`。协议模型位于 `data:models` 的 `com.baimsg.model.task`。
- 设备端协议路径统一定义在 `data/core/.../task/DexforgePaths.kt`，不要在 Presenter / MCP 中手写路径。
- 任务输出目录当前位于目标应用私有目录 `/data/data/<pkg>/dexforge-output/tasks/<task_id>`（`/data/local/tmp/dexforge-output` 仅作回退），README 中的路径已过时。

**MCP（framework:mcp）**：基于 Ktor 的端侧 MCP SSE 服务（默认 8080 端口，`adb forward tcp:8080 tcp:8080` 接入），`McpServerController` 由 `AppGraph` 暴露，`DexforgeApplication` 将其注入 `McpForegroundService`（前台服务承载服务端生命周期）；Tools/Resources 定义见 README 表格。
