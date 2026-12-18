package uz.promo.selling.ui.main.add

import androidx.compose.material3.OutlinedButton
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import uz.promo.selling.R
import uz.promo.selling.ui.theme.MarketInk
import uz.promo.selling.ui.theme.MarketLime
import uz.promo.selling.ui.theme.MarketTag

@Composable
fun CreatePostChooserView(
    onCreateWithAi: () -> Unit,
    onCreateManually: () -> Unit,
    modifier: Modifier = Modifier,
    onDrafts: (() -> Unit)? = null,
) {
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(stringResource(R.string.ai_how_to_post), style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold)
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(MarketLime)
                .clickable(role = Role.Button, onClick = onCreateWithAi)
                .padding(start = 20.dp, end = 16.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.browse_draft), Modifier.weight(1f).padding(top = 16.dp),
                    color = MarketInk, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
                MarketTag(Modifier.width(90.dp))
            }
            Text(stringResource(R.string.browse_intro), color = MarketInk)
            Row(
                Modifier.background(MarketInk, RoundedCornerShape(50))
                    .padding(horizontal = 16.dp, vertical = 13.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Default.AutoAwesome, null, tint = MarketLime, modifier = Modifier.size(19.dp))
                Text(stringResource(R.string.browse_start), color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = .46f))
                .clickable(role = Role.Button, onClick = onCreateManually).padding(18.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Icon(Icons.Default.Edit, null)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(stringResource(R.string.ai_create_manually_title), fontWeight = FontWeight.Bold)
                Text(stringResource(R.string.ai_create_manually_subtitle), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (onDrafts != null) {
            OutlinedButton(onClick = onDrafts, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.library_drafts))
            }
        }
    }
}
