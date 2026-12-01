# Domain 模块 - 快速使用指南

## 📦 发布信息

```
Group ID:    xyz.nietongxue
Artifact ID: cfood_domain
Version:     0.1.0-SNAPSHOT
Type:        JAR (215KB)
```

## 🚀 快速开始

### 在 Gradle 项目中使用

```kotlin
// build.gradle.kts
repositories {
    mavenLocal()  // 必须添加
    mavenCentral()
}

dependencies {
    implementation("xyz.nietongxue:cfood_domain:0.1.0-SNAPSHOT")
}
```

### 在 Maven 项目中使用

```xml
<dependency>
    <groupId>xyz.nietongxue</groupId>
    <artifactId>cfood_domain</artifactId>
    <version>0.1.0-SNAPSHOT</version>
</dependency>
```

## 💻 代码示例

```kotlin
import xyz.nietongxue.cfood.World

fun main() {
    // 创建 World 实例(所有服务的容器)
    val world = World()
    
    // 直接使用服务
    world.productService.products.add(...)
    world.orderService.accept(order)
    world.tick()
}
```

## 🔧 重新打包发布

```bash
# 清理、构建并发布到本地 Maven 仓库
./gradlew :domain:clean :domain:build :domain:publishToMavenLocal
```

## 📍 本地文件位置

- **JAR 包**: `~/.m2/repository/xyz/nietongxue/cfood_domain/0.1.0-SNAPSHOT/cfood_domain-0.1.0-SNAPSHOT.jar`
- **POM 文件**: `~/.m2/repository/xyz/nietongxue/cfood_domain/0.1.0-SNAPSHOT/cfood_domain-0.1.0-SNAPSHOT.pom`

## ✨ 特性

- ✅ 零 Spring 依赖
- ✅ 纯 Kotlin 领域逻辑
- ✅ 易于测试和复用
- ✅ 自动管理传递依赖

## 📚 更多信息

- [架构说明](ARCHITECTURE.md) - 了解 World Bean 容器设计
- [发布说明](PUBLISH.md) - 详细的发布和使用文档
