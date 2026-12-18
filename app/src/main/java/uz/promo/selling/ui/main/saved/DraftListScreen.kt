package uz.promo.selling.ui.main.saved

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import uz.promo.selling.R
import uz.promo.selling.domain.drafts.DraftRef
import java.text.DateFormat
import java.util.Date

@Composable
fun DraftListRoute(onBack: () -> Unit, onOpen: (String) -> Unit) {
    val model = hiltViewModel<DraftListViewModel>()
    val state by model.state.collectAsState()
    var removing by remember { mutableStateOf<DraftRef?>(null) }
    val date = remember { DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT) }
    LaunchedEffect(Unit) { model.accept(DraftListIntent.Load) }
    LibraryPage(stringResource(R.string.library_drafts), onBack) {
        Text(stringResource(R.string.draft_private), Modifier.padding(16.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        when {
            state.loading -> LinearProgressIndicator(Modifier.fillMaxWidth())
            state.failed -> TextButton(onClick = { model.accept(DraftListIntent.Load) }) {
                Text(stringResource(R.string.draft_failed) + " " + stringResource(R.string.library_retry))
            }
            state.rows.isEmpty() -> Text(stringResource(R.string.draft_empty), Modifier.padding(16.dp))
            else -> LazyColumn(
                contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(state.rows, key = { it.ref.id.toString() }) { row ->
                    OutlinedCard(Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f).clickable { onOpen(row.ref.id.toString()) }.padding(16.dp)) {
                                Text(row.title.ifBlank { stringResource(R.string.draft_untitled) },
                                    style = MaterialTheme.typography.titleMedium, maxLines = 2)
                                Text(date.format(Date(row.updated)), style = MaterialTheme.typography.bodySmall)
                            }
                            IconButton({ removing = row.ref }) {
                                Icon(Icons.Outlined.Delete, stringResource(R.string.library_delete))
                            }
                        }
                    }
                }
            }
        }
    }
    removing?.let { ref ->
        ConfirmRemoval(R.string.draft_delete, { removing = null }) {
            removing = null
            model.accept(DraftListIntent.Remove(ref))
        }
    }
}
