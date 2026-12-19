package uz.promo.selling.ui.main.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import uz.promo.selling.R

/** The profile tab without an account: everything that works on the device alone, plus one way in. */
@Composable
internal fun GuestProfile(
    onLogin: () -> Unit,
    onAppearance: () -> Unit,
    onNotificationSettings: () -> Unit,
    onHelp: () -> Unit,
    onLanguageChanged: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = 8.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        GuestCard(onLogin)
        ProfileSection(title = stringResource(R.string.section_general)) {
            AppLanguage(onLanguageChanged)
            RowDivider()
            ProfileColumnItem(
                imageVector = Icons.Filled.DarkMode,
                title = stringResource(R.string.change_theme),
                onItemClicked = onAppearance,
            )
            RowDivider()
            ProfileColumnItem(
                imageVector = Icons.Filled.NotificationsActive,
                title = stringResource(R.string.notif_settings),
                onItemClicked = onNotificationSettings,
            )
        }
        ProfileSection(title = stringResource(R.string.section_support)) {
            AboutAppAndContactWithUs(toHelp = onHelp)
        }
        // The floating bottom bar covers the tail of the page.
        Spacer(Modifier.height(96.dp))
    }
}

@Composable
private fun GuestCard(onLogin: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            stringResource(R.string.guest_title),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
        )
        Text(
            stringResource(R.string.guest_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Button(
            onClick = onLogin,
            modifier = Modifier.padding(top = 8.dp).fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(14.dp),
        ) { Text(stringResource(R.string.login_action)) }
    }
}

@Composable
private fun RowDivider() {
    HorizontalDivider(Modifier.padding(horizontal = 24.dp), thickness = 0.5.dp)
}
