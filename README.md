# Antiers

Antiers 是客户端 PvP 段位显示模组  从 Antiers 排行榜同步数据并在玩家名字和 Tab 列表中显示段位

## 安装

将通用版 JAR 放进游戏的 `mods` 目录  不要同时安装完整版或旧的分平台兼容包

通用版目标范围为 Minecraft 1.20 至 26.4  包含 Fabric 和 Forge 及 NeoForge 的加载入口  Forbric 以 26.2 为兼容目标  版本范围不代表所有组合都完成了游戏内测试

Fabric 需要对应游戏版本的 Ukulib 和 Fabric API  Forbric 使用 Fabric 入口时安装相同前置  NeoForge 通用版可选装对应版本的 Ukulib  没有对应包的旧版 NeoForge 和 Forge 使用原生界面  26.4 完整版需要 Ukulib 2.3 系列

## 客户端指令

在聊天栏输入指令并回车  所有指令均可将 `/antiers` 简写为 `/at`

| 指令 | 功能 |
| --- | --- |
| `/antiers` | 打开图形设置和玩家查询入口 |
| `/at help` | 显示指令帮助 |
| `/at Fox2021` | 按名称或 UUID 查询玩家段位和积分 |
| `/at player help` | 查询和指令重名的玩家 |
| `/at mode list` | 列出可用模式 |
| `/at mode Sword` | 选择模式 |
| `/at toggle` | 切换总开关 |
| `/at name` 和 `/at tab` | 分别切换头顶和玩家列表段位 |
| `/at retired` 和 `/at icons` | 分别切换退役段位和模式图标 |
| `/at highest` | 切换最高段位显示策略 |
| `/at refresh` | 从排行榜刷新数据 |
| `/at reload` | 从本地重新读取配置 |

通用版配置保存在 `config/antiers-compat.properties`  修改后使用 `/at reload` 立即生效

| 配置 | 默认值 | 用途 |
| --- | --- | --- |
| `enabled` | `true` | 总开关 |
| `showIcons` | `true` | 显示模式图标 |
| `highest` | `fallback` | 可选 fallback 和 always 及 never |
| `mode` | `Vanilla` | 优先显示的模式  当前模式没有段位时采用最高段位 |
| `showRetired` | `true` | 显示退役段位 |
| `showTab` | `true` | 显示 Tab 段位 |
| `showNames` | `true` | 显示玩家名字上的段位 |

## 构建

使用 JDK 25  如果机器安装了多个 JDK 请先将 `JAVA_HOME` 指向 JDK 25

```powershell
.\gradlew.bat build
```

Linux 和 macOS 使用 `./gradlew build`  输出为 `build/libs/antiers-universal-1.20-26.4.jar`

默认构建只编译通用版并检查生成的 JAR  包括加载器元数据和接口选择  不启动 Minecraft

可选的 26.4 完整版提供图形设置和玩家查询  使用独立的 Gradle 构建  输出在 `full/build/libs`

```powershell
.\gradlew.bat -p full :fabric:build :neoforge:build
```

## 项目结构

| 目录 | 内容 |
| --- | --- |
| `universal/src/main` | 通用客户端逻辑和各加载器的元数据 |
| `universal/src/tools` | 构建时生成各版本所需的方法映射和加载入口 |
| `universal/src/test` | 通用包结构和接口选择测试 |
| `shared/src/main` | 两个版本共用的排行榜接口和图标 |
| `full` | 26.4 完整版的公共代码与 Fabric 和 NeoForge 入口 |
| `gradle` | Wrapper 和仓库配置及通用版依赖校验清单 |

## 下载和缓存

Gradle Wrapper 使用华为云镜像并校验 Gradle 官方 SHA256  通用版优先复用已校验的本地缓存  缺失时从阿里云和华为云或 BMCLAPI 下载  失败或校验不通过时尝试下一个来源  最后尝试官方源

使用 `-PofficialOnly` 跳过依赖镜像  该参数不改变 Wrapper 自身的下载地址  缓存齐全后可以使用 `--offline` 构建

通用版的直接依赖和 SHA256 记录在 `gradle/universal-dependencies.txt`  客户端版本和校验值位于 `gradle/dependencies.gradle.kts`  完整版插件和 Maven 仓库位于 `gradle/full-repositories.settings.gradle.kts`

## 来源与许可证

保留 AnTierList 仓库的 [MIT 许可证](LICENSE)  本项目包含来自 [TierTagger](https://github.com/uku3lig/TierTagger/tree/2a843cfb8f94ed3da67997673fb189314b359e86) 的源码和资源  原有版权声明和 MPL 2.0 条款见 [LICENSES/MPL-2.0.txt](LICENSES/MPL-2.0.txt)  原有 MPL 文件及其修改保留该许可
