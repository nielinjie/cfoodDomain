plugins {
    id("org.jetbrains.kotlin.jvm")
    `maven-publish`
}

group = "xyz.nietongxue"
version = "0.1.0-SNAPSHOT"

// Configure JAR artifact name
tasks.jar {
    archiveBaseName.set("cfood_domain")
}

java {
    sourceCompatibility = JavaVersion.VERSION_21
    targetCompatibility = JavaVersion.VERSION_21
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_21)
        freeCompilerArgs.add("-XXLanguage:+ContextParameters")
        freeCompilerArgs.add("-Xnested-type-aliases")
        languageVersion.set(org.jetbrains.kotlin.gradle.dsl.KotlinVersion.KOTLIN_2_2)
        apiVersion.set(org.jetbrains.kotlin.gradle.dsl.KotlinVersion.KOTLIN_2_2)
    }
}

// Disable incremental compilation to avoid build cache issues
tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinCompile>().configureEach {
    incremental = false
}

repositories {
    mavenLocal()
    mavenCentral()
}

sourceSets {
    main {
        kotlin {
            srcDirs("src/main/kotlin")
        }
    }
    test {
        kotlin {
            srcDirs("src/test/kotlin")
        }
    }
}

dependencies {
    implementation("xyz.nietongxue:common2.core:6.0.0-SNAPSHOT")
    implementation("xyz.nietongxue:common2.json:6.0.0-SNAPSHOT")
    
    implementation("org.jetbrains.kotlin:kotlin-stdlib:2.2.21")
    
    implementation("org.slf4j:slf4j-api:2.0.17")
    
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.test {
    useJUnitPlatform()
    enabled = false // Tests require app module dependencies
}

// Configure publishing to local Maven repository
publishing {
    publications {
        create<MavenPublication>("mavenJava") {
            from(components["java"])
            groupId = "xyz.nietongxue"
            artifactId = "cfood_domain"
            version = project.version.toString()
        }
    }
    
    repositories {
        mavenLocal()
    }
}
