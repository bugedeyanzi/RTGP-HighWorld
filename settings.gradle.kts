pluginManagement {
    repositories {
        maven {
            name = "GTNH Maven"
            url = uri("https://nexus.gtnewhorizons.com/repository/public/")
            content {
                includeGroup("com.gtnewhorizons")
                includeGroup("com.gtnewhorizons.retrofuturagradle")
            }
        }
        gradlePluginPortal()
        mavenCentral()
    }
}

// 注意：不使用 foojay toolchain resolver。
// CI 里显式安装 JDK 8 并通过 -Porg.gradle.java.installations.paths 告知 Gradle，
// 避免 Gradle 大版本与 foojay 插件版本对不上导致的配置期失败。

rootProject.name = "RTGP-SkyRailway"
