import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException
import java.util.concurrent.ExecutionException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.security.MessageDigest

// 每个文件先校验本地缓存 再依次尝试镜像与官方仓库
val mirrors = mapOf(
    "central" to listOf("https://maven.aliyun.com/repository/central", "https://repo.huaweicloud.com/repository/maven", "https://repo.maven.apache.org/maven2"),
    "mojang" to listOf("https://bmclapi2.bangbang93.com/maven", "https://libraries.minecraft.net"),
    "fabric" to listOf("https://bmclapi2.bangbang93.com/maven", "https://maven.fabricmc.net")
)
val cache = gradle.gradleUserHomeDir.resolve("caches/antiers")
val moduleCache = gradle.gradleUserHomeDir.resolve("caches/modules-2/files-2.1")
val offline = gradle.startParameter.isOffline
val officialOnly = providers.gradleProperty("officialOnly").isPresent

fun valid(file: File, expected: String): Boolean {
    if (!file.isFile) return false
    val sha = MessageDigest.getInstance("SHA-256")
    file.inputStream().buffered().use { stream ->
        val data = ByteArray(65536)
        while (true) {
            val count = stream.read(data)
            if (count == -1) break
            sha.update(data, 0, count)
        }
    }
    return java.util.HexFormat.of().formatHex(sha.digest()).equals(expected, true)
}

val http by lazy {
    HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10))
        .followRedirects(HttpClient.Redirect.NORMAL).build()
}

fun download(url: String, temp: File, sha: String): Boolean {
    logger.lifecycle("Downloading $url")
    val request = HttpRequest.newBuilder(URI(url)).GET().build()
    val response = http.sendAsync(request, HttpResponse.BodyHandlers.ofFile(temp.toPath()))
    try {
        val status = response.get(90, TimeUnit.SECONDS).statusCode()
        if (status == 200 && valid(temp, sha)) return true
        logger.warn("Invalid download $url HTTP $status")
    } catch (e: TimeoutException) {
        response.cancel(true)
        logger.warn("Download timed out $url")
    } catch (e: ExecutionException) {
        logger.warn("Download failed $url ${e.cause}")
    }
    return false
}

val jars = mutableListOf<File>()
val prepareLibraries = tasks.register("prepareLibraries") { group = "build setup" }
fun library(name: String, sha: String, urls: List<String>, local: File? = null): File {
    val target = cache.resolve("$sha/$name")
    jars.add(target)
    prepareLibraries.configure {
        doLast {
            if (valid(target, sha)) return@doLast
            target.parentFile.mkdirs()
            val temp = Files.createTempFile(target.parentFile.toPath(), "download", ".part").toFile()
            try {
                val cached = local?.listFiles()?.map { it.resolve(name) }?.firstOrNull { valid(it, sha) }
                if (cached != null) cached.copyTo(temp, overwrite = true)
                else {
                    check(!offline) { "Missing verified dependency $name in offline mode" }
                    val sources = if (officialOnly) urls.takeLast(1) else urls
                    check(sources.any { download(it, temp, sha) }) { "No verified download for $name" }
                }
                check(valid(temp, sha)) { "No verified download for $name" }
                Files.move(temp.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING)
            } finally { temp.delete() }
        }
    }
    return target
}

library("ukulib-fabric-2.3.0.jar", "98314D577864ADB9CDDC36A329EFFB36E5E8BE4FE90AD1F576FDB86E36E48421", listOf(
    "https://cdn.modrinth.com/data/Y8uFrUil/versions/TlU2wfsm/ukulib-fabric-2.3.0%2B26.4.jar"
))
val client = library("minecraft-26.4.jar", "14299F656B8CD21C26192296A43617C345479F7223E7E58B5383C90E3C459BB3", listOf(
    "https://bmclapi2.bangbang93.com/version/26.4/client",
    "https://piston-data.mojang.com/v1/objects/4c2bf9e253762186ec9d85a4583ace96caa2a82e/client.jar"
))
file("gradle/universal-dependencies.txt").readLines().filter { it.isNotBlank() }.forEach { line ->
    val (repo, coordinate, sha) = line.split(' ')
    val (group, module, version) = coordinate.split(':')
    val name = "$module-$version.jar"
    val path = "${group.replace('.', '/')}/$module/$version/$name"
    library(name, sha, mirrors.getValue(repo).map { "$it/$path" }, moduleCache.resolve("$group/$module/$version"))
}
extra["antiersClient"] = client
extra["antiersLibraries"] = files(jars).builtBy(prepareLibraries)
