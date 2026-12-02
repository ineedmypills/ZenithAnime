package com.pilldev.zenith

import com.lemonappdev.konsist.api.Konsist
import com.lemonappdev.konsist.api.declaration.KoFileDeclaration
import com.lemonappdev.konsist.api.verify.assertTrue
import org.junit.Test

class CodeQualityArchitectureTest {
    @Test
    fun `no production file resides in or imports util or utils package`() {
        productionFiles().assertTrue { file ->
            val pkg = file.packagee?.name ?: ""
            val isUtilPkg = pkg.split(".").any { it == "util" || it == "utils" }
            val hasUtilImport =
                file.imports.any { import ->
                    val name = import.name
                    name.startsWith("com.pilldev.zenith") &&
                        name.split(".").any { it == "util" || it == "utils" }
                }
            !isUtilPkg && !hasUtilImport
        }
    }

    @Test
    fun `interfaces must not have I prefix`() {
        Konsist
            .scopeFromProject()
            .interfaces()
            .filter { !it.containingFile.path.contains("test") && !it.containingFile.path.contains("build") }
            .assertTrue {
                !it.name.matches(Regex("^I[A-Z].*"))
            }
    }

    @Test
    fun `mvi and component classes naming conventions`() {
        Konsist
            .scopeFromProject()
            .classes(includeNested = false)
            .filter { it.resideInPackage("..store..") || it.resideInPackage("..component..") }
            .assertTrue {
                it.name.endsWith("Store") ||
                    it.name.endsWith("StoreFactory") ||
                    it.name.endsWith("Component") ||
                    it.name.endsWith("ComponentImpl") ||
                    it.name.endsWith("StoreImpl") ||
                    it.name.endsWith("Executor") ||
                    it.name.endsWith("ExecutorImpl") ||
                    it.name.endsWith("ReducerImpl") ||
                    it.name.endsWith("Handler") ||
                    it.name.endsWith("Loader") ||
                    it.name.endsWith("Delegate") ||
                    it.name.contains("Test") ||
                    it.name.contains("State") ||
                    it.name.contains("Intent") ||
                    it.name.contains("Label") ||
                    it.name.contains("Message") ||
                    it.name.contains("Action") ||
                    it.name.contains("Config") ||
                    it.name.contains("Factory") ||
                    it.name.contains("Url") ||
                    it.name.contains("Status")
            }
    }

    @Test
    fun `no kotlin reflect imports allowed in production code`() {
        productionFiles().assertTrue { file ->
            file.imports.none { import ->
                import.name.startsWith("kotlin.reflect")
            }
        }
    }

    @Test
    fun `no java reflect imports allowed in production code`() {
        productionFiles().assertTrue { file ->
            file.imports.none { import ->
                import.name.startsWith("java.lang.reflect")
            }
        }
    }

    @Test
    fun `no reflection API usage patterns in production code`() {
        val reflectionPatterns =
            listOf(
                "::class.java.methods",
                "::class.java.fields",
                "::class.java.declaredMethods",
                "::class.java.declaredFields",
                "::class.java.constructors",
                "::class.java.declaredConstructors",
                ".javaClass.methods",
                ".javaClass.fields",
                ".javaClass.declaredMethods",
                ".javaClass.declaredFields",
                ".memberProperties",
                ".memberFunctions",
                ".memberExtensionProperties",
                ".memberExtensionFunctions",
                ".declaredMemberProperties",
                ".declaredMemberFunctions",
                "Class.forName(",
            )

        productionFiles().assertTrue { file ->
            val text = file.text
            reflectionPatterns.none { pattern -> text.contains(pattern) }
        }
    }

    @Test
    fun `every test function contains at least one assertion`() {
        val assertionPatterns =
            listOf(
                "assert(",
                "assertEquals(",
                "assertTrue(",
                "assertFalse(",
                "assertNotNull(",
                "assertNull(",
                "assertThrows(",
                "assertThrows<",
                "assertFailsWith(",
                "assertFailsWith<",
                "assertIs(",
                "assertIs<",
                "assertContains(",
                "assertThat(",
                "shouldBe ",
                "shouldNot",
                "shouldThrow",
                "verify(",
                "verify {",
                "verifySuspend(",
                "verifySuspend {",
                "coVerify(",
                "coVerify {",
                "confirmVerified(",
                "expectThat(",
                ".assertTrue",
                "awaitItem()",
                "expectMostRecentItem()",
            )

        val testFunctions =
            Konsist
                .scopeFromProject()
                .classes()
                .filter { classDecl ->
                    val pathSegments = classDecl.containingFile.path.split("/", "\\")
                    classDecl.annotations.none { it.name == "Ignore" } &&
                        pathSegments.none { it == "androidTest" }
                }.flatMap { it.functions() }
                .filter { function ->
                    function.annotations.any { it.name == "Test" } &&
                        function.annotations.none { it.name == "Ignore" }
                }

        testFunctions.assertTrue { function ->
            val bodyText = function.text
            assertionPatterns.any { pattern -> bodyText.contains(pattern) }
        }
    }

    @Test
    fun `store states have only val properties and immutable collections`() {
        Konsist
            .scopeFromProject()
            .classes()
            .filter { it.name == "State" && it.resideInPackage("..store..") && !it.containingFile.path.contains("test") }
            .assertTrue { stateClass ->
                val allPropertiesVal = stateClass.properties().none { it.isVar }
                val noUnstableCollections = stateClass.properties().none { prop ->
                    val typeName = prop.type?.name ?: ""
                    typeName.startsWith("List<") ||
                        typeName.startsWith("Map<") ||
                        typeName.startsWith("Set<") ||
                        typeName.startsWith("kotlin.collections.List") ||
                        typeName.startsWith("kotlin.collections.Map") ||
                        typeName.startsWith("kotlin.collections.Set")
                }
                allPropertiesVal && noUnstableCollections
            }
    }

    @Test
    fun `decompose component interfaces have no mutable properties or flows`() {
        Konsist
            .scopeFromProject()
            .interfaces()
            .filter {
                it.name.endsWith("Component") && it.resideInPackage("..component..") && !it.containingFile.path.contains("test")
            }.assertTrue { compInterface ->
                compInterface.properties().none { prop ->
                    val typeName = prop.type?.name ?: ""
                    typeName.contains("MutableStateFlow") || typeName.contains("MutableSharedFlow")
                }
            }
    }

    @Test
    fun `usecase classes have single operator invoke function`() {
        Konsist
            .scopeFromProject()
            .classes()
            .filter { it.name.endsWith("UseCase") && it.resideInPackage("..usecase..") && !it.containingFile.path.contains("test") }
            .assertTrue { useCase ->
                useCase.functions().any { it.hasOperatorModifier && it.name == "invoke" }
            }
    }

    @Test
    fun `no deprecated annotations in production code during pre-release phase`() {
        productionFiles().assertTrue { file ->
            val text = file.text
            !text.contains("@Deprecated") && !text.contains("@java.lang.Deprecated")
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
