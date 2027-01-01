plugins {
    `public-lib`
}

dependencies {
    implementation("org.apache.logging.log4j:log4j-api:${Versions.log4j}")

    testImplementation("org.junit.jupiter:junit-jupiter:${Versions.junit}")
    testImplementation("io.strikt:strikt-core:${Versions.strikt}")
    testImplementation("org.apache.logging.log4j:log4j-core:${Versions.log4j}")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher:${Versions.junitPlatformLauncher}")
}

tasks.test {
    useJUnitPlatform()
    testLogging {
        events("passed", "skipped", "failed")
    }
}

java {
    withJavadocJar()
    withSourcesJar()
}

publishing {
    publications {
        named<MavenPublication>("maven") {
            artifactId = "ocpi-transport"
            from(components["java"])

            pom {
                name.set("OCPI Transport")
                artifactId = "ocpi-transport"
                description.set("This module hosts all transport implementations")
            }
        }
    }
}
