package com.nusha.okuyucu.ui.study

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nusha.okuyucu.App
import com.nusha.okuyucu.data.SavedWord
import com.nusha.okuyucu.ui.Nav
import com.nusha.okuyucu.ui.common.Card
import com.nusha.okuyucu.ui.common.EmptyState
import com.nusha.okuyucu.ui.common.IconBubble
import com.nusha.okuyucu.ui.common.pressable
import com.nusha.okuyucu.ui.reader.DictSheet
import com.nusha.okuyucu.ui.theme.LocalExtra
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun WordsScreen(nav: Nav) {
    val lib by App.store.state.collectAsState()
    var q by remember { mutableStateOf("") }
    var open by remember { mutableStateOf<SavedWord?>(null) }
    var delete by remember { mutableStateOf<SavedWord?>(null) }
    var lookup by remember { mutableStateOf<String?>(null) }
    val tr = Locale("tr")
    val fmt = DateTimeFormatter.ofPattern("d MMM", tr)
    val list = lib.words.filter { q.isBlank() || it.word.contains(q.trim().lowercase(tr)) || it.meaning.lowercase(tr).contains(q.trim().lowercase(tr)) }
    val extra = LocalExtra.current

    LazyColumn(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background), contentPadding = PaddingValues(bottom = 40.dp)) {
        item {
            Column(Modifier.statusBarsPadding().padding(horizontal = 20.dp).padding(top = 12.dp)) {
                IconBubble(Icons.AutoMirrored.Outlined.ArrowBack, "Geri") { nav.pop() }
                Spacer(Modifier.height(22.dp))
                Text("Kelimelerim", style = MaterialTheme.typography.displaySmall)
                Text("${lib.words.size} kelime · TDK Güncel Türkçe Sözlük", style = MaterialTheme.typography.bodyMedium, color = extra.muted)
                Spacer(Modifier.height(16.dp))
                TextField(
                    q, { q = it }, singleLine = true, placeholder = { Text("Ara ya da yeni kelime yaz") },
                    leadingIcon = { Icon(Icons.Outlined.Search, null) },
                    trailingIcon = {
                        if (q.isNotBlank()) TextButton(onClick = { lookup = q }) { Text("TDK'da ara") }
                    },
                    shape = RoundedCornerShape(18.dp),
                    colors = TextFieldDefaults.colors(
                        focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent,
                        focusedContainerColor = extra.subtle, unfocusedContainerColor = extra.subtle,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(12.dp))
            }
        }
        if (lib.words.isEmpty()) item {
            EmptyState(Icons.AutoMirrored.Outlined.MenuBook, "Kelime listen boş", "Okurken bir kelimeye uzun bas, “Sözlük”e dokun ve yıldızla kaydet.")
        }
        items(list, key = { it.word }) { w ->
            Card(Modifier.padding(horizontal = 20.dp, vertical = 5.dp).fillMaxWidth().pressable({ open = w }, { delete = w }), corner = 18.dp) {
                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(w.word, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                        Text(Instant.ofEpochMilli(w.createdAt).atZone(ZoneId.systemDefault()).format(fmt), style = MaterialTheme.typography.labelSmall, color = extra.muted)
                    }
                    Text(w.meaning, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 3, overflow = TextOverflow.Ellipsis)
                    val src = w.docId?.let { lib.docs[it]?.title }
                    if (src != null) Text(src, style = MaterialTheme.typography.labelSmall, color = extra.muted, modifier = Modifier.padding(top = 6.dp))
                }
            }
        }
    }
    open?.let { w -> DictSheet(w.word, w.docId ?: "") { open = null } }
    lookup?.let { w -> DictSheet(w, "") { lookup = null } }
    delete?.let { w ->
        AlertDialog(
            onDismissRequest = { delete = null }, shape = RoundedCornerShape(28.dp),
            title = { Text("“${w.word}” listeden çıkarılsın mı?") },
            confirmButton = { TextButton(onClick = { App.store.update { s -> s.copy(words = s.words.filterNot { it.word == w.word }) }; delete = null }) { Text("Çıkar", color = MaterialTheme.colorScheme.error) } },
            dismissButton = { TextButton(onClick = { delete = null }) { Text("Vazgeç") } },
        )
    }
}
