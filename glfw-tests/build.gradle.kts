plugins {
    application
}

group = "net.aros"
version = "1.0-SNAPSHOT"

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
    }
}

repositories {
    mavenCentral()
}

dependencies {
    implementation(project(":"))

    implementation(platform("org.lwjgl:lwjgl-bom:3.4.3"))
    implementation("org.lwjgl:lwjgl")
    implementation("org.lwjgl:lwjgl-glfw")
    implementation("org.lwjgl:lwjgl-opengl")
    runtimeOnly("org.lwjgl:lwjgl::natives-linux")
    runtimeOnly("org.lwjgl:lwjgl-glfw::natives-linux")
    runtimeOnly("org.lwjgl:lwjgl-opengl::natives-linux")
}

application {
    mainClass = "net.aros.mpv4j.glfw.GlfwTextureDemo"
}

tasks.run {
    jvmArgs("--enable-native-access=ALL-UNNAMED")
}

tasks.register<JavaExec>("run2") {
    group = "application"
    description = "Runs the high-level API demo (GlfwTextureDemo2)."
    mainClass = "net.aros.mpv4j.glfw.GlfwTextureDemo2"
    classpath = sourceSets["main"].runtimeClasspath
    jvmArgs("--enable-native-access=ALL-UNNAMED")
}