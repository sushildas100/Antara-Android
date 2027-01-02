package com.sushil.antara.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.sushil.antara.R
import com.sushil.antara.auth.GoogleAccountSession
import com.sushil.antara.auth.YouTubeProfile
import com.sushil.antara.ui.icons.SfIcons

/** Shared compact selector for every visible YouTube account avatar. */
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
    modifier: Modifier = Modifier,
) {
    val personal = stringResource(R.string.personal)
    val brand = stringResource(R.string.brand_account)
    val photos = accounts.flatMap { account ->
        account.profiles.map { profile ->
            AccountPhoto(
                name = profile.name,
                detail = profile.handle.ifBlank { if (profile.isBrandAccount) brand else personal },
                avatar = profile.avatar,
                selected = account.accountId == activeAccountId && profile.profileId == activeProfileId,
                onClick = { onSelect(account, profile); onDismiss() },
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
            onClick = { onRemoveAccount(account) },
        )
    }
    Box(
        modifier.fillMaxSize().background(MaterialTheme.colorScheme.scrim.copy(alpha = .48f))
            .clickable(remember { MutableInteractionSource() }, indication = null, onClick = onDismiss)
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        val shape = RoundedCornerShape(26.dp)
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
            onAdd = onAddAccount,
            onSettings = onOpenSettings,
            modifier = Modifier
                .padding(top = 56.dp, start = 18.dp, end = 18.dp, bottom = 18.dp)
                .widthIn(max = 380.dp)
                .fillMaxWidth()
                .clip(shape)
                // The same hairline the mini player and the nav bar wear.
                .border(0.5.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f), shape)
                .clickable(remember { MutableInteractionSource() }, indication = null, onClick = {}),
        )
    }
}
