package com.nusha.okuyucu.ui.yeni

import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import com.nusha.okuyucu.App
import com.nusha.okuyucu.data.*
import com.nusha.okuyucu.ui.Nav
import com.nusha.okuyucu.ui.Screen
import com.nusha.okuyucu.ui.common.*
import com.nusha.okuyucu.ui.library.*
import com.nusha.okuyucu.ui.study.*
import com.nusha.okuyucu.ui.studio.*
import com.nusha.okuyucu.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime

/** Kısa ayarlar; ayrıntılar bir alt ekranda. */
@Composable
fun AyarEkrani(nav: Nav) {
    val a by App.settings.flow.collectAsState(); val ctx = LocalContext.current; val kapsam = rememberCoroutineScope(); var anahtar by remember { mutableStateOf(false) }; val lib by App.store.state.collectAsState()
    Column(Modifier.fillMaxSize().background(Mv.zemin).verticalScroll(rememberScrollState()).statusBarsPadding().navigationBarsPadding().padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 28.dp)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Baslik("Ayarlar"); Yazi("Nüsha ${com.nusha.okuyucu.util.Updater.current(ctx)}", 18, Mv.buz) }; KagitYigini(Modifier.width(108.dp)) }
        Spacer(Modifier.height(14.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            AnahtarKart("Akıllı tekrar", "Kartları unutmadan önce sorar", a.akilliTekrar, Modifier.gir(0)) { v -> App.settings.update { it.copy(akilliTekrar = v) } }
            AnahtarKart("Belgeye sor", if (Yapay.anahtarVar) "Yapay zekâ, Gemini" else "Önce Gemini anahtarını ekle", Yapay.acik, Modifier.gir(1)) { v -> if (v && !Yapay.anahtarVar) anahtar = true else App.settings.update { it.copy(yapay = v) } }
            if (Yapay.anahtarVar) SatirKart("Gemini anahtarı", "Bu telefonda şifreli duruyor") { anahtar = true }
            AnahtarKart("Gece okuma", "Koyu kâğıt", a.themeCourse == ReaderTheme.NIGHT && a.themeBook == ReaderTheme.NIGHT, Modifier.gir(2)) { v -> App.settings.update { if (v) it.copy(themeCourse = ReaderTheme.NIGHT, themeBook = ReaderTheme.NIGHT) else it.copy(themeCourse = ReaderTheme.DAY, themeBook = ReaderTheme.SEPIA) } }
            AnahtarKart("Köprü eşitlemesi", if (kopru.sync.Kopru.hasToken) "Değişen her şey anında gider" else "Anahtarını Ayrıntılar'dan gir", kopru.sync.Kopru.enabled, Modifier.gir(3)) { v -> if (v && !kopru.sync.Kopru.hasToken) nav.push(Screen.AyarDetay) else kopru.sync.Kopru.setEnabled(ctx, v) }
            SatirKart("Çöp kutusu", "Silinenler 30 gün bekler", Modifier.gir(4), sag = if (Ek.copSayi == 0) "" else "${Ek.copSayi}") { nav.push(Screen.Cop) }
            AnahtarKart("Hareketli arayüz", "Kapatınca ekran sabit kalır", !a.reduceMotion, Modifier.gir(5)) { v -> App.settings.update { it.copy(reduceMotion = !v) } }
            SatirKart("Anki'ye aktar", "Kartları dışarı verir", Modifier.gir(6), sag = "${lib.cards.size}") { kapsam.launch { ankiyeAktar(ctx, lib) } }
            SatirKart("Ayrıntılar", "Okuma, kilit, yedek, güncelleme") { nav.push(Screen.AyarDetay) }
            SatirKart("Çalışma özeti", "Isı haritası, seri, hedefler") { nav.push(Screen.Profile) }
            SatirKart("Ders kayıtları", "Sesli notlar", sag = "${lib.recordings.size}") { nav.push(Screen.Recordings) }
        }
    }
    if (anahtar) AnahtarDialog { anahtar = false }
}
@Composable
private fun AnahtarDialog(kapat: () -> Unit) { var k by remember { mutableStateOf("") }; val ctx = LocalContext.current
    AlertDialog(kapat, title = { Baslik("Gemini anahtarı", boy = 26) }, text = { Column(verticalArrangement = Arrangement.spacedBy(10.dp)) { Yazi("aistudio.google.com adresinden ücretsiz alınır. Sorduğunda ilgili sayfaların yazısı Google'a gider. Anahtar telefonda şifreli kalır, yedeğe girmez.", 16); OutlinedTextField(k, { k = it }, label = { Text("Anahtar") }, singleLine = true, visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth()); TextButton({ runCatching { ctx.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("https://aistudio.google.com/apikey"))) } }) { Text("Anahtar al") } } },
        confirmButton = { TextButton({ runCatching { Yapay.anahtarYaz(k); App.settings.update { it.copy(yapay = true) } }.onFailure { App.toast("Anahtar saklanamadı") }; kapat() }, enabled = k.trim().length > 20) { Text("Kaydet") } }, dismissButton = { if (Yapay.anahtarVar) TextButton({ Yapay.anahtarYaz(null); kapat() }) { Text("Sil") } else TextButton(kapat) { Text("Vazgeç") } }) }

private suspend fun ankiyeAktar(ctx: android.content.Context, lib: LibraryState) {
    if (lib.cards.isEmpty()) { App.toast("Kart yok"); return }; val t = com.nusha.okuyucu.eco.KopruNushaCards(ctx); fun k(s: String) = s.replace('\t', ' ').replace("\n", "<br>")
    val satir = ArrayList<String>(); for (c in lib.cards) satir += (k(c.title) + "\t" + k(t.answer(c).ifBlank { "${lib.docs[c.docId]?.title ?: ""}, sayfa ${c.page + 1}" }) + "\t" + k(kartDersi(lib, c))); val s = satir.joinToString("\n", "#separator:tab\n#html:true\n")
    val f = java.io.File(ctx.cacheDir, "Nusha-kartlar.txt"); f.writeText(s); val u = androidx.core.content.FileProvider.getUriForFile(ctx, "${ctx.packageName}.files", f)
    runCatching { ctx.startActivity(android.content.Intent.createChooser(android.content.Intent(android.content.Intent.ACTION_SEND).setType("text/plain").putExtra(android.content.Intent.EXTRA_STREAM, u).addFlags(1), "Anki'ye aktar")) }
}
