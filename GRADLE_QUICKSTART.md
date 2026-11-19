# Gradle 快速开始指南

## 🎯 一分钟上手

### 构建项目
```bash
./gradlew build
```

### 运行应用
```bash
./gradlew bootRun
```

### 清理项目
```bash
./gradlew clean
```

## 📚 常用命令速查表

| 任务 | 命令 |
|------|------|
| 构建（不含测试） | `./gradlew build` |
| 编译代码 | `./gradlew compileKotlin` |
| 运行测试 | `./gradlew test` ⚠️ 暂时禁用 |
| 打包 JAR | `./gradlew jar` |
| 打包可执行 JAR | `./gradlew bootJar` |
| 运行应用 | `./gradlew bootRun` |
| 查看依赖 | `./gradlew dependencies` |
| 查看特定依赖 | `./gradlew dependencies --configuration runtimeClasspath` |
| 清理 + 构建 | `./gradlew clean build` |

## 🔧 配置文件说明

- **build.gradle.kts** - 主构建脚本（Kotlin DSL）
- **settings.gradle.kts** - 项目设置
- **gradle/wrapper/** - Gradle Wrapper 文件

## ⚙️ 技术栈版本

- Kotlin: 2.3.21
- Spring Boot: 4.0.3
- Java: 21
- Gradle: 8.14.3

## 📦 仓库配置

项目使用以下 Maven 仓库：
1. `mavenLocal()` - 本地仓库（用于 SNAPSHOT 依赖）
2. `mavenCentral()` - Maven 中央仓库

## 💡 提示

- 首次运行会自动下载 Gradle 8.14.3
- 后续构建会使用缓存，速度更快
- IntelliJ IDEA 会自动识别 Gradle 项目
- 可以使用 `./gradlew tasks` 查看所有可用任务

## ⚠️ 注意事项

- 测试暂时被禁用，因为 JUnit 版本兼容性问题
- SNAPSHOT 依赖需要从本地 Maven 仓库获取
- 建议使用 `--no-daemon` 参数在 CI 环境中运行
