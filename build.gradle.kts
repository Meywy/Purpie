plugins {
	id("net.fabricmc.fabric-loom-remap") version "1.15-SNAPSHOT"
	id("maven-publish")
	kotlin("jvm") version "2.3.10"
}

version = project.property("mod_version")!!
group = project.property("maven_group")!!

base {
	archivesName.set(project.property("archives_base_name") as String)
}

repositories {
	// Add repositories to retrieve artifacts from in here.
	// You should only use this when depending on other mods because
	// Loom adds the essential maven repositories to download Minecraft and libraries from automatically.
	// See https://docs.gradle.org/current/userguide/declaring_repositories.html
	// for more information about repositories.
}

loom {
	splitEnvironmentSourceSets()

	mods {
		register("purpie") {
			sourceSet(sourceSets.main.get())
			sourceSet(sourceSets.getByName("client"))
		}
	}
}

dependencies {
	// To change the versions see the gradle.properties file
	minecraft("com.mojang:minecraft:${project.property("minecraft_version")}")
	mappings(loom.officialMojangMappings())
	modImplementation("net.fabricmc:fabric-loader:${project.property("loader_version")}")

	// Fabric API. This is technically optional, but you probably want it anyway.
	modImplementation("net.fabricmc.fabric-api:fabric-api:${project.property("fabric_api_version")}")
	modImplementation("net.fabricmc:fabric-language-kotlin:${project.property("fabric_kotlin_version")}")

	// WebSocket library
	implementation("org.java-websocket:Java-WebSocket:1.5.4")
}

tasks.processResources {
	inputs.property("version", project.version)

	filesMatching("fabric.mod.json") {
		expand("version" to project.version)
	}
}

tasks.withType<JavaCompile>().configureEach {
	options.release.set(21)
}

tasks.withType(org.jetbrains.kotlin.gradle.tasks.KotlinCompile::class) {
	compilerOptions {
		jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_21)
	}
}

java {
	withSourcesJar()
	sourceCompatibility = JavaVersion.VERSION_21
	targetCompatibility = JavaVersion.VERSION_21
}

tasks.jar {
	inputs.property("archivesName", project.base.archivesName)

	from("LICENSE") {
		rename { "${it}_${project.base.archivesName.get()}" }
	}
}

// Create a task that runs after remapJar to bundle the WebSocket library
tasks.register("bundleWebSocketJar") {
	dependsOn(tasks.remapJar)
	
	doLast {
		val remappedJar = tasks.remapJar.get().archiveFile.get().asFile
		
		// Find the WebSocket JAR
		val websocketJar = configurations.runtimeClasspath.get()
			.find { it.name.startsWith("Java-WebSocket") }
		
		if (remappedJar.exists() && websocketJar != null) {
			println("Bundling WebSocket JAR into: ${remappedJar.name}")
			
			val tempFile = File(remappedJar.parentFile, "${remappedJar.nameWithoutExtension}.tmp.jar")
			
			try {
				// Use zipTree to extract and recreate JAR
				val tempDir = file("build/temp_bundle_ws")
				tempDir.deleteRecursively()
				tempDir.mkdirs()
				
				// Extract remapped jar
				copy {
					from(zipTree(remappedJar))
					into(tempDir)
				}
				
				// Extract and copy WebSocket classes
				copy {
					from(zipTree(websocketJar))
					into(tempDir)
					exclude("META-INF/MANIFEST.MF")
					exclude("META-INF/maven/**")
					exclude("META-INF/services/**")
				}
				
				// Replace the original jar
				remappedJar.delete()
				
				// Copy the bundled content back to the JAR
				val newJar = remappedJar
				newJar.parentFile.mkdirs()
				
				// Create new JAR from temp directory
				ant.invokeMethod("zip", mapOf(
					"destfile" to newJar.absolutePath,
					"basedir" to tempDir.absolutePath
				))
				
				tempDir.deleteRecursively()
				println("Successfully bundled WebSocket classes into ${remappedJar.name}")
			} catch (e: Exception) {
				println("Error bundling WebSocket: ${e.message}")
				e.printStackTrace()
			}
		} else {
			println("WARNING: Could not find remapped JAR or WebSocket JAR!")
			println("Remapped JAR exists: ${remappedJar.exists()}")
			println("WebSocket JAR: ${websocketJar?.absolutePath ?: "not found"}")
		}
	}
}

// Make build depend on the bundle task
tasks.build {
	dependsOn(tasks.getByName("bundleWebSocketJar"))
}

publishing {
	publications {
		register<MavenPublication>("mavenJava") {
			artifactId = project.property("archives_base_name") as String
			from(components["java"])
		}
	}

	repositories {
		// Add repositories to publish to here.
		// Notice: This block does NOT have the same function as the block in the top level.
		// The repositories here will be used for publishing your artifact, not for
		// retrieving dependencies.
	}
}

// Debug task to check WebSocket JAR location
tasks.register("debugWebSocket") {
	doLast {
		val runtimeClasspath = configurations.runtimeClasspath.get()
		val websocketJars = runtimeClasspath.filter { it.name.contains("java-websocket") }.toList()
		
		if (websocketJars.size > 0) {
			println("WebSocket JARs found:")
			websocketJars.forEach { file ->
				println("  - ${file.absolutePath}")
			}
		} else {
			println("WebSocket JAR NOT found in runtimeClasspath!")
			println("\nAll JARs in runtimeClasspath:")
			runtimeClasspath.forEach { println("  - ${it.name}") }
		}
	}
}
