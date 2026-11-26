plugins {
    `java-library`
    `maven-publish`
}

group = "net.aros"
version = "1.0.1-beta"

base {
    archivesName = "mpv4j"
}

repositories {
    mavenCentral()
}

dependencies {
    testImplementation(platform("org.junit:junit-bom:6.0.0"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
    implementation("org.jetbrains:annotations:26.0.2")
}

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
    }
    withSourcesJar()
    withJavadocJar()
}

tasks.withType<JavaCompile>().configureEach {
    options.release = 25
}

tasks.test {
    useJUnitPlatform()
    setForkEvery(1)
    jvmArgs("--enable-native-access=ALL-UNNAMED")
    testLogging {
        events("passed", "failed", "skipped")
        showStandardStreams = true
    }
}

publishing {
    publications {
        create<MavenPublication>(base.archivesName.get()) {
            from(components["java"])
        }
    }

    repositories {

    }
}