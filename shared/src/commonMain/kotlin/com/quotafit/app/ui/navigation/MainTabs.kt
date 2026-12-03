package com.quotafit.app.ui.navigation

import com.quotafit.shared.resources.*

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/** The app's main sections: pages turned with a finger or with the icons floating at the bottom. */
enum class MainTab(val label: StringResource, val icon: ImageVector) {
    HOME(Res.string.nav_home, Icons.Default.Home),
    WORKOUTS(Res.string.nav_workouts, Icons.Default.FitnessCenter),
    FOOD(Res.string.nav_food, Icons.Default.RestaurantMenu)
}

/** Space a tab's screen leaves at the bottom so its last items can scroll above the floating icons. */
val LocalMainBarPadding = compositionLocalOf { 0.dp }

/** Content padding of a tab page: 16 dp around, plus room for the floating icons at the bottom. */
@Composable
fun mainTabPagePadding(top: Dp = 16.dp): PaddingValues =
    PaddingValues(start = 16.dp, end = 16.dp, top = top, bottom = 16.dp + LocalMainBarPadding.current)

private val BarHeight = 64.dp
private val BarMargin = 8.dp
/** Dark, see-through glass of the capsule; the same in light and dark themes. */
private val GlassTop = Color(0xFF2A2D31).copy(alpha = 0.82f)
private val GlassBottom = Color(0xFF15171A).copy(alpha = 0.88f)

/**
 * How much the droplet stretches at [position] (current page plus how far it is turned):
 * none when a page rests, most when it is half way to the next one.
 */
fun dropletStretch(position: Float): Float {
    val fraction = position - position.toInt()
    return sin(fraction * PI.toFloat()).let { if (abs(it) < 1e-4f) 0f else it }
}

/**
 * The three main screens as pages that follow the finger, with the icon bar floating over them.
 * Inner horizontal pagers (such as the workout tabs) scroll first; past their edge the page turns.
 */
@Composable
fun MainTabsPager(state: PagerState, modifier: Modifier = Modifier, page: @Composable (MainTab) -> Unit) {
    val scope = rememberCoroutineScope()
    Box(modifier.fillMaxSize()) {
        CompositionLocalProvider(LocalMainBarPadding provides BarHeight + BarMargin * 2) {
            HorizontalPager(state, Modifier.fillMaxSize(), beyondViewportPageCount = 1, key = { it }) { index ->
                page(MainTab.entries[index])
            }
        }
        Box(Modifier.align(Alignment.BottomCenter)) {
            MainNavigationBar(state.currentPage + state.currentPageOffsetFraction) { tab ->
                scope.launch { state.animateScrollToPage(tab.ordinal) }
            }
        }
    }
}

/**
 * The icons on a dark "liquid glass" capsule that is only as wide as the buttons, with a lighter
 * glass droplet under the current one. [position] is the current
 * page plus how far it is turned, so the droplet glides and stretches together with the finger.
 * The tab name is the icon's description for screen readers.
 */
@Composable
fun MainNavigationBar(position: Float, onSelect: (MainTab) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val dropletShape = RoundedCornerShape(26.dp)
    val capsule = RoundedCornerShape(32.dp)
    BoxWithConstraints(
        Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 56.dp, vertical = BarMargin).height(BarHeight)
            .shadow(18.dp, capsule, ambientColor = Color.Black.copy(alpha = 0.35f), spotColor = Color.Black.copy(alpha = 0.45f))
            .background(Brush.verticalGradient(listOf(GlassTop, GlassBottom)), capsule)
            .border(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.22f), Color.White.copy(alpha = 0.04f))), capsule)
    ) {
        val slot: Dp = maxWidth / MainTab.entries.size
        val stretch = dropletStretch(position)
        Box(
            Modifier.offset(x = slot * position).width(slot).fillMaxHeight().padding(6.dp)
                .graphicsLayer { scaleX = 1f + 0.35f * stretch; scaleY = 1f - 0.12f * stretch }
                .shadow(10.dp, dropletShape, ambientColor = scheme.primary.copy(alpha = 0.3f),
                    spotColor = Color.Black.copy(alpha = 0.25f))
                .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.16f), Color.White.copy(alpha = 0.06f))),
                    dropletShape)
                .background(Brush.verticalGradient(listOf(scheme.primary.copy(alpha = 0.28f), scheme.primary.copy(alpha = 0.12f))),
                    dropletShape)
                .border(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.45f), scheme.primary.copy(alpha = 0.15f))),
                    dropletShape)
        )
        Row(Modifier.fillMaxSize()) {
            MainTab.entries.forEach { tab ->
                val closeness = (1f - abs(position - tab.ordinal)).coerceIn(0f, 1f)
                Box(
                    Modifier.weight(1f).fillMaxHeight().selectable(
                        selected = closeness > 0.5f, role = Role.Tab,
                        interactionSource = remember { MutableInteractionSource() }, indication = null,
                        onClick = { onSelect(tab) }),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(tab.icon, contentDescription = stringResource(tab.label),
                        tint = lerp(Color.White.copy(alpha = 0.7f), scheme.primary, closeness),
                        modifier = Modifier.size(24.dp + 3.dp * closeness))
                }
            }
        }
    }
}
