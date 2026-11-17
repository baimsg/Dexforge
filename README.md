# Dexforge

Dexforge 是一个面向 Android 平台的 **现代化应用分析与脱壳运行时（ART Runtime）管理控制台**。

作为 DexForge 生态体系中的设备端 GUI 管理器，本项目专门用于接入与驱动嵌入 Android ART 运行时的 DEX 动态发现与代码恢复引擎（DexForge
Runtime），在终端设备上直接完成目标应用管理、策略下发、运行时触发、任务协议监听以及脱壳产物（DEX Artifacts）的管理与导出。

同时，Dexforge 原生内置了 **MCP Server（Model Context Protocol，模型上下文协议）**，将繁琐的逆向与脱壳流程封装为标准化 AI 工具接口，支持直接接入
Cursor、Claude Desktop、Antigravity 等主流 AI Agent，实现 **自然语言驱动的自动化脱壳与动态分析**。

---

## 🌟 核心特性

- 📱 **目标应用管理与深度解析**
    - 高效检索与过滤设备已安装的第三方及系统应用；
    - 提取应用基础元数据（包名、UID、版本号、签名算法、安装/更新时间等）；
    - 基于内置的 `arsc-lib` 深度解析 APK 清单（`AndroidManifest.xml`）、组件信息与资源索引。
- ⚙️ **特权策略管理与底层集成**
    - 集成 `libsu` 提供健壮的设备端 Root 特权操作能力；
    - 结合 `HiddenApiBypass` 与 `rikka.refine` 突破系统非公开 API 访问限制；
    - 支持向目标应用数据目录注入任务配置、管理 `no-dexopt` 编译策略与应用状态。
- 🔄 **DexForge Task 协议与状态流转**
    - 对接底层 ART 任务文件协议（`task.json`、`manifest.json`、`checkpoint.json`、`events.jsonl`）；
    - 支持任务阶段生命周期可视化：Discover（发现/快照内存 DEX）到 Restore（指令抽取还原）；
    - 实时解析诊断事件与恢复进度。
- 📦 **DEX 产物（Artifacts）管理**
    - 集中归档已完成任务的 DEX 恢复产物；
    - 提供产物结构校验、哈希核对以及一键导出与二次分析能力。
- 🤖 **内置轻量 MCP Server（AI 驱动逆向自动化）**
    - 基于 **Ktor** 构建端侧轻量级 MCP SSE 服务端；
    - 对外暴露标准的 Tools（列出应用、策略下发、触发脱壳等）与 Resources（任务日志、Manifest 清单）；
    - 配合 PC 端 AI 工具（Cursor / Claude / Antigravity），仅凭一条提示词即可全自动完成从选包、脱壳到产物提取的全流程。
- 🎨 **前沿现代 Android 技术架构**
    - 全量采用 **Jetpack Compose + Material 3** 设计系统，支持动态主题与平板/折叠屏自适应；
    - 基于 **Slack Circuit** 架构（`Screen` + `Presenter` + `Ui` 模式），状态单向流动，可测试性极高；
    - 采用 **Metro** 编译期依赖注入，轻量高效，无冗余反射开销。

---

## 🏛️ 系统协同架构与核心能力实现

本项目作为图形化控制器与 AI 服务桥梁，与底层 ART 运行时和 Android 系统形成紧密的端侧闭环：

### 1. 系统协同全景

```text
  ┌─────────────────────────────────────────────────────────────┐
  │           PC 端 AI 宿主 (Cursor / Claude / Antigravity)      │
  └──────────────────────────────┬──────────────────────────────┘
                                 │ ADB 端口转发 (adb forward tcp:8080 tcp:8080)
                                 │ 或局域网 SSE (Server-Sent Events)
                                 ▼
┌────────────────────────────────────────────────────────────────────────┐
│                   Dexforge App (GUI 控制台 + 内置 MCP Server)          │
│  ┌───────────────────────┬───────────────────┬──────────────────────┐  │
│  │ 目标应用管理 (Apps)    │ 策略与任务配置    │ 任务监控与事件日志   │  │
│  │ 产物归档与导出        │ 运行时环境检测    │ MCP 连接与调用审计   │  │
│  └───────────────────────┴───────────────────┴──────────────────────┘  │
│  ┌──────────────────────────────────────────────────────────────────┐  │
│  │    内置 Ktor MCP Server (Tools: list/start/status, Resources)    │  │
│  └──────────────────────────────────────────────────────────────────┘  │
└───────────────────────────────────┬────────────────────────────────────┘
                                    │ 调用 / 监听
┌───────────────────────────────────▼────────────────────────────────────┐
│                  核心业务与协议层 (Core & Domain)                       │
│  ┌────────────────────────┬──────────────────────┬──────────────────┐  │
│  │ TaskProtocolEngine     │ PolicyManager        │ ProcessLauncher  │  │
│  │ (task/manifest/events) │ (no-dexopt 管理)     │ (Root 提权拉起)   │  │
│  └────────────────────────┴──────────────────────┴──────────────────┘  │
└───────────────────────────────────┬────────────────────────────────────┘
                                    │ Root I/O & IPC
┌───────────────────────────────────▼────────────────────────────────────┐
│                    底层文件协议与 Android 系统交互                       │
│  ├─ 策略配置注入:   /data/misc/installd/dexforge-no-dexopt.list        │
│  ├─ 任务配置注入:   /data/data/<pkg>/dexforge/config.json (Chown UID)  │
│  ├─ 状态与产物输出: /data/local/tmp/dexforge-output/tasks/<task_id>/   │
│  │                  ├─ manifest.json / checkpoint.json / events.jsonl  │
│  │                  └─ artifacts/{dex, patched}/dex_<id>.dex           │
│  └─ 目标进程生命周期: am force-stop <pkg> / am start <pkg>/<activity>    │
└────────────────────────────────────────────────────────────────────────┘
```

### 2. 六大核心能力设计

1. **目标应用发现与环境合规检测（Target & Environment）**
    - **环境探针**：自动检测设备是否刷入定制 ART 运行时、Root 提权能力（`libsu`）以及 `/data/local/tmp/` 读写权限；
    - **应用解析**：分析已安装应用的 PackageInfo、UID/GID、主 Activity 与加固壳特征，基于 `arsc-lib` 提取 Manifest 清单。
2. **策略管理（Policy Engine）**
    - **`no-dexopt` 白名单**：管理 `/data/misc/installd/dexforge-no-dexopt.list`，为目标应用禁用 AOT 预编译，确保运行时维持原始 Dex/解释执行状态；
    - **状态校验**：通过 `dumpsys package` 验证目标应用的当前编译滤镜（Compiler Filter）。
3. **任务配置构造与特权注入（Task Injection & Orchestration）**
    - **TaskConfig 构造**：严格遵循 Protocol V1 构造 `task.json` 规范配置（阶段控制 `stages: "discover" | "restore"`、内存扫描参数、超时控制等）；
    - **特权写入与赋权**：通过 Root 写入目标目录（如 `/data/data/<package>/dexforge/config.json`），并执行 `chown` 与 `chmod` 赋予目标应用 UID
      读取权限。
4. **目标生命周期驱动（Process Lifecycle Controller）**
    - **受控冷启动**：执行 `am force-stop` 清理旧进程，随后拉起入口 Activity 触发目标进程进入 `ActivityThread app-bind`；
    - **运行状态跟踪**：跟踪进程 PID 变化与存活状态，感知应用闪退与异常退出。
5. **协议文件实时监听与可视化（Task Monitor & Stream Parser）**
    - **状态快照**：持续解析 `manifest.json`，呈现阶段（Discover / Restore）、状态（running / paused / completed / failed）及 DEX 列表；
    - **游标进度**：解析 `checkpoint.json`，展示 Class / Method 恢复进度与 Attempt 轮次；
    - **流式诊断日志**：动态解析 `events.jsonl`，提供类似 Logcat 的事件日志终端，实时滚动查看恢复细节与错误原因。
6. **DEX 产物管理与导出（Artifacts & Post-processing）**
    - **一致性校验**：根据 `manifest.json` 校验 `artifacts/dex/` 和 `artifacts/patched/` 中 DEX 文件的字节大小与 SHA-256 摘要；
    - **分析与导出**：支持将脱壳还原后的 DEX 导出至公共目录（`/sdcard/Download/Dexforge/`），或借助 `arsc-lib` 提供重组打包支持。

---

## 🤖 内置 MCP Server：AI 驱动自动化逆向

Dexforge 采用 **端侧嵌入式轻量 MCP Server（方案 A）** 架构。通过将 Android 端的核心脱壳与分析能力转化为大模型可理解的标准接口，使 AI Agent
能够直接操控手机完成繁琐的逆向工作流。

### 1. 通信架构与连接方式

- **协议栈**：基于应用内置的 **Ktor 3.x** 实现，遵循官方 **Model Context Protocol (JSON-RPC 2.0 over SSE)** 规范；
- **连接通道**：
    1. **ADB 端口转发（推荐）**：通过 USB 连接后执行 `adb forward tcp:8080 tcp:8080`；
    2. **局域网 Wi-Fi 直连**：手机与电脑处于同一局域网下，直接连接 `http://<手机IP>:8080/sse`。

### 2. MCP 接口能力清单

| 类别         | 接口名称                         | 参数示例                                   | 说明                                                                   |
|:-------------|:---------------------------------|:-------------------------------------------|:-----------------------------------------------------------------------|
| **Tool**     | `get_engine_status`              | 无                                         | 获取当前设备定制 ART 兼容性、Root 提权及工作目录状态                   |
| **Tool**     | `list_installed_apps`            | `keyword`, `is_system`                     | 检索已安装应用，返回包名、应用名、UID 及加固壳检测结果                 |
| **Tool**     | `apply_policy`                   | `package_name`, `enable_no_dexopt`         | 一键配置目标应用的 `no-dexopt` 白名单并清理旧缓存                      |
| **Tool**     | `start_task`                     | `package_name`, `stages`, `max_runtime_ms` | 构造规范 `task.json` 注入到应用私有目录并冷启动拉起进程                |
| **Tool**     | `get_task_status`                | `task_id`                                  | 读取任务状态快照（`manifest.json`）与恢复进度游标（`checkpoint.json`） |
| **Tool**     | `export_artifacts`               | `task_id`, `destination_dir`               | 校验并将恢复生成的 `patched/*.dex` 导出至指定目录                      |
| **Resource** | `dexforge://tasks/{id}/events`   | `task_id`                                  | 实时流式读取任务的诊断事件与异常日志（`events.jsonl`）                 |
| **Resource** | `dexforge://apps/{pkg}/manifest` | `package_name`                             | 读取并展示目标应用由 `arsc-lib` 提取的 `AndroidManifest.xml`           |

### 3. PC 端 AI 宿主接入配置（以 Claude Desktop / Cursor 为例）

在 PC 端 MCP 配置文件（如 `claude_desktop_config.json` 或 `.cursor/mcp.json`）中添加如下配置：

```json
{
  "mcpServers": {
    "dexforge": {
      "url": "http://localhost:8080/sse"
    }
  }
}
```

配置后，只需在 AI 对话框中输入：
> *“帮我分析手机上的应用 `com.example.app`，开启 no-dexopt 并通过 DexForge 还原它的 DEX，完成后告诉我主 Application 的入口类。”*

AI 将自动完成工具链调度与结果分析。

---

## 🏗️ 架构设计与模块分层

项目严格遵循多模块架构（Multi-Module Architecture）与关注点分离原则：

```
dexforge/
├── app/
│   └── dexforge                  # 主应用壳模块（Application、Activity、DI Graph、初始分流）
├── feature/                      # 业务特性模块
│   ├── apps                      # 核心功能：目标应用列表检索、筛选与交互
│   ├── settings                  # 系统设置：主题外观、特权模式、调试选项
│   ├── tutorial                  # 引导流程：初次运行向导、电池优化白名单、权限检查
│   └── mcp                       # AI 协同：Ktor MCP SSE Server 与 Tools/Resources 注册
├── data/                         # 数据持久化与业务领域层
│   ├── models                    # 基础实体模型（AppInfo、Theme、Task 等）
│   ├── database                  # Room 数据库与 DAO 实现（应用元数据缓存）
│   ├── datastore                 # Preferences DataStore（偏好设置与序列化）
│   ├── core                      # 仓储实现（Repository）与内存数据缓存
│   └── domain                    # 领域用例层（Interactors / Observers）
├── platform/                     # 平台与系统底层集成
│   ├── android                   # 系统兼容层（PM/AM/AppOpsCompat、RootAccess、APK 解析）
│   └── hidden-api                # 编译期系统隐藏 API 存根（Stubs）
├── framework/                    # 基础框架与共享组件
│   ├── designsystem              # Compose 主题规范、色彩方案、Typography 与通用组件
│   ├── routing                   # Circuit 路由契约定义（Screen）
│   ├── imageloading              # Coil 3 图标定制加载器（AppIconLoader 适配）
│   └── common                    # 协程调度、国际化字符串、加解密工具、文件扩展
├── thirdparty/                   # 第三方内联库
│   ├── arsc-lib                  # REAndroid 资源与 APK 模块编解码引擎
│   └── mutator                   # 状态突变流（Flow Mutation）管理工具
└── build-logic/                  # 约定插件体系（Convention Plugins，统一构建配置）
```

---

## 🛠️ 技术栈总览

| 维度             | 技术选型                            | 说明                                        |
|:-----------------|:------------------------------------|:--------------------------------------------|
| **编程语言**     | Kotlin 2.4+ / Java 21               | 启用现代协程与序列化特性                    |
| **构建系统**     | Gradle 9.3+ / AGP 9.3+              | 包含类型安全访问器与共享 Convention Plugins |
| **SDK 版本**     | Compile / Target SDK 37, Min SDK 24 | 面向现代 Android 系统标准                   |
| **UI 框架**      | Jetpack Compose / Material 3        | 声明式 UI，自适应窗口布局                   |
| **应用架构**     | Slack Circuit (0.36+)               | 单向数据流、Presenter 与 UI 分离            |
| **依赖注入**     | Metro (dev.zacsweers.metro)         | 纯 Kotlin 编译期轻量级 DI                   |
| **本地存储**     | Room (2.8+) + DataStore (1.2+)      | 响应式 Flow 数据流与高效序列化              |
| **端侧 AI 协议** | Ktor (3.5+) + MCP (SSE)             | 轻量级嵌入式 Model Context Protocol 服务端  |
| **系统特权**     | libsu (6.0+) + HiddenApiBypass      | Root 提权与隐藏 API 豁免                    |
| **二进制与资源** | arsc-lib (REAndroid)                | APK / ARSC / AndroidBinXml 解析与修改       |
| **异步流处理**   | Kotlinx Coroutines & Flow           | 异步并发与响应式状态                        |

---

## 🗺️ 实施演进路线（Milestones）

| 阶段                               | 目标方向                                        | 重点产出                                                                                    |
|:-----------------------------------|:------------------------------------------------|:--------------------------------------------------------------------------------------------|
| **M1: 协议与模型定义**             | 在 `data:models` / `data:core` 中对接 Task 协议 | 定义 `TaskConfig`、`TaskManifest`、`TaskEvent` 等实体，完善规范化 JSON 序列化与校验         |
| **M2: Root 策略与注入管道**        | 实现 `no-dexopt` 管理与配置文件提权写入服务     | `PolicyManager`（读写 no-dexopt.list）、`ConfigInjector`（私有目录创建配置并 chown）        |
| **M3: 任务控制与监控 UI**          | 新增任务创建弹窗与实时监控界面                  | `TaskConfigSheet`（配置参数）、`TaskMonitorScreen`（状态指示、DEX 列表、events 实时日志流） |
| **M4: 产物浏览与导出**             | 任务历史与产物管理模块                          | `ArtifactsScreen`（产物树浏览、哈希校验、一键导出公共存储）                                 |
| **M5: 内置 MCP Server 与 AI 协同** | 端侧嵌入式 MCP 服务开发                         | `feature:mcp` 模块，实现基于 Ktor 的 SSE 服务，注册脱壳与分析 Tools，打通 PC AI 自动化      |

---

## 🚀 构建与运行

### 1. 环境准备

- **JDK**：OpenJDK 21 或兼容版本（可通过 Foojay 自动解析）
- **Android SDK**：API Level 37（Android 15+）
- **开发设备**：推荐已获取 Root 权限的测试机或刷入定制 ART 运行时的实验设备（如小米 9 Pro `crux`）

### 2. 构建命令

使用根目录自带的 Gradle Wrapper 执行：

```bash
# 构建所有模块 Debug APK
./gradlew :app:dexforge:assembleDebug

# 构建并直接安装到已连接设备
./gradlew :app:dexforge:installDebug

# 运行所有模块的 JVM 单元测试
./gradlew test

# 执行代码风格与 Android Lint 检查
./gradlew lint
```

---

## 🔗 生态配套体系

本客户端设计与 **DexForge AOSP ART 工作区**无缝对接：

- **底层引擎源码**：定制版 Android 11 / AOSP ART 运行环境（`aosp-r48/art/runtime/dexforge/`）；
- **主机端自动化**：V2 CLI 工具链（`scripts/v2/dexforge`），用于驱动脱壳构建、样本批量调度与离线分析；
- **交互协议**：遵从完整的 Task 规范（包括 `task.json`、`manifest.json`、`checkpoint.json`、`events.jsonl`）。
