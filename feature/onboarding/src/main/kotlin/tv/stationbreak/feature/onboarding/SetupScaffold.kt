// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import tv.stationbreak.core.ui.LocalScreenFit
import tv.stationbreak.core.ui.ScreenLayout
import tv.stationbreak.core.ui.SetType
import tv.stationbreak.core.ui.SlateScaffold
import tv.stationbreak.core.ui.rememberSlateBackdrop
import tv.stationbreak.core.ui.stan.StanHost
import tv.stationbreak.core.ui.stan.StanHostMoment
import tv.stationbreak.core.ui.stan.StanHostRecorder
import tv.stationbreak.core.ui.stan.StanMood
import tv.stationbreak.core.ui.stan.StanRenderer
import tv.stationbreak.core.ui.stan.rememberStanRenderer

/** How long with no key before Stan dozes off (spec 2026-11-18, "Dozing"). */
internal const val DOZE_AFTER_MS = 60_000L

/**
 * Below this height Stan is left out: the docked keyboard or a short window has squeezed the screen, and he must never
 * crowd the form (Review Focus 1).
 */
internal val MIN_HOST_HEIGHT = 400.dp

/**
 * Stan's column: the host's 320 dp and a 24 dp gap, so a full-width control at the form's edge, focused, still clears
 * him with room to spare.
 */
private val HOST_COLUMN = 344.dp

/** The dark wash over the backdrop on setup screens (SPEC 3.9): radial `#060E0C` at 30%, 42% and 55% opacity. */
private val WASH =
    Brush.radialGradient(
        0f to Color(0xFF060E0C).copy(alpha = .30f),
        .5f to Color(0xFF060E0C).copy(alpha = .42f),
        1f to Color(0xFF060E0C).copy(alpha = .55f),
    )

/** Test tags for the scaffold. [HOST] is on a wrapper outside Stan's cleared node: Stan himself has no semantics. */
internal object SetupScaffoldTags {
    const val HOST = "setupScaffold.host"
}

/**
 * Counts down to Stan's doze: [dozing] turns true [afterMillis] after the last [poke], while [run] is running and
 * enabled. A poke wakes him at once.
 */
internal class DozeTimer(
    private val afterMillis: Long = DOZE_AFTER_MS,
) {
    private val keys = MutableStateFlow(0L)
    private val asleep = MutableStateFlow(false)
    val dozing: StateFlow<Boolean> = asleep.asStateFlow()

    /** A key was pressed. */
    fun poke() {
        asleep.value = false
        keys.update { it + 1 }
    }

    /** Counts while [enabled]; disabled, he stays awake (a dialog has the keys, so no key here means nothing). */
    suspend fun run(enabled: Boolean) {
        asleep.value = false
        if (!enabled) return
        keys.collectLatest {
            asleep.value = false
            delay(afterMillis)
            asleep.value = true
        }
    }
}

/**
 * Whether Stan may doze with [cue] up: not with no Stan, not while [covered] (a dialog has the keys, so no key here
 * means nothing), and not while he is busy: the first sync runs for minutes with no key, and dozing off mid-aerial
 * would read wrong.
 */
internal fun dozes(
    cue: StanCue?,
    covered: Boolean,
): Boolean = cue != null && !covered && cue.mood != StanMood.Busy

/**
 * Where Stan stands on a [SetupScaffold]. [Corner] is a form's: content on the left, Stan in the bottom-right corner.
 * [Centre] is the launch check's: Stan, then the content, in one centred column, with no sign-off row (the wordmark is
 * in the content). [Split] is the first sync's: Stan on the left, the content on the right, both centred.
 */
internal enum class SetupStage { Corner, Centre, Split }

/**
 * A setup screen with Stan as its host: the screen-lift ground, [content] on the left, and Stan's column, always
 * reserved, in the bottom-right corner inside the safe area, so the two never overlap and the content never moves when
 * Stan comes or goes.
 *
 * Layout contract: [content] gets the whole-screen safe area as [PaddingValues], with no end padding (Stan's column
 * keeps its own inset). A screen applies it inside its scroll area, replacing the top with its own offset if it has
 * one ([withTop]). It must not measure the safe area on its own box, which is narrower than the screen.
 *
 * [cue] null leaves the column empty. Below [MIN_HOST_HEIGHT] Stan is left out. After [DOZE_AFTER_MS] with no key he
 * dozes, unless he is busy ([dozes]); any key, or a new [cue], wakes him, and the key still reaches the content.
 * [covered] is true while a dialog window is over the screen: its keys never pass through here, so the timer stops,
 * and Stan, unseen, is not drawn.
 *
 * [fullWidth] (only with no [cue]) lets [content] span the whole screen, with the full safe area, so a plain line is
 * centred on the screen; the column stays reserved, and [content] keeps its place in the tree, so nothing restarts
 * when it narrows again. [renderer] defaults to one per screen; the app may hoist one across the setup destinations
 * later. [stanRecorder] and [stanFreezeAt] are [StanHost]'s freeze: the one keeps Stan's last drawn moment, the other
 * holds him on one. With a [stage] other than [SetupStage.Corner] the content gets no padding and Stan stands beside
 * it ([cue] is then needed).
 */
@Suppress("LongParameterList") // A scaffold's slots and switches, each defaulted, as Material's Scaffold has.
@Composable
internal fun SetupScaffold(
    cue: StanCue?,
    modifier: Modifier = Modifier,
    covered: Boolean = false,
    fullWidth: Boolean = false,
    stage: SetupStage = SetupStage.Corner,
    renderer: StanRenderer = rememberStanRenderer(),
    stanRecorder: StanHostRecorder? = null,
    stanFreezeAt: StanHostMoment? = null,
    content: @Composable (PaddingValues) -> Unit,
) {
    val timer = remember { DozeTimer() }
    LaunchedEffect(timer, covered, cue) { timer.run(enabled = dozes(cue, covered)) }
    val dozing by timer.dozing.collectAsState()
    SlateScaffold(modifier, backdrop = rememberSlateBackdrop(), signOff = stage != SetupStage.Centre) {
        SetupTheme {
            BoxWithConstraints(
                Modifier
                    .fillMaxSize()
                    .background(WASH)
                    .onPreviewKeyEvent {
                        timer.poke()
                        false
                    },
            ) {
                val screen = DpSize(maxWidth, maxHeight)
                val fit = LocalScreenFit.current
                val safe = ScreenLayout.safeArea(screen, fit)
                val spanning = fullWidth && cue == null
                val contentPadding = safeAreaPadding(screen, fit, top = safe.top, end = spanning)
                val endInset = screen.width - safe.right
                val bottomInset = screen.height - safe.bottom
                val column = HOST_COLUMN + endInset
                val stan: @Composable () -> Unit = {
                    if (cue != null && !covered && screen.height >= MIN_HOST_HEIGHT) {
                        Box(Modifier.testTag(SetupScaffoldTags.HOST)) {
                            StanHost(
                                mood = if (dozing) StanMood.Dozing else cue.mood,
                                line = cue.line?.let { stringResource(it) },
                                renderer = renderer,
                                freezeAt = stanFreezeAt,
                                recorder = stanRecorder,
                            )
                        }
                    }
                }
                val insets = PaddingValues(end = endInset, bottom = bottomInset)
                StageLayout(stage, contentPadding, insets, column, spanning, stan, content)
            }
        }
    }
}

/** [SetupScaffold]'s placement of Stan and the content for [stage]; [insets] are the safe area's, [column] Stan's. */
@Suppress("LongParameterList") // The stage, the safe area's padding and insets, Stan's column, and the two slots.
@Composable
private fun StageLayout(
    stage: SetupStage,
    contentPadding: PaddingValues,
    insets: PaddingValues,
    column: Dp,
    spanning: Boolean,
    stan: @Composable () -> Unit,
    content: @Composable (PaddingValues) -> Unit,
) {
    when (stage) {
        SetupStage.Corner -> {
            Box(Modifier.fillMaxSize()) {
                val contentEnd = if (spanning) 0.dp else column
                Box(Modifier.fillMaxSize().padding(end = contentEnd)) { content(contentPadding) }
                Box(
                    Modifier
                        .align(Alignment.BottomEnd)
                        .width(column)
                        .fillMaxHeight()
                        .padding(insets),
                    contentAlignment = Alignment.BottomEnd,
                ) { stan() }
            }
        }

        SetupStage.Centre -> {
            Column(
                Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                stan()
                content(PaddingValues())
            }
        }

        SetupStage.Split -> {
            val end = insets.calculateRightPadding(LayoutDirection.Ltr)
            Row(
                Modifier.fillMaxSize().padding(contentPadding).padding(end = end),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { stan() }
                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) { content(PaddingValues()) }
            }
        }
    }
}

/**
 * The set's faces for a setup screen's text (SPEC 2.2): Jost for headings, Plus Jakarta Sans for body text, buttons and
 * fields, over the app's sizes, so nothing falls back to the app-wide Archivo or the system face.
 */
@Composable
internal fun SetupTheme(content: @Composable () -> Unit) {
    val base = MaterialTheme.typography
    val typography =
        remember(base) {
            fun TextStyle.jost() = copy(fontFamily = SetType.Jost, fontWeight = FontWeight.Bold)

            fun TextStyle.ui() = copy(fontFamily = SetType.Ui)
            base.copy(
                displayLarge = base.displayLarge.jost(),
                displayMedium = base.displayMedium.jost(),
                displaySmall = base.displaySmall.jost(),
                headlineLarge = base.headlineLarge.jost(),
                headlineMedium = base.headlineMedium.jost(),
                headlineSmall = base.headlineSmall.jost(),
                titleLarge = base.titleLarge.ui(),
                titleMedium = base.titleMedium.ui(),
                titleSmall = base.titleSmall.ui(),
                bodyLarge = base.bodyLarge.ui(),
                bodyMedium = base.bodyMedium.ui(),
                bodySmall = base.bodySmall.ui(),
                labelLarge = base.labelLarge.ui(),
                labelMedium = base.labelMedium.ui(),
                labelSmall = base.labelSmall.ui(),
            )
        }
    MaterialTheme(
        colorScheme = MaterialTheme.colorScheme,
        shapes = MaterialTheme.shapes,
        typography = typography,
        content = content,
    )
}
