plugins {
    kotlin("multiplatform")
    kotlin("plugin.serialization")
}

group = "xyz.nietongxue"
version = "0.1.0-SNAPSHOT"

kotlin {
    js(IR) {
        browser {
            binaries.executable()
            generateTypeScriptDefinitions()
            // 启用 source map 以支持调试
            commonWebpackConfig {
                sourceMaps = true
            }
        }
        
        nodejs {
            binaries.executable()
        }
        
        // 配置编译器选项
        compilations.all {
            compileTaskProvider.configure {
                compilerOptions {
                    freeCompilerArgs.addAll(
                        "-Xcontext-parameters",
                        "-opt-in=kotlin.js.ExperimentalJsExport",  // 允许使用 @JsExport
                        "-Xes-long-as-bigint"  // 将 Long 类型导出为 bigint
                    )
                }
            }
        }
    }
    
    sourceSets {
        val commonMain by getting {
            dependencies {
                // 公共依赖
            }
        }
        val jsMain by getting {
            kotlin.srcDir("src/main/kotlin")
            dependencies {
                implementation(kotlin("stdlib-js"))
                implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.9.0")
            }
        }
        val jsTest by getting {
            kotlin.srcDir("src/test/kotlin")
            dependencies {
                implementation(kotlin("test-js"))
            }
        }
    }
}

repositories {
    mavenLocal()
    mavenCentral()
}

// 配置 JS 编译选项
tasks.withType<org.jetbrains.kotlin.gradle.tasks.Kotlin2JsCompile>().configureEach {
    compilerOptions {
        freeCompilerArgs.addAll(
            "-Xcontext-parameters",
            "-Xes-long-as-bigint"  // 将 Long 类型导出为 bigint
        )
    }
}

// 将 webpack 输出复制到 web-ui/public
fun copyWebUiArtifacts(outputDir: File) {
    val targetDir = file("../web-ui/public")

    // 复制 domain.js
    val jsFile = outputDir.resolve("domain.js")
    if (jsFile.exists()) {
        copy {
            from(jsFile)
            into(targetDir)
        }
        println("✅ domain.js 已自动更新到 web-ui/public/")
    } else {
        throw GradleException("❌ 编译输出文件不存在: ${jsFile.path}")
    }

    // 复制 domain.js.map (source map)
    val mapFile = outputDir.resolve("domain.js.map")
    if (mapFile.exists()) {
        copy {
            from(mapFile)
            into(targetDir)
        }
        println("✅ domain.js.map 已自动更新到 web-ui/public/")
    } else {
        println("⚠️ domain.js.map 不存在，跳过")
    }
}

// 自动将编译后的文件复制到 web-ui/public（production 打包）
tasks.register("copyToWebUi") {
    dependsOn("jsBrowserProductionWebpack")

    doLast {
        copyWebUiArtifacts(file("build/kotlin-webpack/js/productionExecutable"))
    }
}

// dev 打包使用独立的 source-map 文件，便于复制到 web-ui/public 供调试
tasks.named<org.jetbrains.kotlin.gradle.targets.js.webpack.KotlinWebpack>("jsBrowserDevelopmentWebpack") {
    devtool = "source-map"
}

// 仅进行 dev 打包并复制到 web-ui/public，不触发 production 打包
tasks.register("copyToWebUiDev") {
    dependsOn("jsBrowserDevelopmentWebpack")

    doLast {
        copyWebUiArtifacts(file("build/kotlin-webpack/js/developmentExecutable"))
    }
}

// 在 jsBrowserProductionWebpack 任务完成后自动执行复制
tasks.named("jsBrowserProductionWebpack").configure {
    finalizedBy("copyToWebUi")
}

// 在 jsBrowserDevelopmentWebpack 任务完成后自动执行复制
tasks.named("jsBrowserDevelopmentWebpack").configure {
    finalizedBy("copyToWebUiDev")
}


