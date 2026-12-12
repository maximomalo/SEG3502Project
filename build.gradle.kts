plugins {
    kotlin("jvm") version "2.2.20"
    kotlin("plugin.spring") version "2.2.20"
    id("org.springframework.boot") version "3.5.16"
}

group = "ca.uottawa.cairn"
version = "1.0.0"

repositories {
    mavenCentral()
}

kotlin {
    jvmToolchain(21)
}

dependencies {
    implementation(platform("org.springframework.boot:spring-boot-dependencies:3.5.16"))

    implementation("org.springframework.boot:spring-boot-starter-web")
    implementation("org.springframework.boot:spring-boot-starter-validation")
    implementation("com.fasterxml.jackson.module:jackson-module-kotlin")
    implementation("org.jetbrains.kotlin:kotlin-reflect:2.2.20")

    testImplementation("io.cucumber:cucumber-java:7.20.1")
    testImplementation("io.cucumber:cucumber-junit:7.20.1")
    testImplementation("io.cucumber:cucumber-picocontainer:7.20.1")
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
    implementation("org.springframework.boot:spring-boot-starter-jdbc")
    implementation("org.springframework.boot:spring-boot-starter-actuator")
    runtimeOnly("org.postgresql:postgresql")
}

dependencies {
    implementation("org.flywaydb:flyway-core")
    runtimeOnly("org.flywaydb:flyway-database-postgresql")
}

dependencies {
    testImplementation("org.springframework.boot:spring-boot-starter-test")
}

tasks.test {
    exclude("**/*IntegrationTest.class")
}

tasks.register<Test>("integrationTest") {
    description = "Vérifie les adaptateurs avec PostgreSQL."
    group = "verification"

    testClassesDirs = sourceSets["test"].output.classesDirs
    classpath = sourceSets["test"].runtimeClasspath

    include("**/*IntegrationTest.class")
    useJUnit()

    testLogging {
        events("passed", "skipped", "failed")
    }
}

dependencies {
    implementation("org.springframework.security:spring-security-crypto")
}

dependencies {
    implementation("org.springframework.boot:spring-boot-starter-security")
}

dependencies {
    implementation("org.springframework.boot:spring-boot-starter-mail")
}


tasks.bootJar {
    archiveFileName.set("cairn.jar")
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
