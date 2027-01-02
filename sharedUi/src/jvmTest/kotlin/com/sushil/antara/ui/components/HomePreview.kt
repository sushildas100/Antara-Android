package com.sushil.antara.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshState
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.*
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.platform.Font
import androidx.compose.ui.unit.*
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.sushil.antara.data.model.*
import com.sushil.antara.ui.screens.HomeScreen
import java.io.File
import org.junit.Test

@OptIn(ExperimentalMaterial3Api::class, ExperimentalComposeUiApi::class, ExperimentalTestApi::class)
class HomePreview {
    private val owner = object : LifecycleOwner {
        override val lifecycle = LifecycleRegistry.createUnsafe(this).apply { currentState = Lifecycle.State.RESUMED }
    }
    private val family = FontFamily(
        File("../app/src/main/res/font").listFiles()!!.filter { it.extension in listOf("ttf", "otf") && "sf" in it.name }.mapNotNull { f ->
            val w = when {
                "semi" in f.name -> FontWeight.SemiBold
                "heavy" in f.name -> FontWeight.ExtraBold
                "bold" in f.name -> FontWeight.Bold
                "medium" in f.name -> FontWeight.Medium
                "regular" in f.name -> FontWeight.Normal
                else -> null
            }
            w?.let { Font(f, it) }
        },
    )

    private fun stub(type: Class<*>): Any = java.lang.reflect.Proxy.newProxyInstance(
        javaClass.classLoader, arrayOf(type),
    ) { _, m, _ ->
        val r = m.returnType
        when {
            r == java.lang.Boolean.TYPE -> false
            r == Integer.TYPE -> 0
            r == java.lang.Long.TYPE -> 0L
            r == java.lang.Float.TYPE -> 0f
            r == Set::class.java -> emptySet<Any>()
            r == Map::class.java -> emptyMap<Any, Any>()
            r == List::class.java -> emptyList<Any>()
            r == String::class.java -> ""
            r == kotlinx.coroutines.flow.StateFlow::class.java -> kotlinx.coroutines.flow.MutableStateFlow(false)
            r.isInterface && r.name.startsWith("com.sushil") -> stub(r)
            else -> null
        }
    }

    init {
        com.sushil.antara.ui.AppUi.install(stub(com.sushil.antara.ui.AppUiHost::class.java) as com.sushil.antara.ui.AppUiHost)
        com.sushil.antara.ui.player.PlayerPlatform.install(stub(com.sushil.antara.ui.player.PlayerHost::class.java) as com.sushil.antara.ui.player.PlayerHost)
    }

    private fun shoot(
        name: String, dark: Boolean, playing: Boolean, end: Boolean, widthDp: Int = 360, heightDp: Int = 480, fest: Boolean = false, scrollDp: Int = 0,
        actionsDp: Int = 44, rtl: Boolean = false, swipe: Boolean = false, times: List<Int> = listOf(2000),
    ) {
        previewPlain = !fest
        runSkikoComposeUiTest(androidx.compose.ui.geometry.Size(widthDp * 2f, heightDp * 2f), Density(2f)) {
        mainClock.autoAdvance = false
        setContent {
            CompositionLocalProvider(
                LocalLifecycleOwner provides owner,
                LocalLayoutDirection provides if (rtl) LayoutDirection.Rtl else LayoutDirection.Ltr,
            ) {
                val t = Typography()
                MaterialTheme(
                    colorScheme = if (dark) darkColorScheme(background = Color.Black, surface = Color.Black, onBackground = Color.White, onSurface = Color.White, surfaceVariant = Color(0xFF6A4AA8))
                    else lightColorScheme(background = Color.White, surface = Color.White, onBackground = Color.Black, onSurface = Color.Black, surfaceVariant = Color(0xFF8E6AD0)),
                    typography = Typography(
                        displayLarge = t.displayLarge.copy(fontFamily = family, fontSize = 34.sp),
                        labelLarge = t.labelLarge.copy(fontFamily = family),
                        titleLarge = t.titleLarge.copy(fontFamily = family),
                    ),
                ) {
                    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                        HomeScreen(
                            state = UiState.Success(listOf(
                                shelf("New releases"), shelf("Quick picks", ShelfLayout.LIST), shelf("Listen again"), shelf("Recommended music videos", ShelfLayout.VIDEO), shelf("Albums for you"))),
                            topPicks = listOf(TopPickKind.PERSONAL_STATION, TopPickKind.DISCOVERY_STATION).map { TopPick(it) } + TopPickMood.entries.take(3).map { TopPick(TopPickKind.MOOD, mood = it) },
                            onTopPickClick = { _, _ -> }, onMoodClick = { _, _ -> }, listenerName = "Sushil", artworkMotion = false,
                            listState = remember { LazyListState(if (end) 99 else 0, scrollDp * 2) },
                            onItemClick = { _, _ -> }, onRetry = {}, refreshing = false, onRefresh = {},
                            pullState = remember { PullToRefreshState() },
                            contentPadding = PaddingValues(top = 96.dp, bottom = 130.dp),
                            title = "Listen now", isPlaying = playing, atEnd = true,
                            chips = List(6) { HomeChip(listOf("Romance", "Party", "Relax", "Workout", "Focus", "Sleep")[it], "p$it") }, onChipSelect = {},
                        )
                        Box(
                            Modifier.align(Alignment.TopEnd).padding(top = 36.dp, end = 16.dp)
                                .size(actionsDp.dp, 44.dp).background(Color.Gray, CircleShape),
                        )
                    }
                }
            }
        }
        val out = File("build/preview").apply { mkdirs() }
        var ms = 0
        if (swipe) {
            mainClock.advanceTimeBy(600)
            onAllNodesWithText("Monsoon Tape and Other Songs")[0].performTouchInput { down(center); repeat(6) { moveBy(androidx.compose.ui.geometry.Offset(-20f, 0f)); advanceEventTime(40) }; up() }
        }
        for (until in times) {
            mainClock.advanceTimeBy((until - ms).toLong()); ms = until
            val image = onRoot().captureToImage().asSkiaBitmap()
            val png = org.jetbrains.skia.Image.makeFromBitmap(image).encodeToData()!!.bytes
            File(out, "$name${if (times.size > 1) "-$until" else ""}.png").writeBytes(png)
        }
        }
    }

    private fun shelf(title: String, layout: ShelfLayout = ShelfLayout.CARDS) = HomeShelf(title, List(8) { ShelfItem(listOf("Night Drive", "Monsoon Tape and Other Songs", "Golden Hour", "Blue Room", "Haldi", "Late Train", "Gulmohar", "Low Tide")[it], listOf("Album", "Single • Meera", "Aarav")[it % 3], null, if (layout == ShelfLayout.CARDS) null else "v$title$it", "b$title$it") }, layout = layout)
    @Test fun light() = shoot("light", false, true, false, heightDp = 2700, times = listOf(1000))
    @Test fun dark() = shoot("dark", true, true, false, heightDp = 2700, times = listOf(1000))
    @Test fun big() = shoot("big", true, true, false, widthDp = 412, heightDp = 1500, times = listOf(1000))
    @Test fun small() = shoot("small", false, true, false, widthDp = 320, heightDp = 1500, times = listOf(1000))
    @Test fun fest() = shoot("fest", false, true, false, fest = true, times = listOf(1000))
    @Test fun scrolled() = shoot("scrolled", true, true, false, heightDp = 800, scrollDp = 120, times = listOf(1000))
    @Test fun rtl() = shoot("rtl", true, true, false, rtl = true, heightDp = 1200, times = listOf(1000))
    @Test fun wide() = shoot("wide", false, true, false, widthDp = 900, heightDp = 1500, times = listOf(1000))
    @Test fun swiped() = shoot("swiped", false, true, false, heightDp = 1200, swipe = true, times = listOf(1000))
    @Test fun tv() {
        runSkikoComposeUiTest(androidx.compose.ui.geometry.Size(1920f, 1080f), Density(2f)) {
            mainClock.autoAdvance = false
            setContent {
                CompositionLocalProvider(LocalLifecycleOwner provides owner) {
                    Box(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color(0xFF2A2A30), Color(0xFF08080B))))) {
                        Spacer(Modifier.fillMaxWidth().height(69.dp).tvHeadString(Color.Black))
                        Box(Modifier.padding(start = 38.dp, top = 24.dp).size(32.dp, 21.dp).background(Color.White))
                        Box(Modifier.align(Alignment.TopCenter).padding(top = 18.dp).size(430.dp, 37.dp).background(Color.White.copy(alpha = 0.08f), CircleShape))
                        Box(Modifier.align(Alignment.TopEnd).padding(top = 18.dp, end = 38.dp).size(32.dp).background(Color.Gray, CircleShape))
                        Column(Modifier.padding(top = 69.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
                            listOf(Triple(163.dp, 51.dp, false), Triple(131.dp, 37.dp, true)).forEach { (w, more, named) ->
                                Column {
                                    Text("Top Picks for You", Modifier.padding(start = 38.dp), color = Color.White, fontFamily = family, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 20.sp)
                                    Row(Modifier.fillMaxWidth().wrapContentWidth(Alignment.Start, unbounded = true).padding(start = 38.dp, top = 11.dp, bottom = 14.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                        repeat(8) { Column(Modifier.size(w, w + more)) { Box(Modifier.size(w, if (named) w else w + more).background(Color(0xFF7B2FF7), androidx.compose.foundation.shape.RoundedCornerShape(10.dp))); if (named) Text("Monsoon Tape", color = Color.White, fontSize = 12.sp) } }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            mainClock.advanceTimeBy(500)
            val png = org.jetbrains.skia.Image.makeFromBitmap(onRoot().captureToImage().asSkiaBitmap()).encodeToData()!!.bytes
            File(File("build/preview").apply { mkdirs() }, "tv.png").writeBytes(png)
        }
    }
}
