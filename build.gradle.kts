plugins {
    id("java")
}

group = "moreblocks"
version = "0.1.0"

// 是否自动复制到服务器插件目录（可通过命令行参数 -PautoCopy=true 启用）
val autoCopy = project.findProperty("autoCopy")?.toString()?.toBoolean() ?: false
val serverPluginsDir = project.findProperty("serverPluginsDir")?.toString()
    ?: "D:\\Minecraft_Server_Test\\Nukkit-MOT\\plugins"

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(17)
    }
}

repositories {
    mavenCentral()
//    maven("https://repo.lanink.cn/repository/maven-public/")
    mavenLocal()
}

dependencies {
    // 临时使用本地 Nukkit-MOT JAR
    compileOnly(files("D:/nukkit_plugin_dev/Nukkit-MOT/target/Nukkit-MOT-SNAPSHOT.jar"))
    compileOnly("org.jetbrains:annotations:24.1.0")
}

tasks.jar {
    archiveBaseName.set("MoreBlocks")
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE

    from(sourceSets.main.get().output)
}

// 自动复制到服务器插件目录的任务
tasks.register("copyToServer") {
    group = "build"
    description = "复制构建产物到服务器插件目录"

    doLast {
        val jarFile = tasks.jar.get().archiveFile.get().asFile
        val targetDir = file(serverPluginsDir)
        targetDir.mkdirs()
        val targetFile = targetDir.resolve(jarFile.name)

        try {
            // 使用 Ant 的 copy 方法，可以处理文件锁定
            ant.withGroovyBuilder {
                "copy"("file" to jarFile.absolutePath, "tofile" to targetFile.absolutePath, "overwrite" to true, "failonerror" to false)
            }
            println("已复制到: $serverPluginsDir")
        } catch (e: Exception) {
            println("警告: 无法复制到服务器（可能服务器正在运行）")
        }
    }
}

// 配置 copyToServer 任务在构建后自动执行（当 autoCopy=true 时）
tasks.named("build") {
    if (autoCopy) {
        finalizedBy("copyToServer")
    }
}
