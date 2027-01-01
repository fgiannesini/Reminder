import org.gradle.api.tasks.testing.logging.TestExceptionFormat

plugins {
    java
    jacoco
    alias(libs.plugins.spring.boot)
    alias(libs.plugins.spring.dependency.management)
    alias(libs.plugins.graalvm.native)
}

group = "com.fgiannesini"
version = "1.0"

springBoot {
    mainClass.set("com.fgiannesini.web.SpringMain")
}

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
    }
}

repositories {
    mavenCentral()
}

val mockitoAgent: Configuration = configurations.create("mockitoAgent") {
    isCanBeResolved = true
    isCanBeConsumed = false
}

dependencies {
    implementation(libs.spring.boot.starter.web)
    implementation(libs.spring.boot.starter.data.jpa)
    implementation(libs.opencsv)
    implementation(libs.commons.text)

    testImplementation(libs.spring.boot.test.data.jpa)
    testImplementation(libs.spring.boot.test.restclient)
    testImplementation(libs.spring.boot.test.containers)
    testImplementation(libs.spring.boot.test.webmvc)
    testImplementation(libs.testcontainers.junit.jupiter)
    testImplementation(libs.testcontainers.postgresql)
    runtimeOnly(libs.postgresql)

    mockitoAgent("org.mockito:mockito-core") { isTransitive = false }
}

tasks {
    test {
        useJUnitPlatform()
        jvmArgs("-javaagent:${mockitoAgent.asPath}")
        testLogging {
            events("passed", "skipped", "failed")
            exceptionFormat = TestExceptionFormat.FULL
        }
    }
    withType<JavaCompile>().configureEach {
        options.encoding = "UTF-8"
    }
    jacocoTestReport {
        dependsOn(test)
        reports { csv.required = true }
    }
    jacocoTestCoverageVerification {
        dependsOn(jacocoTestReport)
        violationRules {
            rule {
                limit {
                    counter = "LINE"
                    value = "MISSEDCOUNT"
                    maximum = "15".toBigDecimal()
                }
                limit {
                    counter = "BRANCH"
                    value = "MISSEDCOUNT"
                    maximum = "10".toBigDecimal()
                }
            }
        }
    }
    check {
        dependsOn(jacocoTestCoverageVerification)
    }
}
