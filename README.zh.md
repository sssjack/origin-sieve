# OriginSieve

**配置值没变，也能发现 Spring Boot 的配置被别的来源接管。**

[English](README.md) · [简体中文](README.zh.md) · [日本語](README.ja.md) | [在线演示](https://sssjack.github.io/origin-sieve/?lang=zh) · [下载 v0.1.0](https://github.com/sssjack/origin-sieve/releases/tag/v0.1.0) · [同类工具对比](docs/comparison.md) · [MIT 许可证](LICENSE)

昨天，`demo.mode` 取自 `application-prod.properties`。今天，部署脚本多传了一个环境变量，值刚好一样。看配置值没有差异，但下次再改文件就不会生效了。OriginSieve 在启动业务应用之前，对比两个本地启动场景，找出最终生效的来源、被覆盖的来源，还能把“这个键必须来自这个文件”设为 CI 放行条件。

![OriginSieve 报告查看器中的配置对比](https://sssjack.github.io/origin-sieve/preview.zh.png)

[在官网打开原图](https://sssjack.github.io/origin-sieve/preview.zh.png)

## 先跑一个应该失败的例子

准备 **JDK 21 和 Maven 3.9**，在源码根目录执行：

```sh
mvn clean verify
java -jar target/origin-sieve.jar compare examples/before.json examples/after.json
java -jar target/origin-sieve.jar compare examples/before.json examples/drift.json
```

最后一条命令**应该失败**。看 `demo.mode`：文本没变，生效来源却从文件变成了环境变量。因为候选场景要求该键必须来自指定文件，CI 会收到非零退出码。报告里不会打印被比较的值。示例的关键行是 `SOURCE_CHANGED`、`valueChanged: false`、`file:application-prod.properties`（第 2 行）→ `env`。再把命令中的 `drift.json` 换成 `missing.json`，会得到 `UNKNOWN` 和 `MISSING_REQUIRED_FILE`，而不是一份“看起来没问题”的空报告。

**不想编译？** 到[发布页](https://github.com/sssjack/origin-sieve/releases/tag/v0.1.0)选择[独立 JAR](https://github.com/sssjack/origin-sieve/releases/download/v0.1.0/origin-sieve-0.1.0.jar)（需自备 Java），或选内含 Java 运行时的安装包：Linux x64 用 `.deb`，Windows x64 用 `.msi`，macOS 按芯片选 arm64 或 x64 的 `.pkg`。[示例 ZIP](https://github.com/sssjack/origin-sieve/releases/download/v0.1.0/origin-sieve-0.1.0-examples.zip) 需另外下载，解压后请确认当前目录下有 `examples/before.json`。按发布页的 `SHA256SUMS` 核对下载文件：macOS 可用 `shasum -a 256 文件名`，PowerShell 用 `Get-FileHash 文件名 -Algorithm SHA256`。安装包未签名，macOS 包也未公证；受管设备若要求签名，请使用获准的源码构建流程，不要关闭安全防护。

Linux/macOS 安装后可把命令里的 `java -jar target/origin-sieve.jar` 替换为 `origin-sieve`。Windows PowerShell 示例：`& "$env:LOCALAPPDATA\OriginSieve\origin-sieve.exe" compare examples/before.json examples/after.json`。单独下载的 JAR 请用实际文件名。

## 怎样描述一次启动

把清单放在配置文件旁边。路径以**清单目录**为准，不取决于运行命令的目录。可从[完整示例](examples/)复制一对清单开始：

```json
{
  "files": ["application.properties"],
  "profiles": ["prod"],
  "env": {},
  "cli": {},
  "watch": ["demo.mode"],
  "expect": {"demo.mode": "file:application-prod.properties"}
}
```

- **`files`**：按顺序列出本地 `.properties`、`.yaml` 或 `.yml`。默认必须存在，前缀 `optional:` 表示可选。按 profile 推导的变体文件不强制存在；若生产变体缺失就应拦截，请显式列出。
- **`profiles`、`env`、`cli`**：指定启用的 profile、模拟环境变量和模拟命令行参数。例如 `env` 中写 `DEMO_MODE`，`cli` 中写 `demo.mode`。不会用当前机器的环境变量或 JVM 系统属性补全场景。
- **`watch`**：两份清单使用相同的非空键列表，键按规范形式填写，只跟踪标量。**`expect`**：只检查候选场景（第二份清单），来源可写 `file:相对路径`、`env` 或 `cli`。没设来源规则时，发现变化不等于判定失败。

## 退出码与 CI

| 退出码 | 含义 | 怎么处理 |
|---:|---|---|
| 0 | 已比对，来源规则通过或未设置。 | 仍可检查报告中的变化。 |
| 1 | 已比对，至少一条候选来源规则未满足。 | 核对生效来源和被覆盖来源，再决定改配置还是改规则。 |
| 2 | 无法可靠判断，例如必需文件缺失、清单无效或含不支持的配置。 | 修复输入后重试，不能当作“没有变化”。 |

在 CI 中把比较命令放在**独立步骤**，不要用管道让格式化命令掩盖退出码。命令末尾加 `> report.json` 即可保存结果。运行 `python3 -m http.server 8000 --bind 127.0.0.1 --directory site`，打开[本地查看器](http://127.0.0.1:8000/)，选择报告。网页只在浏览器里读取文件，不代替 Java 引擎计算。部署网页时只发布 **`site/`**，不要把源码根目录、清单或真实报告暴露给静态服务器。


### 怎样复测

v0.1.0 在 Linux / JDK 21 上从干净目录构建，26 项 Maven 测试全部通过（23 项输入或引擎测试、3 项对照启动）。`mvn test` 会在三个独立 JVM 中启动最小 Spring 应用作为对照；每个场景检查三个键的实际值和来源顺序。要把打包后的 CLI 当作黑盒独立验证，在 PATH 中准备 JDK 21、Python 3.8+，再运行 `python3 qa/verify_cli.py target/origin-sieve.jar`。[打包与发布流程](scripts/README.md) · [验收测试的范围](qa/README.md) · [原生包构建、安装检查工作流](.github/workflows/build.yml)。

### GitHub Actions 示例

以下两个 step 假设已经检出本项目并设置了 Java。把第二步的示例路径换成自己的测试清单，保留命令的退出码。只跑单元测试用 `mvn test`；`mvn clean verify` 还会打包 JAR。首次构建需要联网下载依赖，算配置结果时不需要联网。

```yaml
# .github/workflows/preflight.yml (steps, after checkout and Java setup)
- name: Build and test OriginSieve
  run: mvn --batch-mode clean verify
- name: Check candidate configuration
  run: java -jar target/origin-sieve.jar compare examples/before.json examples/after.json > report.json
```

Windows PowerShell 5.1 默认重定向可能生成 UTF-16 文件。可改用 `cmd /d /c "java -jar target/origin-sieve.jar compare examples/before.json examples/after.json > report.json"` 保存为查看器识别的 UTF-8 报告。

在自己的 fork 中，进入 **Settings → Pages → Build and deployment → Source**，选择 **GitHub Actions**。[Pages 工作流](.github/workflows/pages.yml)发布的是静态查看器，不会把 Java 引擎部署成在线服务。

## 能判断什么，不能判断什么

- 支持范围内的本地输入由 **Spring Boot 4.2.1 ConfigData** 处理，包含 profile 文件和简单的相对路径导入。不会启动业务应用、实例化 Bean 或加载应用自定义扩展。生产使用其他 Boot 版本时，不保证结果完全一致。
- 占位符、SpEL、第三方配置加载器、远程导入、Config Server、分组位置和 profile 组等不在支持范围内。它也不是完整的启动模拟器或 `@ConfigurationProperties` 类型绑定器。依赖运行时行为时，应用集成测试或 Actuator 更合适。
- “同一来源”按相对文件名和文档序号判断；环境变量和命令行分别归为 `env` 和 `cli`。同一文档内仅行号变化不算换源，两个环境变量别名之间的切换也不会被识别为换源。两份清单即使来自不同根目录，只要相对文件名和文档序号相同，也会被视为同一逻辑来源。
- 报告不输出配置值、值的哈希或绝对路径，但键名、相对文件名、行号、来源及“值是否相同”仍可能敏感。公开演示请用虚构输入，真实清单和报告保留在本地或受控 CI 内。运行时会在本机临时目录暂存配置快照。

## 什么时候选别的工具

要确认**正在运行的应用**实际取了什么配置，用 [Actuator](https://docs.spring.io/spring-boot/api/rest/actuator/env.html)；要在 IDE 里并排编辑多个 profile，用 [Spring Profile Editor](https://github.com/cinari4/spring-profile-editor-docs)；要比较 Config Server 不同标签或 profile 的响应，用 [Intuit Config Inspector](https://github.com/intuit/intuit-spring-cloud-config-inspector)。如果输入来自本地、目的是让 CI 在启动前检查**到底谁覆盖了谁**，再选 OriginSieve。

[工具对比与需求出处](docs/comparison.md)列出了 Actuator、Spring Profile Editor、Intuit Config Inspector 各自适用的场景，以及 [Spring Boot #53249](https://github.com/spring-projects/spring-boot/issues/53249) 的背景。本项目独立维护，不是 Spring 官方补丁。
