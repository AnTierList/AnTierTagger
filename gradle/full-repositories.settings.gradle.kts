val useMirrors = !providers.gradleProperty("officialOnly").isPresent
pluginManagement.repositories {
    if (useMirrors) {
        maven("https://maven.aliyun.com/repository/gradle-plugin")
        maven("https://maven.aliyun.com/repository/central")
        maven("https://bmclapi2.bangbang93.com/maven") {
            content { includeGroupByRegex("net\\.fabricmc(\\..*)?") }
        }
    }
    maven("https://maven.fabricmc.net/")
    maven("https://maven.neoforged.net/releases/")
    gradlePluginPortal()
    mavenCentral()
}

gradle.beforeProject {
    repositories {
        if (useMirrors) {
            maven("https://maven.aliyun.com/repository/central")
            maven("https://repo.huaweicloud.com/repository/maven")
            maven("https://bmclapi2.bangbang93.com/maven") {
                content {
                    includeGroup("com.mojang")
                    includeGroupByRegex("net\\.fabricmc(\\..*)?")
                    includeGroupByRegex("net\\.minecraftforge(\\..*)?")
                }
            }
            if (name == "buildSrc") maven("https://maven.aliyun.com/repository/gradle-plugin")
        }
        mavenCentral()
    }
}
