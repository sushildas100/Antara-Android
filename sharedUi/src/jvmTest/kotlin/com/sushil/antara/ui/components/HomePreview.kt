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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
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
        actionsDp: Int = 44, rtl: Boolean = false, swipe: Boolean = false, times: List<Int> = listOf(2000), open: Float? = null, two: Boolean = false, noButton: Boolean = false, fontScale: Float = 1f,
    ) {
        previewPlain = !fest
        runSkikoComposeUiTest(androidx.compose.ui.geometry.Size(widthDp * 2f, heightDp * 2f), Density(2f, fontScale)) {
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
                        if (open != null) {
                            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = .48f * open))) {
                                val x = if (rtl) 38f else widthDp - 38f
                                JoinedCard(
                                    button = if (noButton) null else androidx.compose.ui.geometry.Offset(x * 2, 58f * 2), open = { open }, paper = accountWall(),
                                    edge = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f), faceSize = 38.dp, faceFrom = 28.dp, onFace = {},
                                    face = { Box(Modifier.fillMaxSize().background(Color(0xFF35618E), CircleShape)) },
                                ) {
                                    AccountCard(
                                        photos = listOf(AccountPhoto("Sushil Kumar Das", "@sushilkumardas5664", null, true) {}) + if (two) listOf(AccountPhoto("Antara Music", "@antara", null) {}) else emptyList(),
                                        logins = listOf(AccountPhoto("Sushil Kumar Das", "@sushilkumardas5664", null) {}),
                                        labels = AccountCardLabels("Add", "Add account", "Manage accounts", "Settings", "Done", "Sign out", "Selected"),
                                        icons = AccountCardIcons(Icons.Rounded.Group, Icons.Rounded.Settings), onAdd = {}, onSettings = {},
                                        modifier = Modifier.verticalScroll(androidx.compose.foundation.rememberScrollState()),
                                    )
                                }
                            }
                        }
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
    private fun card(name: String, open: Float, dark: Boolean = true, w: Int = 360, h: Int = 620, rtl: Boolean = false, two: Boolean = false, noButton: Boolean = false, font: Float = 1f) =
        shoot(name, dark, true, false, widthDp = w, heightDp = h, rtl = rtl, times = listOf(800), open = open, two = two, noButton = noButton, fontScale = font)
    @Test fun steps() { for (o in listOf(5, 15, 30, 50, 75, 100)) { card("d$o", o / 100f); card("l$o", o / 100f, dark = false) } }
    @Test fun rtl() { card("rtl50", .5f, rtl = true, two = true); card("rtl100", 1f, rtl = true, two = true) }
    @Test fun small() = card("small", 1f, dark = false, w = 320, h = 480, font = 1.4f, two = true)
    @Test fun wide() = card("wide", 1f, w = 800, h = 600)
    @Test fun flat() = card("flat", 1f, w = 740, h = 340)
    @Test fun lost() = card("lost", 1f, noButton = true)
}
