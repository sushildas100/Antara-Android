package com.sushil.antara.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.sushil.antara.R
import com.sushil.antara.auth.GoogleAccountSession
import com.sushil.antara.auth.YouTubeProfile
import com.sushil.antara.ui.icons.SfIcons
import kotlinx.coroutines.launch

/**
 * Shared compact selector for every visible YouTube account avatar. It opens
 * out of the top bar's, whose photo is [photo] and whose middle is at [button]
 * on the page, and goes back into it before anything else happens.
 */
@Composable
fun AccountProfileSelector(
    accounts: List<GoogleAccountSession>,
    activeAccountId: String?,
    activeProfileId: String?,
    onSelect: (GoogleAccountSession, YouTubeProfile) -> Unit,
    onAddAccount: () -> Unit,
    onRemoveAccount: (GoogleAccountSession) -> Unit,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit,
    photo: String?,
    button: Offset?,
    modifier: Modifier = Modifier,
) {
    val open = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    var leaving by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { open.animateTo(1f, tween(OPENING, easing = Settling)) }
    fun leave(then: () -> Unit = {}) {
        if (leaving) return
        leaving = true
        scope.launch {
            open.animateTo(0f, tween(CLOSING, easing = Settling))
            onDismiss()
            then()
        }
    }
    BackHandler { leave() }
    val personal = stringResource(R.string.personal)
    val brand = stringResource(R.string.brand_account)
    val photos = accounts.flatMap { account ->
        account.profiles.map { profile ->
            AccountPhoto(
                name = profile.name,
                detail = profile.handle.ifBlank { if (profile.isBrandAccount) brand else personal },
                avatar = profile.avatar,
                selected = account.accountId == activeAccountId && profile.profileId == activeProfileId,
                onClick = { leave { onSelect(account, profile) } },
            )
        }
    }.sortedByDescending { it.selected }
    // Signing out takes the whole login with all its channels, so there is one photo for each login.
    val logins = accounts.map { account ->
        val face = account.profiles.firstOrNull { !it.isBrandAccount } ?: account.profiles.firstOrNull()
        AccountPhoto(
            name = account.name.ifBlank { face?.name.orEmpty() }.ifBlank { account.email },
            detail = account.email,
            avatar = face?.avatar,
            onClick = { leave { onRemoveAccount(account) } },
        )
    }
    val scrim = MaterialTheme.colorScheme.scrim
    Box(
        modifier.fillMaxSize()
            .drawBehind { drawRect(scrim, alpha = .48f * open.value) }
            .clickable(remember { MutableInteractionSource() }, indication = null, onClick = { leave() })
            .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom)),
    ) {
        JoinedCard(
            button = button,
            open = { open.value },
            paper = accountWall(),
            // The same hairline the mini player and the nav bar wear.
            edge = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f),
            faceSize = 38.dp,
            faceFrom = AVATAR_SIZE,
            onFace = { leave() },
            face = {
                if (photo != null) {
                    AsyncImage(photo, contentDescription = null, Modifier.fillMaxSize().clip(CircleShape), contentScale = ContentScale.Crop)
                } else {
                    Box(
                        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceVariant, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) { Icon(Icons.Rounded.Person, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
            },
        ) {
            AccountCard(
                photos = photos,
                logins = logins,
                labels = AccountCardLabels(
                    add = stringResource(R.string.connect_addon_add),
                    addAccount = stringResource(R.string.add_account),
                    manage = stringResource(R.string.manage_accounts),
                    settings = stringResource(R.string.settings),
                    done = stringResource(R.string.done),
                    signOut = stringResource(R.string.sign_out),
                    selected = stringResource(R.string.selected_account),
                ),
                icons = AccountCardIcons(manage = SfIcons.Groups, settings = SfIcons.Settings),
                onAdd = { leave(onAddAccount) },
                onSettings = { leave(onOpenSettings) },
                modifier = Modifier.verticalScroll(rememberScrollState()),
            )
        }
    }
}

private const val OPENING = 420
private const val CLOSING = 240

/** Off at once, and a long slowing down into place. */
private val Settling = CubicBezierEasing(0.25f, 0.75f, 0.2f, 1f)
