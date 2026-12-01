package com.speedrunmobile.feature.settings

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PrivacyPolicyTest {

    private fun policy(dir: String) = File("src/main/res/$dir/privacy_policy.md").readText()

    @Test fun parsesHeadingsBulletsAndParagraphs() {
        val blocks = parsePolicy("# T\n\nIntro\n\n## S\n- a\n- b\n")
        assertEquals(
            listOf(PolicyBlock.Title("T"), PolicyBlock.Paragraph("Intro"), PolicyBlock.Section("S"), PolicyBlock.Bullet("a"), PolicyBlock.Bullet("b")),
            blocks,
        )
    }

    @Test fun bothLanguagesHaveTheSameStructure() {
        val en = parsePolicy(policy("raw"))
        val es = parsePolicy(policy("raw-es"))
        assertEquals(en.map { it::class }, es.map { it::class })
        assertTrue(en.count { it is PolicyBlock.Section } >= 8)
    }
}
