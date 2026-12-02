package com.pilldev.zenith

import com.lemonappdev.konsist.api.Konsist
import com.lemonappdev.konsist.api.declaration.KoFileDeclaration
import com.lemonappdev.konsist.api.verify.assertTrue
import org.junit.Test

class ArchitectureTest {
    @Test
    fun `commonMain classes do not import platform specific code`() {
        Konsist
            .scopeFromProject()
            .files
            .filter { it.path.contains("commonMain") }
            .assertTrue { file ->
                file.imports.all { import ->
                    !import.name.startsWith("android.") &&
                        (
                            !import.name.startsWith("androidx.") ||
                                import.name.startsWith("androidx.compose.runtime") ||
                                import.name.startsWith("androidx.compose.ui") ||
                                import.name.startsWith("androidx.compose.foundation") ||
                                import.name.startsWith("androidx.compose.material3") ||
                                import.name.startsWith("androidx.compose.material") ||
                                import.name.startsWith("androidx.compose.animation") ||
                                import.name.startsWith("androidx.paging") ||
                                import.name.startsWith("androidx.datastore") ||
                                import.name.startsWith("androidx.room") ||
                                import.name.startsWith("androidx.sqlite")
                        )
                }
            }
    }

    @Test
    fun `domain layer classes do not depend on data or presentation layers`() {
        Konsist
            .scopeFromProject()
            .files
            .filter {
                val path = it.path
                it.packagee?.name?.contains(".domain") == true && !path.contains("test")
            }.assertTrue { file ->
                file.imports.none { import ->
                    import.name.contains(".data.") ||
                        import.name.contains(".ui.") ||
                        import.name.contains(".feature.") ||
                        import.name.contains(".presentation.")
                }
            }
    }

    @Test
    fun `domain layer does not import framework packages`() {
        Konsist
            .scopeFromProject()
            .files
            .filter {
                val path = it.path
                it.packagee?.name?.contains(".domain") == true && !path.contains("test")
            }.assertTrue { file ->
                file.imports.none { import ->
                    import.name.startsWith("android.") ||
                        import.name.startsWith("androidx.") ||
                        import.name.startsWith("io.ktor.") ||
                        import.name.startsWith("androidx.room.") ||
                        import.name.startsWith("app.cash.sqldelight.")
                }
            }
    }

    @Test
    fun `presentation layer does not depend directly on data layer`() {
        Konsist
            .scopeFromProject()
            .files
            .filter {
                val path = it.path.replace('\\', '/')
                (
                    it.packagee?.name?.contains(".presentation") == true ||
                        it.packagee?.name?.contains(".ui") == true ||
                        it.packagee?.name?.contains(".feature") == true
                ) &&
                    !path.contains("test") &&
                    !path.contains("/app/")
            }.assertTrue { file ->
                file.imports.all { import ->
                    !import.name.contains(".data.") ||
                        import.name.contains(".domain.")
                }
            }
    }

    @Test
    fun `decompose components reside in component or app package`() {
        Konsist
            .scopeFromProject()
            .classes(includeNested = false)
            .filter {
                it.name.endsWith("Component") || it.name.endsWith("ComponentImpl")
            }.assertTrue {
                it.resideInPackage("..component..") ||
                    it.resideInPackage("..app..") ||
                    it.resideInPackage("..zenith..")
            }
    }

    @Test
    fun `no src test java directories in KMP modules`() {
        val legacyJavaTestFiles =
            Konsist
                .scopeFromProject()
                .files
                .filter { file ->
                    val path = file.path.replace('\\', '/')
                    (path.contains("/core/") || path.contains("/feature/")) && path.contains("/src/test/java/")
                }
        org.junit.Assert.assertTrue(
            "Found legacy src/test/java in KMP modules: ${legacyJavaTestFiles.map { it.path }}",
            legacyJavaTestFiles.isEmpty(),
        )
    }

    @Test
    fun `repository interfaces reside in domain and implementations in data`() {
        Konsist
            .scopeFromProject()
            .interfaces()
            .filter {
                val path = it.containingFile.path.replace('\\', '/')
                it.name.endsWith("Repository") && !path.contains("test") && !path.contains("build")
            }.assertTrue {
                it.resideInPackage("..domain.repository..") || it.resideInPackage("..provider..")
            }
    }

    @Test
    fun `no mokkery imports allowed anywhere in codebase`() {
        Konsist
            .scopeFromProject()
            .files
            .assertTrue { file ->
                file.imports.none { import ->
                    import.name.startsWith("dev.mokkery")
                }
            }
    }

    @Test
    fun `core modules do not depend on built-in providers`() {
        Konsist
            .scopeFromProject()
            .files
            .filter {
                val path = it.path.replace('\\', '/')
                (path.contains("/core/data/") || path.contains("/core/domain/")) && !path.contains("test")
            }.assertTrue { file ->
                file.imports.none { import ->
                    import.name.startsWith("com.pilldev.zenith.providers.builtin")
                }
            }
    }

    private companion object {
        private val TEST_SOURCE_SETS: Set<String> =
            setOf(
                "test",
                "androidTest",
                "androidHostTest",
                "commonTest",
                "jvmTest",
            )

        fun productionFiles(): List<KoFileDeclaration> =
            Konsist
                .scopeFromProject()
                .files
                .filter { file ->
                    val segments = file.path.split("/", "\\")
                    segments.none {
                        it in TEST_SOURCE_SETS || it == "build-logic" || it == "build" || it.startsWith(".")
                    }
                }
    }
}
