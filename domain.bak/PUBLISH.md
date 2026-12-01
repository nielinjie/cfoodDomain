# Domain 模块发布说明

## 发布信息

- **Group ID**: `xyz.nietongxue`
- **Artifact ID**: `cfood_domain`
- **Version**: `0.1.0-SNAPSHOT`
- **Packaging**: JAR

## 本地 Maven 仓库位置

```
~/.m2/repository/xyz/nietongxue/cfood_domain/0.1.0-SNAPSHOT/
```

包含文件:
- `cfood_domain-0.1.0-SNAPSHOT.jar` - 主 JAR 包 (215KB)
- `cfood_domain-0.1.0-SNAPSHOT.pom` - Maven POM 文件(包含依赖信息)
- `cfood_domain-0.1.0-SNAPSHOT.module` - Gradle Module Metadata
- `maven-metadata-local.xml` - Maven 元数据

## 在其他项目中使用

### Maven 项目

在 `pom.xml` 中添加依赖:

```xml
<dependency>
    <groupId>xyz.nietongxue</groupId>
    <artifactId>cfood_domain</artifactId>
    <version>0.1.0-SNAPSHOT</version>
</dependency>
```

确保配置了本地 Maven 仓库:

```xml
<repositories>
    <repository>
        <id>local-repo</id>
        <url>file://${user.home}/.m2/repository</url>
    </repository>
</repositories>
```

### Gradle 项目 (Groovy DSL)

在 `build.gradle` 中添加:

```groovy
repositories {
    mavenLocal()
    mavenCentral()
}

dependencies {
    implementation 'xyz.nietongxue:cfood_domain:0.1.0-SNAPSHOT'
}
```

### Gradle 项目 (Kotlin DSL)

在 `build.gradle.kts` 中添加:

```kotlin
repositories {
    mavenLocal()
    mavenCentral()
}

dependencies {
    implementation("xyz.nietongxue:cfood_domain:0.1.0-SNAPSHOT")
}
```

## 传递依赖

该模块依赖以下库(会自动引入):

- `xyz.nietongxue:common2.core:6.0.0-SNAPSHOT`
- `xyz.nietongxue:common2.json:6.0.0-SNAPSHOT`
- `org.jetbrains.kotlin:kotlin-stdlib:2.2.21`
- `com.github.ben-manes.caffeine:caffeine:3.1.8`
- `org.slf4j:slf4j-api:2.0.17`

## 重新发布

当代码更新后,运行以下命令重新打包并发布:

```bash
./gradlew :domain:clean :domain:build :domain:publishToMavenLocal
```

## 使用示例

```kotlin
import xyz.nietongxue.cfood.World

fun main() {
    // 创建 World 实例(Bean 容器)
    val world = World()
    
    // 访问服务
    val productService = world.productService
    val orderService = world.orderService
    
    // 使用服务...
}
```

## 注意事项

1. **SNAPSHOT 版本**: 当前是 SNAPSHOT 版本,适合开发测试使用
2. **无 Spring 依赖**: 该模块不依赖 Spring,可以在任何 Kotlin/Java 项目中使用
3. **纯领域逻辑**: 只包含业务逻辑,不包含 Web、数据库等基础设施代码
4. **World 作为 Bean 容器**: 所有服务通过 World 类管理和访问

## JAR 内容结构

```
cfood_domain-0.1.0-SNAPSHOT.jar
├── META-INF/
│   └── MANIFEST.MF
└── xyz/nietongxue/cfood/
    ├── action/          # Action 相关类
    ├── carry/           # Carry 相关类
    ├── events/          # 事件相关类
    ├── facility/        # 设施相关类
    ├── logistic/        # 物流相关类
    ├── move/            # 移动相关类
    ├── operation/       # 操作相关类
    ├── path/            # 路径相关类
    ├── patron/          # Patron 相关类
    ├── staff/           # 员工相关类
    ├── station/         # 站点相关类
    ├── map/             # 地图相关类
    ├── World.class      # 核心 Bean 容器
    └── ...              # 其他领域类
```
