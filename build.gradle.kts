plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.detekt) apply false
    alias(libs.plugins.kover)
    alias(libs.plugins.binary.compatibility.validator)
    alias(libs.plugins.dependency.analysis)
    alias(libs.plugins.spotless)
    alias(libs.plugins.dokka)
    alias(libs.plugins.compose.multiplatform) apply false
    alias(libs.plugins.nucleus) apply false
    alias(libs.plugins.androidx.room) apply false
}

spotless {
    kotlin {
        target("**/*.kt")
        targetExclude("**/build/**", ".gradle/**", "**/generated/**", "_provider-sdk/**", "**/_provider-sdk/**", "_sdk/**", "**/_sdk/**")
        ktlint(libs.versions.ktlint.get()).editorConfigOverride(
            mapOf(
                "ktlint_code_style" to "ktlint_official",
                "ktlint_function_naming_ignore_when_annotated_with" to "Composable",
                "ktlint_standard_max-line-length" to "disabled",
                "ktlint_standard_filename" to "disabled",
                "ktlint_standard_property-naming" to "disabled",
                "ktlint_standard_backing-property-naming" to "disabled",
                "ktlint_standard_if-else-wrapping" to "disabled",
                "ktlint_standard_parameter-list-wrapping" to "disabled",
                "ktlint_standard_argument-list-wrapping" to "disabled",
                "ktlint_standard_multiline-expression-wrapping" to "disabled",
                "ktlint_standard_trailing-comma-on-call-site" to "disabled",
                "ktlint_standard_trailing-comma-on-declaration-site" to "disabled",
            ),
        )
        trimTrailingWhitespace()
        endWithNewline()
    }
    kotlinGradle {
        target("*.gradle.kts", "build-logic/**/*.gradle.kts")
        targetExclude("**/build/**", ".gradle/**", "_provider-sdk/**", "**/_provider-sdk/**", "_sdk/**", "**/_sdk/**")
        ktlint()
        trimTrailingWhitespace()
        endWithNewline()
    }
    format("markdown") {
        target("**/*.md")
        targetExclude(".gradle/**", "**/build/**", "_provider-sdk/**", "**/_provider-sdk/**", "_sdk/**", "**/_sdk/**")
        trimTrailingWhitespace()
        endWithNewline()
    }
    format("json") {
        target("**/*.json")
        targetExclude(".gradle/**", "**/build/**", "**/assets/**", "_provider-sdk/**", "**/_provider-sdk/**", "_sdk/**", "**/_sdk/**")
        trimTrailingWhitespace()
        endWithNewline()
    }
    format("yaml") {
        target("**/*.yml", "**/*.yaml")
        targetExclude(".gradle/**", "**/build/**", "_provider-sdk/**", "**/_provider-sdk/**", "_sdk/**", "**/_sdk/**")
        trimTrailingWhitespace()
        endWithNewline()
    }
}

kover {
    reports {
        filters {
            excludes {
                classes(
                    "*_Factory*",
                    "*ComponentInject*",
                    "*_Impl*",
                    "*.BuildConfig",
                    "*.ui.*",
                    "*.di.*",
                    "*.MainActivity*",
                    "*.App",
                    "*.ZenithApp",
                )
            }
        }
        verify {
            rule {
                bound {
                    minValue = 80
                    coverageUnits = kotlinx.kover.gradle.plugin.dsl.CoverageUnit.INSTRUCTION
                }
                bound {
                    minValue = 80
                    coverageUnits = kotlinx.kover.gradle.plugin.dsl.CoverageUnit.BRANCH
                }
            }
        }
    }
}

dependencyAnalysis {
    issues {
        all {
            onAny {
                severity("fail")
            }
        }
    }
}

dokka {
    dokkaPublications.html {
        failOnWarning.set(true)
    }
}

subprojects {
    apply(plugin = "io.gitlab.arturbosch.detekt")
    apply(plugin = "org.jetbrains.kotlinx.kover")

    configure<io.gitlab.arturbosch.detekt.extensions.DetektExtension> {
        toolVersion = "1.23.8"
        config.setFrom(files("$rootDir/config/detekt/detekt.yml"))
        buildUponDefaultConfig = true
        allRules = true
        autoCorrect = true
    }

    tasks.withType<io.gitlab.arturbosch.detekt.Detekt>().configureEach {
        jvmTarget = "17"
    }

    val libs = rootProject.libs
    dependencies {
        add("detektPlugins", libs.detekt.formatting)
        add("detektPlugins", libs.detekt.compose.rules)
    }

    plugins.withId("com.android.library") {
        dependencies {
            add("lintChecks", libs.slack.compose.lints)
        }
        configure<com.android.build.api.dsl.LibraryExtension> {
            lint {
                abortOnError = true
                warningsAsErrors = true
            }
        }
    }

    plugins.withId("com.android.application") {
        dependencies {
            add("lintChecks", rootProject.libs.slack.compose.lints)
        }
        configure<com.android.build.api.dsl.ApplicationExtension> {
            lint {
                abortOnError = true
                warningsAsErrors = true
            }
        }
    }

    plugins.withType<org.jetbrains.kotlin.gradle.plugin.KotlinBasePluginWrapper>().configureEach {
        configure<org.jetbrains.kotlin.gradle.dsl.KotlinProjectExtension> {
            explicitApiWarning()
        }
    }

    tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinCompilationTask<*>>().configureEach {
        compilerOptions {
            allWarningsAsErrors.set(true)
            freeCompilerArgs.addAll("-progressive")
        }
    }

    tasks.withType<Test>().configureEach {
        useJUnit()
        systemProperty("user.language", "en")
        systemProperty("user.country", "US")
        reports {
            junitXml.required.set(true)
        }
        testLogging {
            events("passed", "skipped", "failed")
            exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
            showStandardStreams = false
        }
    }
}

val detektAll =
    tasks.register("detektAll") {
        group = "verification"
        description = "Runs detekt on all subprojects"
        dependsOn(subprojects.map { it.tasks.matching { task -> task.name == "detekt" } })
    }

tasks.register("checkArchitecture") {
    group = "verification"
    description = "Aggregated architecture and static analysis verification task"
    dependsOn(
        detektAll,
        ":app:testDebugUnitTest",
        "buildHealth",
    )
}

tasks.matching { it.name == "check" }.configureEach {
    dependsOn("checkArchitecture")
}
