plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.serialization)
    `maven-publish`
    `signing`
}

group = "top.genouka"
version = libs.versions.sdk.get()

val javadocJar by tasks.registering(Jar::class) {
    archiveClassifier.set("javadoc")
}

android {
    namespace = "com.genouka.rarerss.api"
    compileSdk = 36

    defaultConfig {
        minSdk = 24
        targetSdk = 36
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        aidl = true
    }

    publishing {
        singleVariant("release") {
            withSourcesJar()
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    api(libs.kotlinx.coroutines.core)
    api(libs.kotlinx.serialization.json)
    testImplementation(libs.junit)
}

afterEvaluate {
    publishing {
        publications {
            create<MavenPublication>("release") {
                from(components["release"])
                artifact(javadocJar)
                artifactId = "rarerss-api"
                pom {
                    name.set("RareRSS API")
                    description.set("RareRSS external AIDL and client API contract")
                    url.set("https://github.com/Genouka/rarerss-sdk")
                    licenses {
                        license {
                            name.set("PolyForm Noncommercial License 1.0.0")
                            url.set("https://polyformproject.org/licenses/noncommercial/1.0.0/")
                        }
                        license {
                            name.set("PolyForm Perimeter License 1.0.1")
                            url.set("https://polyformproject.org/licenses/perimeter/1.0.1/")
                        }
                    }
                    developers {
                        developer {
                            id.set("Genouka")
                            name.set("秋冥散雨_Genouka")
                            email.set("master@genouka.top")
                            url.set("https://github.com/Genouka")
                        }
                    }
                    scm {
                        url.set("https://github.com/Genouka/rarerss-sdk")
                        connection.set("scm:git:https://github.com/Genouka/rarerss-sdk.git")
                        developerConnection.set("scm:git:ssh://git@github.com/Genouka/rarerss-sdk.git")
                    }
                }
            }
        }
        repositories {
            maven {
                name = "RareMaven"
                val mavenUrl = providers.gradleProperty("rareMavenUrl")
                    .orElse(providers.environmentVariable("RARE_MAVEN_URL"))
                    .orElse("https://maven.example.invalid/releases")
                url = uri(mavenUrl.get())
                val mavenUser = providers.gradleProperty("rareMavenUsername")
                    .orElse(providers.environmentVariable("RARE_MAVEN_USERNAME"))
                val mavenPassword = providers.gradleProperty("rareMavenPassword")
                    .orElse(providers.environmentVariable("RARE_MAVEN_PASSWORD"))
                if (mavenUser.isPresent && mavenPassword.isPresent) {
                    credentials {
                        username = mavenUser.get()
                        password = mavenPassword.get()
                    }
                }
            }
        }
    }
    signing {
        val signingKey = providers.gradleProperty("signingKey")
            .orElse(providers.environmentVariable("SIGNING_KEY"))
        val signingPassword = providers.gradleProperty("signingPassword")
            .orElse(providers.environmentVariable("SIGNING_PASSWORD"))
        if (signingKey.isPresent && signingPassword.isPresent) {
            useInMemoryPgpKeys(signingKey.get(), signingPassword.get())
            sign(publishing.publications)
        }
    }
}
