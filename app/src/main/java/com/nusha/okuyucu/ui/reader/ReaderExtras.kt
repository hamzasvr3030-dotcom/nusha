@file:OptIn(ExperimentalMaterial3Api::class)

package com.nusha.okuyucu.ui.reader

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import com.nusha.okuyucu.App
import com.nusha.okuyucu.data.DictResult
import com.nusha.okuyucu.data.FlashCard
import com.nusha.okuyucu.data.SavedWord
import com.nusha.okuyucu.data.Store
import com.nusha.okuyucu.pdf.Affine
import com.nusha.okuyucu.pdf.PdfDoc
import com.nusha.okuyucu.ui.common.ProgressLine
import com.nusha.okuyucu.ui.theme.LocalExtra
import com.nusha.okuyucu.ui.theme.TabularNums

/** PDF'in bir bölgesini resim olarak çizer (kart arka yüzü). */
suspend fun renderRegion(pdf: PdfDoc, page: Int, r: FloatArray, width: Int): ImageBitmap? {
    val w = r[2] - r[0]; val h = r[3] - r[1]
    if (w <= 0 || h <= 0 || page >= pdf.pageCount) return null
    val s = width / w
    val hp = (h * s).toInt().coerceIn(1, 4000)
    val t = Affine.translate(-r[0], -r[1]).then(Affine.scale(s))
    return pdf.render(page, t, width, hp)?.asImageBitmap()
}

/** Seçilen bölgeden formül kartı oluşturma penceresi. */
@Composable
fun CardCreateDialog(pdf: PdfDoc, docId: String, page: Int, rect: FloatArray, suggested: String, onDone: () -> Unit) {
    var title by remember { mutableStateOf(suggested.trim().replace(Regex("\\s+"), " ").take(60)) }
    val preview by produceState<ImageBitmap?>(null) { value = renderRegion(pdf, page, rect, 900) }
    AlertDialog(
        onDismissRequest = onDone, shape = RoundedCornerShape(28.dp),
        title = { Text("Formül kartı", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column {
                Box(
                    Modifier.fillMaxWidth().heightIn(min = 60.dp, max = 220.dp).clip(RoundedCornerShape(12.dp)).background(Color.White),
                    contentAlignment = Alignment.Center,
                ) {
                    preview?.let { Image(it, null, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxWidth()) }
                        ?: CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
                }
                Spacer(Modifier.height(6.dp))
                Text("Kartın arka yüzü (cevap)", style = MaterialTheme.typography.bodySmall, color = LocalExtra.current.muted)
                Spacer(Modifier.height(14.dp))
                OutlinedTextField(
                    title, { title = it }, singleLine = true, label = { Text("Ön yüz (soru)") },
                    placeholder = { Text("Örn. Hooke yasası") }, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val card = FlashCard(Store.newId(), docId, page, rect, title.ifBlank { "Sayfa ${page + 1}" }, System.currentTimeMillis())
                App.store.update { it.copy(cards = it.cards + card) }
                App.toast("Kart eklendi")
                onDone()
            }) { Text("Kartı kaydet") }
        },
        dismissButton = { TextButton(onClick = onDone) { Text("Vazgeç") } },
    )
}

/** TDK sözlük sonucu. */
@Composable
fun DictSheet(raw: String, docId: String, onDismiss: () -> Unit) {
    val lib by App.store.state.collectAsState()
    val result by produceState<DictResult?>(null, raw) { value = App.dictionary.lookup(raw) }
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = state, containerColor = MaterialTheme.colorScheme.surface) {
        Column(Modifier.navigationBarsPadding().heightIn(max = 620.dp).verticalScroll(rememberScrollState()).padding(horizontal = 24.dp).padding(bottom = 24.dp)) {
            if (Translate.looksEnglish(raw)) { EnglishEntry(raw.trim(), docId); Spacer(Modifier.height(18.dp)) }
            Text("TDK Güncel Türkçe Sözlük", style = MaterialTheme.typography.labelSmall, color = LocalExtra.current.muted)
            Spacer(Modifier.height(6.dp))
            when (val r = result) {
                null -> Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(12.dp))
                    Text("“${raw.trim()}” aranıyor…", style = MaterialTheme.typography.bodyLarge)
                }
                is DictResult.NotFound -> Message(Icons.Outlined.SearchOff, "“${r.query}” sözlükte bulunamadı", "Özel isimler, terimler ve yabancı kelimeler TDK sözlüğünde olmayabilir.")
                is DictResult.Offline -> Message(Icons.Outlined.CloudOff, "İnternet bağlantısı yok", "Bu kelime daha önce aranmadığı için telefonda kayıtlı değil. İnternete bağlanınca tekrar dene.")
                is DictResult.Found -> {
                    val main = r.entries.first()
                    val saved = lib.words.any { it.word == main.word }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(main.word, style = MaterialTheme.typography.displaySmall)
                            val sub = listOfNotNull(
                                main.origin?.let { "Köken: $it" },
                                if (App.dictionary.normalize(raw) != r.query) "“${App.dictionary.normalize(raw)}” kelimesinin kökü" else null,
                                if (r.fromCache) "telefondan" else null,
                            ).joinToString(" · ")
                            if (sub.isNotEmpty()) Text(sub, style = MaterialTheme.typography.bodySmall, color = LocalExtra.current.muted)
                        }
                        Box(
                            Modifier.size(44.dp).clip(CircleShape).background(LocalExtra.current.subtle).clickable {
                                App.store.update { s ->
                                    if (saved) s.copy(words = s.words.filterNot { it.word == main.word })
                                    else s.copy(words = listOf(SavedWord(main.word, App.dictionary.summary(main), docId, System.currentTimeMillis())) + s.words)
                                }
                                App.toast(if (saved) "Kelime listesinden çıkarıldı" else "Kelimelerime eklendi")
                            },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(if (saved) Icons.Outlined.Star else Icons.Outlined.StarBorder, "Kelimelerime ekle",
                                tint = if (saved) LocalExtra.current.book else MaterialTheme.colorScheme.onSurface)
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    r.entries.forEachIndexed { ei, e ->
                        if (ei > 0) {
                            Spacer(Modifier.height(10.dp))
                            Text(e.word + (e.origin?.let { "  ($it)" } ?: ""), style = MaterialTheme.typography.titleMedium)
                        }
                        e.senses.forEachIndexed { i, s ->
                            Row(Modifier.padding(vertical = 6.dp)) {
                                Text("${i + 1}.", style = MaterialTheme.typography.titleSmall.merge(TabularNums), color = MaterialTheme.colorScheme.primary, modifier = Modifier.width(26.dp))
                                Column {
                                    if (s.kind != null) Text(s.kind, style = MaterialTheme.typography.labelMedium, color = LocalExtra.current.book)
                                    Text(s.meaning, style = MaterialTheme.typography.bodyLarge)
                                    if (s.example != null) Text("“${s.example}”", style = MaterialTheme.typography.bodyMedium, fontStyle = FontStyle.Italic, color = LocalExtra.current.muted)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Message(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, text: String) {
    Row(verticalAlignment = Alignment.Top, modifier = Modifier.padding(vertical = 8.dp)) {
        Icon(icon, null, tint = LocalExtra.current.muted)
        Spacer(Modifier.width(14.dp))
        Column {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(text, style = MaterialTheme.typography.bodyMedium, color = LocalExtra.current.muted)
        }
    }
}

data class SessionInfo(
    val seconds: Long,
    val pages: Int,
    val firstPage: Int,
    val lastPage: Int,
    val highlights: Int,
    val notes: Int,
    val marks: Int,
    val cards: Int,
)

/** Okuyucudan çıkarken gösterilen oturum özeti. */
@Composable
fun SessionSummarySheet(title: String, info: SessionInfo, onClose: () -> Unit, onContinue: () -> Unit) {
    val lib by App.store.state.collectAsState()
    val settings by App.settings.flow.collectAsState()
    val today = lib.days[Store.today()]
    val extra = LocalExtra.current
    ModalBottomSheet(onDismissRequest = onContinue, containerColor = MaterialTheme.colorScheme.surface) {
        Column(Modifier.navigationBarsPadding().padding(horizontal = 24.dp).padding(bottom = 24.dp)) {
            Text("OKUMA ÖZETİ", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(4.dp))
            Text(title, style = MaterialTheme.typography.headlineSmall, maxLines = 2)
            Spacer(Modifier.height(18.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Big("${(info.seconds / 60).coerceAtLeast(if (info.seconds > 0) 1 else 0)}", "dakika", Modifier.weight(1f))
                Big("${info.pages}", "sayfa", Modifier.weight(1f))
                Big("${info.firstPage + 1}→${info.lastPage + 1}", "aralık", Modifier.weight(1f))
            }
            val added = listOfNotNull(
                info.highlights.takeIf { it > 0 }?.let { "$it vurgu" },
                info.notes.takeIf { it > 0 }?.let { "$it not" },
                info.marks.takeIf { it > 0 }?.let { "$it işaret" },
                info.cards.takeIf { it > 0 }?.let { "$it kart" },
            )
            if (added.isNotEmpty()) {
                Spacer(Modifier.height(14.dp))
                Text("Bu oturumda: " + added.joinToString(", "), style = MaterialTheme.typography.bodyMedium, color = extra.muted)
            }
            Spacer(Modifier.height(20.dp))
            Text("Bugünkü hedefler", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(10.dp))
            GoalLine("Sayfa", today?.pages ?: 0, settings.goalPages)
            Spacer(Modifier.height(10.dp))
            GoalLine("Dakika", ((today?.seconds ?: 0) / 60).toInt(), settings.goalMinutes)
            Spacer(Modifier.height(22.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.weight(1f)) { BigButton(Icons.AutoMirrored.Outlined.ArrowBack, "Kitaplığa dön") { onClose() } }
                Box(Modifier.weight(1f)) { BigButton(Icons.Outlined.PlayArrow, "Devam et", secondary = true) { onContinue() } }
            }
        }
    }
}

@Composable
private fun Big(value: String, label: String, modifier: Modifier) {
    Column(modifier.clip(RoundedCornerShape(18.dp)).background(LocalExtra.current.subtle).padding(14.dp)) {
        Text(value, style = MaterialTheme.typography.headlineMedium.merge(TabularNums), maxLines = 1)
        Text(label, style = MaterialTheme.typography.bodySmall, color = LocalExtra.current.muted)
    }
}

@Composable
fun GoalLine(label: String, value: Int, goal: Int) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.width(64.dp))
        ProgressLine(value.toFloat() / goal.coerceAtLeast(1), Modifier.weight(1f), height = 6.dp)
        Spacer(Modifier.width(10.dp))
        Text(
            "$value / $goal" + if (value >= goal) " ✓" else "",
            style = MaterialTheme.typography.labelLarge.merge(TabularNums),
            color = if (value >= goal) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
        )
    }
}


/** İngilizce → Türkçe (cihaz içi, çevrimdışı) anlam kartı; Kelimelerim'e eklenebilir. */
@Composable
fun EnglishEntry(word: String, docId: String) {
    val lib by App.store.state.collectAsState()
    val res by produceState<Result<String>?>(null, word) { value = Translate.en2tr(word) }
    val w = word.trim().trim('.', ',', ';', ':', '!', '?', '"', '(', ')').lowercase()
    val saved = lib.words.any { it.word.equals(w, true) }
    Text("İNGİLİZCE → TÜRKÇE · ÇEVRİMDIŞI", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
    Spacer(Modifier.height(6.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(w, style = MaterialTheme.typography.displaySmall)
            when (val r = res) {
                null -> Text("Çevriliyor… (ilk kullanımda dil paketi bir kez indirilir)", style = MaterialTheme.typography.bodySmall, color = LocalExtra.current.muted)
                else -> r.fold({ Text(it, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary) },
                    { Text("Dil paketi indirilemedi. İnternete bağlanıp bir kez dene; sonra çevrimdışı çalışır.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) })
            }
        }
        val meaning = res?.getOrNull()
        Box(
            Modifier.size(44.dp).clip(CircleShape).background(LocalExtra.current.subtle).clickable(enabled = meaning != null || saved) {
                App.store.update { s -> if (saved) s.copy(words = s.words.filterNot { it.word.equals(w, true) }) else s.copy(words = listOf(SavedWord(w, meaning ?: "", docId, System.currentTimeMillis())) + s.words) }
                App.toast(if (saved) "Kelime listesinden çıkarıldı" else "Kelimelerime eklendi · Kadraj ve Çevir Bak'ta da görünür")
            },
            contentAlignment = Alignment.Center,
        ) { Icon(if (saved) Icons.Outlined.Star else Icons.Outlined.StarBorder, "Kelimelerime ekle", tint = if (saved) LocalExtra.current.book else MaterialTheme.colorScheme.onSurface) }
    }
}

/** Seçili metni çevir (Çevir Bak yoksa cihaz içi). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TranslateSheet(text: String, docId: String, onDismiss: () -> Unit) {
    val res by produceState<Result<String>?>(null, text) { value = Translate.en2tr(text.trim().replace(Regex("\\s+"), " ")) }
    val clip = androidx.compose.ui.platform.LocalClipboardManager.current
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surface) {
        Column(Modifier.navigationBarsPadding().heightIn(max = 620.dp).verticalScroll(rememberScrollState()).padding(horizontal = 24.dp).padding(bottom = 24.dp)) {
            Text("SEÇİLİ METNİ ÇEVİR · İNGİLİZCE → TÜRKÇE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
            Spacer(Modifier.height(8.dp))
            Text(text.trim(), style = MaterialTheme.typography.bodyMedium, color = LocalExtra.current.muted)
            Spacer(Modifier.height(14.dp))
            when (val r = res) {
                null -> Row(verticalAlignment = Alignment.CenterVertically) { CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp); Text("  Çevriliyor…") }
                else -> r.fold({ tr ->
                    Text(tr, style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(12.dp))
                    Row {
                        TextButton(onClick = { clip.setText(androidx.compose.ui.text.AnnotatedString(tr)); App.toast("Kopyalandı") }) { Text("Kopyala") }
                        if (text.trim().split(Regex("\\s+")).size <= 3) TextButton(onClick = {
                            App.store.update { s -> s.copy(words = listOf(SavedWord(text.trim().lowercase(), tr, docId, System.currentTimeMillis())) + s.words) }; App.toast("Kelimelerime eklendi")
                        }) { Text("Kelimelerime ekle") }
                    }
                }, { Text("Dil paketi indirilemedi. İnternete bağlanıp bir kez dene; sonra çevrimdışı çalışır.", color = MaterialTheme.colorScheme.error) })
            }
            Spacer(Modifier.height(8.dp))
            Text("İpucu: Çevir Bak yüklüyse çeviri onun motoruyla açılır.", style = MaterialTheme.typography.bodySmall, color = LocalExtra.current.muted)
        }
    }
}
