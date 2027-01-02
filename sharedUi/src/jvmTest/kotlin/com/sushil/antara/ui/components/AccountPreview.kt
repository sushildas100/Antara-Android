package com.sushil.antara.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshState
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import java.io.File
import org.junit.Test

@OptIn(ExperimentalMaterial3Api::class, ExperimentalComposeUiApi::class, ExperimentalTestApi::class)
class AccountPreview {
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


    private fun person(n: String, on: Boolean = false) = AccountPhoto(n, "@" + n.lowercase().replace(" ", ""), null, on) {}
    private val me = person("Sushil Kumar Das", true)
    private val en = AccountCardLabels("Add", "Add account", "Manage accounts", "Settings", "Done", "Sign out", "Selected")
    private val de = AccountCardLabels("Hinzufügen", "Konto hinzufügen", "Konten verwalten", "Einstellungen", "Fertig", "Abmelden", "Aktiv")

    private fun shoot(name: String, dark: Boolean, people: List<AccountPhoto>, widthDp: Int = 360, rtl: Boolean = false, manage: Boolean = false, labels: AccountCardLabels = en, fontScale: Float = 1f) =
        runSkikoComposeUiTest(androidx.compose.ui.geometry.Size(widthDp * 2f, 460 * 2f), Density(2f, fontScale)) {
            setContent {
                CompositionLocalProvider(LocalLifecycleOwner provides owner, LocalLayoutDirection provides if (rtl) LayoutDirection.Rtl else LayoutDirection.Ltr) {
                    val t = Typography()
                    MaterialTheme(if (dark) darkColorScheme(surface = Color.Black) else lightColorScheme(surface = Color.White),
                        typography = t.copy(titleLarge = t.titleLarge.copy(fontFamily = family), bodyMedium = t.bodyMedium.copy(fontFamily = family), labelLarge = t.labelLarge.copy(fontFamily = family), bodyLarge = t.bodyLarge.copy(fontFamily = family))) {
                        ProvideTextStyle(MaterialTheme.typography.bodyLarge) {
                        Box(Modifier.fillMaxSize().background(if (dark) Color(0xFF000000) else Color(0xFF999999)), contentAlignment = Alignment.TopCenter) {
                            AccountCard(people, people.take(2), labels, AccountCardIcons(Icons.Rounded.Group, Icons.Rounded.Settings), {}, {},
                                Modifier.padding(18.dp).widthIn(max = 380.dp).fillMaxWidth().clip(androidx.compose.foundation.shape.RoundedCornerShape(26.dp)))
                        }
                        }
                    }
                }
            }
            waitForIdle(); Thread.sleep(1500); waitForIdle()
            if (manage) { onNodeWithText(labels.manage).performClick(); waitForIdle() }
            val out = File("build/preview").apply { mkdirs() }
            val image = onRoot().captureToImage().asSkiaBitmap()
            File(out, "$name.png").writeBytes(org.jetbrains.skia.Image.makeFromBitmap(image).encodeToData()!!.bytes)
        }

    private val two = listOf(me, person("Antara Music"))
    private val many = two + person("Meera") + person("Ravi") + person("Blue Room Radio")
    @Test fun a1() = shoot("one-dark", true, listOf(me))
    @Test fun a2() = shoot("one-light", false, listOf(me))
    @Test fun a3() = shoot("two-dark", true, two)
    @Test fun a4() = shoot("two-light", false, two)
    @Test fun a5() = shoot("many-light", false, many)
    @Test fun a6() = shoot("manage-dark", true, two, manage = true)
    @Test fun a7() = shoot("small-de", false, two, widthDp = 320, labels = de, fontScale = 1.3f)
    @Test fun a8() = shoot("rtl", true, two, rtl = true)
    @Test fun a9() = shoot("wide", false, listOf(me), widthDp = 480)
    @Test fun b1() = shoot("none", true, emptyList())
}
