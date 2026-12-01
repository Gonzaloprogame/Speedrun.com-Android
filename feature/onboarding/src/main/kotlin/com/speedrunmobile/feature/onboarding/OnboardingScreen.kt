package com.speedrunmobile.feature.onboarding

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.OndemandVideo
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.speedrunmobile.core.designsystem.component.GradientButton
import com.speedrunmobile.core.designsystem.component.GradientIcon
import com.speedrunmobile.core.designsystem.component.Overline
import com.speedrunmobile.core.designsystem.component.brandGlow
import com.speedrunmobile.core.designsystem.theme.Brand
import com.speedrunmobile.core.designsystem.theme.SpeedrunTheme
import com.speedrunmobile.core.designsystem.theme.glassBorder
import com.speedrunmobile.core.model.AppLanguage
import com.speedrunmobile.core.ui.message
import kotlinx.coroutines.launch

const val SPEEDRUN_API_AUTH_URL = "https://www.speedrun.com/api/auth"
private const val PAGES = 4

/** First-launch introduction: welcome + language, how it works, toolkit, account linking. */
@Composable
fun OnboardingScreen(onOpenUrl: (String) -> Unit, viewModel: OnboardingViewModel = hiltViewModel(), initialPage: Int = 0) {
    val pager = rememberPagerState(initialPage = initialPage.coerceIn(0, PAGES - 1)) { PAGES }
    val scope = rememberCoroutineScope()
    val language by viewModel.language.collectAsStateWithLifecycle()
    val link by viewModel.link.collectAsStateWithLifecycle()
    val glow by animateColorAsState(
        when (pager.currentPage) {
            0 -> Brand.Violet
            1 -> Color(0xFF2F80FF)
            2 -> Brand.Pink
            else -> Brand.Teal
        },
        label = "glow",
    )

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.fillMaxSize().brandGlow(primary = glow, intensity = 0.32f).statusBarsPadding().navigationBarsPadding().imePadding()) {
            Row(Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                PageDots(pager.currentPage, Modifier.weight(1f))
                if (pager.currentPage in 1 until PAGES - 1) {
                    TextButton(onClick = { scope.launch { pager.animateScrollToPage(PAGES - 1) } }) { Text(stringResource(R.string.onb_skip)) }
                }
            }
            HorizontalPager(state = pager, modifier = Modifier.weight(1f).fillMaxWidth()) { page ->
                Column(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Column(Modifier.widthIn(max = 520.dp)) {
                        when (page) {
                            0 -> WelcomePage(language, viewModel::selectLanguage)
                            1 -> ExplorePage()
                            2 -> ToolkitPage()
                            else -> LoginPage(link, viewModel::isKeyFormatValid, viewModel::linkKey, onOpenUrl)
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                if (pager.currentPage > 0) {
                    OutlinedButton(onClick = { scope.launch { pager.animateScrollToPage(pager.currentPage - 1) } }, modifier = Modifier.height(52.dp)) {
                        Text(stringResource(R.string.onb_back))
                    }
                    Spacer(Modifier.width(12.dp))
                }
                val last = pager.currentPage == PAGES - 1
                GradientButton(
                    text = stringResource(
                        when {
                            !last -> R.string.onb_next
                            link is LinkState.Linked -> R.string.onb_start
                            else -> R.string.onb_later
                        },
                    ),
                    onClick = { if (last) viewModel.finish() else scope.launch { pager.animateScrollToPage(pager.currentPage + 1) } },
                    icon = Icons.AutoMirrored.Rounded.ArrowForward,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun PageDots(current: Int, modifier: Modifier) {
    val label = stringResource(R.string.onb_page, current + 1, PAGES)
    Row(modifier.semantics { contentDescription = label }, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(PAGES) { i ->
            val w by animateDpAsState(if (i == current) 28.dp else 8.dp, label = "dot")
            Box(
                Modifier.height(8.dp).width(w).clip(CircleShape)
                    .background(if (i == current) Brand.primaryGradient else Brush.linearGradient(listOf(MaterialTheme.colorScheme.surfaceContainerHighest, MaterialTheme.colorScheme.surfaceContainerHighest))),
            )
        }
    }
}

/** Big icon with a soft halo, used as page illustration. */
@Composable
private fun Illustration(icon: ImageVector, brush: Brush, satellites: List<Pair<ImageVector, Brush>> = emptyList()) {
    // Smaller on short screens / large fonts so the language choice and the text stay visible
    // without scrolling past a decorative image.
    val config = LocalConfiguration.current
    val k = if (config.screenHeightDp < 700 || LocalDensity.current.fontScale > 1.3f) 0.62f else 1f
    Box(Modifier.fillMaxWidth().height(190.dp * k), contentAlignment = Alignment.Center) {
        Box(Modifier.size(180.dp * k).clip(CircleShape).background(Brush.radialGradient(listOf(Brand.Violet.copy(alpha = 0.25f), Color.Transparent))))
        GradientIcon(icon, brush, size = 108.dp * k)
        satellites.getOrNull(0)?.let { (i, b) -> GradientIcon(i, b, Modifier.align(Alignment.TopStart).padding(start = 48.dp, top = 18.dp * k), size = 46.dp * k) }
        satellites.getOrNull(1)?.let { (i, b) -> GradientIcon(i, b, Modifier.align(Alignment.BottomEnd).padding(end = 44.dp, bottom = 14.dp * k), size = 52.dp * k) }
        satellites.getOrNull(2)?.let { (i, b) -> GradientIcon(i, b, Modifier.align(Alignment.TopEnd).padding(end = 60.dp, top = 6.dp * k), size = 36.dp * k) }
    }
}

@Composable
private fun ColumnScope.PageTitle(overline: String, title: String, text: String) {
    Overline(overline, Modifier.align(Alignment.CenterHorizontally))
    Spacer(Modifier.height(4.dp))
    Text(title, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().semantics { heading() })
    Spacer(Modifier.height(8.dp))
    Text(text, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
    Spacer(Modifier.height(20.dp))
}

@Composable
private fun WelcomePage(selected: AppLanguage, onSelect: (AppLanguage) -> Unit) {
    Column {
        Illustration(
            Icons.Rounded.Timer, Brand.primaryGradient,
            listOf(Icons.Rounded.EmojiEvents to Brand.goldGradient, Icons.Rounded.Leaderboard to Brush.linearGradient(listOf(Brand.Teal, Color(0xFF2F80FF)))),
        )
        Overline(stringResource(R.string.onb_welcome_overline), Modifier.align(Alignment.CenterHorizontally))
        Text(
            buildAnnotatedString {
                append("Speedrun ")
                withStyle(SpanStyle(brush = Brand.primaryGradient)) { append("Mobile") }
            },
            style = MaterialTheme.typography.displaySmall, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().semantics { heading() },
        )
        Spacer(Modifier.height(8.dp))
        Text(stringResource(R.string.onb_welcome_text), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(24.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Language, null, tint = MaterialTheme.colorScheme.secondary)
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.onb_language_title), style = MaterialTheme.typography.titleMedium)
        }
        Spacer(Modifier.height(10.dp))
        listOf(
            AppLanguage.SYSTEM to stringResource(R.string.onb_lang_system),
            AppLanguage.SPANISH to stringResource(R.string.onb_lang_es),
            AppLanguage.ENGLISH to stringResource(R.string.onb_lang_en),
        ).forEach { (lang, label) -> LanguageOption(label, lang == selected) { onSelect(lang) } }
        Text(stringResource(R.string.onb_language_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
    }
}

@Composable
private fun LanguageOption(label: String, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Row(
        Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(shape)
            .background(if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainer)
            .border(if (selected) 2.dp else 1.dp, if (selected) Brand.primaryGradient else glassBorder(), shape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        Icon(
            if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked, contentDescription = null,
            tint = if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun FeatureRow(icon: ImageVector, brush: Brush, text: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        GradientIcon(icon, brush, size = 38.dp)
        Spacer(Modifier.width(14.dp))
        Text(text, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun ExplorePage() {
    Column {
        Illustration(
            Icons.Rounded.Leaderboard, Brush.linearGradient(listOf(Color(0xFF2F80FF), Brand.Violet)),
            listOf(Icons.Rounded.Search to Brand.primaryGradient, Icons.Rounded.OndemandVideo to Brand.warmGradient, Icons.Rounded.Notifications to Brush.linearGradient(listOf(Brand.Orange, Brand.Pink))),
        )
        PageTitle(stringResource(R.string.onb_explore_overline), stringResource(R.string.onb_explore_title), stringResource(R.string.onb_explore_text))
        FeatureRow(Icons.Rounded.Search, Brand.primaryGradient, stringResource(R.string.onb_explore_games))
        FeatureRow(Icons.Rounded.Leaderboard, Brush.linearGradient(listOf(Color(0xFF2F80FF), Brand.Violet)), stringResource(R.string.onb_explore_boards))
        FeatureRow(Icons.Rounded.OndemandVideo, Brand.warmGradient, stringResource(R.string.onb_explore_runs))
        FeatureRow(Icons.Rounded.Notifications, Brush.linearGradient(listOf(Brand.Orange, Brand.Pink)), stringResource(R.string.onb_explore_follow))
        FeatureRow(Icons.Rounded.CloudOff, Brush.linearGradient(listOf(Color(0xFF6B7280), Color(0xFF374151))), stringResource(R.string.onb_explore_offline))
    }
}

@Composable
private fun ToolkitPage() {
    Column {
        Illustration(
            Icons.Rounded.Timer, Brand.warmGradient,
            listOf(Icons.AutoMirrored.Rounded.ViewList to Brush.linearGradient(listOf(Brand.Teal, Color(0xFF2F80FF))), Icons.Rounded.Groups to Brand.primaryGradient),
        )
        PageTitle(stringResource(R.string.onb_toolkit_overline), stringResource(R.string.onb_toolkit_title), stringResource(R.string.onb_toolkit_text))
        FeatureRow(Icons.Rounded.Timer, Brand.warmGradient, stringResource(R.string.onb_toolkit_timer))
        FeatureRow(Icons.AutoMirrored.Rounded.ViewList, Brush.linearGradient(listOf(Brand.Teal, Color(0xFF2F80FF))), stringResource(R.string.onb_toolkit_splits))
        FeatureRow(Icons.Rounded.BarChart, Brush.linearGradient(listOf(Color(0xFF2F80FF), Brand.Violet)), stringResource(R.string.onb_toolkit_stats))
        FeatureRow(Icons.Rounded.Groups, Brand.primaryGradient, stringResource(R.string.onb_toolkit_races))
        Spacer(Modifier.height(10.dp))
        Text(
            stringResource(R.string.onb_toolkit_note), style = MaterialTheme.typography.bodySmall, color = SpeedrunTheme.colors.local,
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(SpeedrunTheme.colors.local.copy(alpha = 0.10f)).padding(12.dp),
        )
    }
}

@Composable
private fun LoginPage(link: LinkState, isValid: (String) -> Boolean, onLink: (String) -> Unit, onOpenUrl: (String) -> Unit) {
    var key by rememberSaveable { mutableStateOf("") }
    var visible by rememberSaveable { mutableStateOf(false) }
    Column {
        Illustration(Icons.Rounded.Key, Brand.primaryGradient, listOf(Icons.Rounded.Lock to Brush.linearGradient(listOf(Brand.Teal, Color(0xFF2F80FF)))))
        PageTitle(stringResource(R.string.onb_login_overline), stringResource(R.string.onb_login_title), stringResource(R.string.onb_login_text))
        listOf(R.string.onb_login_step1, R.string.onb_login_step2, R.string.onb_login_step3).forEachIndexed { i, step ->
            Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(30.dp).clip(CircleShape).background(Brand.primaryGradient), contentAlignment = Alignment.Center) {
                    Text("${i + 1}", style = MaterialTheme.typography.labelLarge, color = Color.White)
                }
                Spacer(Modifier.width(12.dp))
                Text(stringResource(step), style = MaterialTheme.typography.bodyLarge)
            }
        }
        Spacer(Modifier.height(14.dp))
        when (link) {
            is LinkState.Linked -> Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(SpeedrunTheme.colors.verified.copy(alpha = 0.14f)).padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.CheckCircle, null, tint = SpeedrunTheme.colors.verified)
                Spacer(Modifier.width(10.dp))
                Text(stringResource(R.string.onb_login_success, link.userName), style = MaterialTheme.typography.titleMedium)
            }
            else -> {
                OutlinedButton(onClick = { onOpenUrl(SPEEDRUN_API_AUTH_URL) }, modifier = Modifier.fillMaxWidth().height(50.dp)) {
                    Icon(Icons.Rounded.Key, null); Spacer(Modifier.width(8.dp)); Text(stringResource(R.string.onb_login_get_key))
                }
                Spacer(Modifier.height(10.dp))
                val formatOk = isValid(key)
                OutlinedTextField(
                    value = key, onValueChange = { key = it.trim().take(250) },
                    label = { Text(stringResource(R.string.onb_login_field)) }, singleLine = true,
                    isError = !formatOk || link is LinkState.Failed,
                    supportingText = {
                        when {
                            !formatOk -> Text(stringResource(R.string.onb_login_invalid_format))
                            link is LinkState.Failed -> Text(link.error.message())
                        }
                    },
                    visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, autoCorrectEnabled = false),
                    trailingIcon = {
                        IconButton(onClick = { visible = !visible }) { Icon(if (visible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility, null) }
                    },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                GradientButton(
                    text = stringResource(if (link is LinkState.Validating) R.string.onb_login_validating else R.string.onb_login_link),
                    onClick = { onLink(key) },
                    enabled = key.isNotBlank() && formatOk && link !is LinkState.Validating,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        Text(stringResource(R.string.onb_login_optional), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.Top) {
            Icon(Icons.Rounded.Lock, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.onb_login_privacy), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

