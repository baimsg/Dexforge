# 仓库指南（Repository Guidelines）

## 项目结构与模块组织

Dexforge 是一个多模块 Android/Kotlin 项目。应用入口位于
`app/dexforge`。面向用户的模块位于 `feature/`（`apps`、`settings` 和
`tutorial`）；业务与持久化代码位于 `data/`；可复用的 UI 和基础设施位于
`framework/`；Android/平台集成位于 `platform/`；第三方库位于
`thirdparty/`。约定插件和共享 Gradle 逻辑放在 `build-logic/`。依赖及版本
统一维护在 `gradle/libs.versions.toml`。生产代码和资源放在各模块的
`src/main`，JVM 测试放在 `src/test`，设备测试放在 `src/androidTest`。

## 构建、测试与开发命令

使用仓库中已提交的 Gradle wrapper，并在仓库根目录执行以下命令：

- `./gradlew assembleDebug` — 构建所有模块的 Debug 产物。
- `./gradlew :app:dexforge:assembleDebug` — 仅构建应用 APK。
- `./gradlew :app:dexforge:installDebug` — 将 Debug APK 安装到已连接的设备或模拟器。
- `./gradlew test` — 执行所有模块的 JVM 单元测试。
- `./gradlew connectedDebugAndroidTest` — 在已连接的设备上执行 instrumentation 测试。
- `./gradlew lint` — 执行 Android Lint 检查。

执行 Gradle 前，请确保 Android SDK 已配置，并使用兼容的 JDK。

## 编码风格与命名约定

遵循仓库配置的 Kotlin `official` 风格，使用四个空格缩进。包名使用小写；
类和 Composable 使用 `PascalCase`；函数和属性使用 `camelCase`；Android
资源名使用 `snake_case`。优先复用现有约定插件和版本目录别名，避免重复
Gradle 配置或硬编码依赖版本。

## 测试规范

单元测试类使用 `*Test` 后缀，instrumentation 测试类使用 `*AndroidTest` 后缀。
测试应覆盖可观察行为，修复缺陷时补充针对性的回归测试。仓库目前未配置
统一的覆盖率门槛；本地先执行最相关的测试任务，提交 Pull Request 前再执行
`./gradlew test`。

## 提交与 Pull Request 规范

完成代码或文档修改后，**严禁自动执行 `git commit`**；必须将改动保留在工作区供用户审核，待用户审核确认并明确要求提交后，再按规范执行提交。
近期提交使用简洁的 Conventional 前缀，例如 `feat:`、`fix:` 和 `refactor:`；
提交主题应简短，并描述一个独立的逻辑变更。Pull Request 应说明变更内容和
受影响模块，列出验证命令，必要时关联 Issue；涉及 UI 的变更应附截图或录屏。
不要将生成文件和无关的格式化修改混入 diff。

## 安全与配置提示

不要提交签名密钥、凭据、`local.properties` 或生成的构建产物。新增依赖和
仓库声明应仔细审核；机器相关配置应放在本地或未跟踪文件中。
