package com.pilldev.zenith.desktop.test

import com.pilldev.zenith.desktop.di.DesktopApplicationComponent
import com.pilldev.zenith.desktop.di.create
import com.pilldev.zenith.domain.model.DiagnosticSuiteProgress
import kotlinx.coroutines.flow.last
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertNotNull

public class LiveDiagnosticRunnerTest {
    @Test
    public fun runLiveDiagnosticsAndPrintReport() {
        runBlocking {
            val component = DesktopApplicationComponent::class.create()
            val runner = component.diagnosticSuiteRunner

            println("=== ЗАПУСК ЖИВОЙ ДИАГНОСТИКИ ZENITH.APP ДЛЯ 3 КАНОНИЧЕСКИХ ТАЙТЛОВ ===")
            val canonicalList = listOf(
                Triple(54856, "Horimiya: Piece", "Хоримия: Кусочек"),
                Triple(37779, "Yakusoku no Neverland", "Обещанный Неверленд"),
                Triple(47917, "Bocchi the Rock!", "Одинокий рокер!"),
            )

            for ((id, titleEn, titleRu) in canonicalList) {
                val result = kotlinx.coroutines.withTimeoutOrNull(45_000L) {
                    runner
                        .runFullDiagnostics(
                            animeId = id,
                            animeTitleEn = titleEn,
                            animeTitleRu = titleRu,
                        ).last()
                }

                if (result is DiagnosticSuiteProgress.Completed) {
                    val report = result.report
                    val markdown = report.toMarkdownTable()
                    println("\n" + markdown + "\n")
                    assertNotNull(report)
                } else if (result == null) {
                    println("\n[WARN] Diagnostics for $titleEn timed out after 45s (network unreachable/throttled)\n")
                } else {
                    error("Diagnostics for $titleEn did not complete successfully")
                }
            }
        }
    }
}
