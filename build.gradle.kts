plugins {
	id("net.fabricmc.fabric-loom")
	`maven-publish`
}

version = providers.gradleProperty("mod_version").get()
group = providers.gradleProperty("maven_group").get()

repositories {
	mavenCentral()
	maven("https://maven.fabricmc.net/")
}

loom {
	splitEnvironmentSourceSets()

	mods {
		register("shyne-core") {
			sourceSet(sourceSets.main.get())
			sourceSet(sourceSets.getByName("client"))
		}
	}
}

fabricApi {
	configureDataGeneration {
		client = true
	}
}

dependencies {
	minecraft("com.mojang:minecraft:${providers.gradleProperty("minecraft_version").get()}")
	implementation("net.fabricmc:fabric-loader:${providers.gradleProperty("loader_version").get()}")
	implementation("net.fabricmc.fabric-api:fabric-api:${providers.gradleProperty("fabric_api_version").get()}")
	implementation("com.google.code.gson:gson:2.10.1")
	implementation("org.luaj:luaj-jse:3.0.1")
	include("org.luaj:luaj-jse:3.0.1")
}

val luaVerifier by configurations.creating
dependencies {
	luaVerifier("org.luaj:luaj-jse:3.0.1")
}

tasks.processResources {
	inputs.property("version", version)

	filesMatching("fabric.mod.json") {
		expand("version" to version)
	}
}

tasks.withType<JavaCompile>().configureEach {
	options.release = 25
}

val luaContentCheck by tasks.registering {
	group = "verification"
	description = "Validates that bundled content packs are Lua-only and have valid entry files."
	doLast {
		val resourceRoot = file("src/main/resources")
		val forbidden = fileTree(resourceRoot) {
			include("**/*.mellow", "**/bridge_server.py", "**/__pycache__/**")
		}.files
		check(forbidden.isEmpty()) { "Removed Mellow/Python runtime files found: $forbidden" }

		val examples = file("src/main/resources/shyne_runtime/examples")
		examples.listFiles()?.filter { it.isDirectory }?.forEach { pack ->
			val manifest = pack.resolve("mod.json")
			check(manifest.isFile) { "Missing mod.json in ${pack.name}" }
			val text = manifest.readText()
			check(!text.contains("mellow", ignoreCase = true)) { "Mellow reference remains in ${manifest.path}" }
			check(pack.resolve("main.lua").isFile) { "Missing main.lua in ${pack.name}" }
		}
	}
}

val luaSyntaxCheck by tasks.registering(JavaExec::class) {
	group = "verification"
	description = "Parses every bundled Lua file with LuaJ's compiler."
	classpath = luaVerifier
	mainClass.set("luac")
	doFirst {
		val scripts = fileTree("src/main/resources/shyne_runtime") { include("**/*.lua") }
		setArgs(listOf("-p") + scripts.files.sortedBy { it.path }.map { it.absolutePath })
	}
}

tasks.named("check") {
	dependsOn(luaContentCheck, luaSyntaxCheck)
}

java {
	withSourcesJar()
	sourceCompatibility = JavaVersion.VERSION_25
	targetCompatibility = JavaVersion.VERSION_25
}

tasks.jar {
	inputs.property("projectName", project.name)

	from("LICENSE") {
		rename { "${it}_${project.name}" }
	}
}

publishing {
	publications {
		register<MavenPublication>("mavenJava") {
			from(components["java"])
		}
	}
}
