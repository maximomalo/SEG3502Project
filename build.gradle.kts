plugins {
    kotlin("jvm") version "2.2.20"
}

group = "ca.uottawa.cairn"
version = "1.0.0"

repositories {
    mavenCentral()
}

kotlin {
    jvmToolchain(17)
}

dependencies {
    testImplementation("io.cucumber:cucumber-java:7.20.1")
    testImplementation("io.cucumber:cucumber-junit:7.20.1")
    testImplementation("junit:junit:4.13.2")
}

tasks.test {
    useJUnit()

    testLogging {
        events("passed", "skipped", "failed")
        showStandardStreams = true
    }
}

dependencies {
    testImplementation("io.cucumber:cucumber-picocontainer:7.20.1")
}
