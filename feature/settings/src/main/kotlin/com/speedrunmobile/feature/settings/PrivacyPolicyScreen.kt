package com.speedrunmobile.feature.settings

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.speedrunmobile.core.designsystem.component.SectionHeader
import com.speedrunmobile.core.navigation.AppNavigator
import com.speedrunmobile.core.ui.BackButton

/** Blocks of the bundled policy (res/raw/privacy_policy.md, a tiny Markdown subset). */
internal sealed interface PolicyBlock {
    data class Title(val text: String) : PolicyBlock
    data class Section(val text: String) : PolicyBlock
    data class Bullet(val text: String) : PolicyBlock
    data class Paragraph(val text: String) : PolicyBlock
}

internal fun parsePolicy(markdown: String): List<PolicyBlock> = markdown.lines().mapNotNull { raw ->
    val line = raw.trim()
    when {
        line.isEmpty() -> null
        line.startsWith("## ") -> PolicyBlock.Section(line.removePrefix("## "))
        line.startsWith("# ") -> PolicyBlock.Title(line.removePrefix("# "))
        line.startsWith("- ") -> PolicyBlock.Bullet(line.removePrefix("- "))
        else -> PolicyBlock.Paragraph(line)
    }
}

/**
 * The privacy policy shipped with the app (same text as docs/privacy-policy.html), so it is
 * readable offline and always matches the installed version.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrivacyPolicyScreen(navigator: AppNavigator) {
    val context = LocalContext.current
    val blocks = remember {
        parsePolicy(context.resources.openRawResource(R.raw.privacy_policy).bufferedReader().use { it.readText() })
    }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.set_privacy_policy), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = { BackButton(navigator::back) },
            )
        },
    ) { padding ->
        LazyColumn(Modifier.padding(padding).fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 32.dp)) {
            items(blocks) { block ->
                when (block) {
                    is PolicyBlock.Title -> Text(
                        block.text, style = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp).semantics { heading() },
                    )
                    is PolicyBlock.Section -> SectionHeader(block.text)
                    is PolicyBlock.Bullet -> Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 3.dp)) {
                        Text("•", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.secondary)
                        Spacer(Modifier.width(10.dp))
                        Text(block.text, style = MaterialTheme.typography.bodyMedium)
                    }
                    is PolicyBlock.Paragraph -> Text(
                        block.text, style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                    )
                }
            }
            item { Spacer(Modifier.height(8.dp)) }
        }
    }
}
