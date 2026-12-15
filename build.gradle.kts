plugins {
    id("com.gtnewhorizons.retrofuturagradle") version "2.0.6"
}

group = "org.teamrtg"
version = "9.1.0-highworld"

base {
    archivesName.set("RTG-1.12.2-highworld")
}

minecraft {
    mcVersion = "1.12.2"
    username = "Developer"
}

repositories {
    mavenCentral()
}

dependencies {
    // 编译期依赖，CI 会下到 libs/（见 .github/workflows/build.yml）
    // 若 rfg.deobf 对 FileCollection 报错，把下面几行的 rfg.deobf(...) 去掉即可。
    compileOnly(rfg.deobf(files("libs/BiomesOPlenty-1.12.2-7.0.1.2445-universal.jar")))
    compileOnly(files("libs/cavebiomesapi-1.1.6.jar"))
}

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(8))
        vendor.set(JvmVendorSpec.ADOPTIUM)
    }
}

tasks.withType<JavaCompile> {
    options.encoding = "UTF-8"
    options.isFork = true
    options.forkOptions.jvmArgs = listOf("-Xmx4G")
}

tasks.withType<Jar> {
    manifest {
        attributes(
            "Implementation-Vendor" to "Team-RTG",
            "Implementation-Title" to "RTGP-HighWorld",
            "Implementation-Version" to project.version,
            "FMLAT" to "rtg_at.cfg"
        )
    }
}

// Access Transformer 接线（Groovy，避免 Kotlin 脚本对 RFG 内部类型的编译期依赖）
apply(from = "gradle/at.gradle")
