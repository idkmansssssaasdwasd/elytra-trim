plugins { java }

version = "1.0.0"

repositories {
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/")
}

dependencies {
    compileOnly("io.papermc.paper:paper-api:26.3.build.+")
}

java { toolchain.languageVersion.set(JavaLanguageVersion.of(25)) }

tasks.processResources {
    val repo = System.getenv("GITHUB_REPOSITORY")
    val branch = System.getenv("GITHUB_REF_NAME") ?: "main"
    val url = if (repo == null) "" else "https://raw.githubusercontent.com/$repo/$branch/pack/ElytraTrims-pack.zip"
    inputs.property("packUrl", url)
    filesMatching("config.yml") { filter { it.replace("@PACK_URL@", url) } }
}
