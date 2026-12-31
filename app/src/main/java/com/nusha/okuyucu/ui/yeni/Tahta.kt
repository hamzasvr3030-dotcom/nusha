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
import androidx.compose.ui.text.drawText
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

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.artifex.mupdf.fitz.Buffer
import com.artifex.mupdf.fitz.PDFDocument
import com.artifex.mupdf.fitz.Rect
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.nusha.okuyucu.pdf.Fitz
import com.nusha.okuyucu.ui.reader.Ocr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.*

/** Tahtanın dört köşesi: sol üst, sağ üst, sağ alt, sol alt (0–1 oranında). */
object Kose {
    val tam = floatArrayOf(0f, 0f, 1f, 0f, 1f, 1f, 0f, 1f)
    /** Parlaklık haritasında dört güçlü kenar arar; emin olamazsa bütün fotoğrafı verir. */
    fun bul(g: FloatArray, w: Int, h: Int): FloatArray {
        val gx = FloatArray(w * h); val gy = FloatArray(w * h)
        for (y in 1 until h - 1) for (x in 1 until w - 1) { val i = y * w + x; gx[i] = abs(g[i + 1] - g[i - 1] + .5f * (g[i + 1 - w] - g[i - 1 - w] + g[i + 1 + w] - g[i - 1 + w])); gy[i] = abs(g[i + w] - g[i - w] + .5f * (g[i + w - 1] - g[i - w - 1] + g[i + w + 1] - g[i - w + 1])) }
        // Yatay kenar: soldaki a, sağdaki b yüksekliği; dikey kenar aynı biçimde.
        fun ara(n: Int, m: Int, de: (Int, Int) -> Float, a0: Int, a1: Int): Triple<Float, Float, Float> { var en = 0f; var ea = 0f; var eb = 0f; val eg = (m * .22f).toInt()
            for (a in a0..a1) for (b in max(a0, a - eg)..min(a1, a + eg)) { var s = 0f; var c = 0; var k = (n * .12f).toInt(); while (k < n * .88f) { val v = a + (b - a) * k / (n - 1f); val q = de(k, v.roundToInt().coerceIn(1, m - 2)); s += min(q, 60f); if (q > 14f) c++; k += 2 }; s *= c / (n * .38f); if (s > en) { en = s; ea = a.toFloat(); eb = b.toFloat() } }
            return Triple(ea, eb, en / (n * .38f)) }
        val ust = ara(w, h, { k, v -> gy[v * w + k] }, 1, (h * .42f).toInt()); val alt = ara(w, h, { k, v -> gy[v * w + k] }, (h * .58f).toInt(), h - 2)
        val sol = ara(h, w, { k, v -> gx[k * w + v] }, 1, (w * .42f).toInt()); val sag = ara(h, w, { k, v -> gx[k * w + v] }, (w * .58f).toInt(), w - 2)
        if (listOf(ust, alt, sol, sag).any { it.third < 12f }) return tam
        fun kes(y: Triple<Float, Float, Float>, d: Triple<Float, Float, Float>): Pair<Float, Float> { val p = (y.second - y.first) / (w - 1); val q = (d.second - d.first) / (h - 1); val yy = (y.first + p * d.first) / (1 - p * q); return (d.first + q * yy) / (w - 1) to yy / (h - 1) }
        val k = listOf(kes(ust, sol), kes(ust, sag), kes(alt, sag), kes(alt, sol)); if (k.any { it.first !in -.03f..1.03f || it.second !in -.03f..1.03f }) return tam
        val r = FloatArray(8); k.forEachIndexed { i, (x, y) -> r[2 * i] = x.coerceIn(0f, 1f); r[2 * i + 1] = y.coerceIn(0f, 1f) }; val gen = min(r[2] - r[0], r[4] - r[6]); val yuk = min(r[7] - r[1], r[5] - r[3]); return if (gen < .35f || yuk < .3f) tam else r
    }
}

object TahtaIs {
    fun oku(f: File, enBuyuk: Int = 2400): Bitmap { val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }; BitmapFactory.decodeFile(f.path, o); var s = 1; while (max(o.outWidth, o.outHeight) / (s * 2) >= enBuyuk) s *= 2
        val b = BitmapFactory.decodeFile(f.path, BitmapFactory.Options().apply { inSampleSize = s }) ?: error("okunamadı"); val d = when (android.media.ExifInterface(f.path).getAttributeInt("Orientation", 1)) { 6 -> 90f; 3 -> 180f; 8 -> 270f; else -> 0f }; val k = min(1f, enBuyuk.toFloat() / max(b.width, b.height))
        return if (d == 0f && k == 1f) b else Bitmap.createBitmap(b, 0, 0, b.width, b.height, android.graphics.Matrix().apply { postScale(k, k); postRotate(d) }, true) }
    fun koseler(b: Bitmap): FloatArray { val w = 128; val h = (128f * b.height / b.width).toInt().coerceIn(48, 240); val k = Bitmap.createScaledBitmap(b, w, h, true); val p = IntArray(w * h); k.getPixels(p, 0, w, 0, 0, w, h); return Kose.bul(FloatArray(w * h) { val c = p[it]; .3f * (c shr 16 and 255) + .59f * (c shr 8 and 255) + .11f * (c and 255) }, w, h) }
    fun duzelt(b: Bitmap, r: FloatArray): Bitmap { if (r.contentEquals(Kose.tam)) return b; val p = FloatArray(8) { if (it % 2 == 0) r[it] * b.width else r[it] * b.height }; val u = { i: Int, j: Int -> hypot(p[2 * i] - p[2 * j], p[2 * i + 1] - p[2 * j + 1]) }; val w = max(u(0, 1), u(3, 2)).roundToInt().coerceIn(64, 2600); val h = max(u(0, 3), u(1, 2)).roundToInt().coerceIn(64, 2600)
        val m = android.graphics.Matrix(); if (!m.setPolyToPoly(p, 0, floatArrayOf(0f, 0f, w.toFloat(), 0f, w.toFloat(), h.toFloat(), 0f, h.toFloat()), 0, 4)) return b; val o = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888); android.graphics.Canvas(o).drawBitmap(b, m, android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG or android.graphics.Paint.ANTI_ALIAS_FLAG)); return o }

    data class Kayit(val docId: String, val sayfa: Int, val metin: String)
    /** Fotoğrafı dersin "Tahta notları" belgesine ekler; [yerine] verilirse o sayfanın yerine koyar. */
    suspend fun kaydet(ctx: android.content.Context, b: Bitmap, ders: String, yerine: Kayit? = null): Kayit = withContext(Dispatchers.IO) {
        val store = App.store; val s = store.state.value; val fid = Okul.klasor(s, ders) ?: s.folders.firstOrNull { it.name == ders }?.id ?: store.addFolder(ders).id
        val w = 842f; val h = 842f * b.height / b.width; val jpg = File(ctx.cacheDir, "tahta.jpg"); jpg.outputStream().use { b.compress(Bitmap.CompressFormat.JPEG, 86, it) }
        fun sayfaEkle(pdf: PDFDocument) { val im = pdf.addImage(com.artifex.mupdf.fitz.Image(jpg.path)); val x = pdf.newDictionary(); x.put("I", im); val res = pdf.newDictionary(); res.put("XObject", x); val c = Buffer(); c.writeLine("q $w 0 0 $h 0 0 cm /I Do Q"); pdf.insertPage(-1, pdf.addPage(Rect(0f, 0f, w, h), 0, res, c)) }
        val ad = "Tahta notları, ${Okul.kisa(ders)}"; val var_ = yerine?.docId?.let { s.docs[it] } ?: s.libraryDocs().firstOrNull { it.title == ad && it.folderId == fid && store.fileFor(it.id).exists() }
        val id: String; val sayfa: Int; val tmp = File(ctx.cacheDir, "tahta.pdf")
        if (var_ == null) { val p = PDFDocument(); sayfaEkle(p); p.save(tmp.path, "compress"); p.destroy(); id = App.importer.importFile(tmp, ad, Category.COURSE, fid) ?: error("kaydedilemedi"); sayfa = 0 }
        else { id = var_.id; val f = store.fileFor(id); val d = Fitz.open(f); val p = d.asPDF() ?: error("pdf değil"); if (yerine != null) p.deletePage(yerine.sayfa); sayfaEkle(p); sayfa = p.countPages() - 1; p.save(tmp.path, "garbage,compress"); d.destroy(); val y = File(f.parentFile, "$id.ins.pdf"); tmp.copyTo(y, true); if (!y.renameTo(f)) { f.delete(); y.renameTo(f) }; File(store.metaDir, "$id.meta").delete(); FullText.forget(id); store.updateDoc(id) { it.copy(pageCount = sayfa + 1, fileSize = f.length()) }; App.importer.makeCover(id, f); CoverCache.invalidate(id) }
        val sat = runCatching { val r = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS); try { Tasks.await(r.process(InputImage.fromBitmap(b, 0))).textBlocks.flatMap { it.lines } } finally { r.close() } }.getOrDefault(emptyList()); val k = w / b.width
        Ocr.ekle(id, sayfa, sat.mapNotNull { l -> l.boundingBox?.let { Ocr.Line(l.text, floatArrayOf(it.left * k, it.top * k, it.right * k, it.bottom * k)) } })
        store.saveNow(); withContext(Dispatchers.Main) { App.reloadDoc(id); if (yerine == null) Ek.tahtaCekildi() }; Kayit(id, sayfa, sat.joinToString("\n") { it.text })
    }
}

@Composable
fun TahtaEkrani(nav: Nav) {
    val lib by App.store.state.collectAsState(); val ctx = LocalContext.current; val kapsam = rememberCoroutineScope(); val yasam = androidx.lifecycle.compose.LocalLifecycleOwner.current
    var izin by remember { mutableStateOf(ContextCompat.checkSelfPermission(ctx, android.Manifest.permission.CAMERA) == 0) }; val iste = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { izin = it; if (!it) App.toast("Kamera izni verilmedi") }
    val simdiki = remember { Okul.suAnkiDers() }; val dersler = (listOfNotNull(simdiki?.first) + lib.folders.map { it.name } + Okul.dersler).distinctBy { sade(it) }; var ders by rememberSaveable { mutableStateOf(simdiki?.first ?: lib.folders.firstOrNull()?.name ?: Okul.dersler.firstOrNull() ?: "Tahta") }; var secim by remember { mutableStateOf(false) }
    val cek = remember { ImageCapture.Builder().setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY).build() }; var ham by remember { mutableStateOf<Bitmap?>(null) }; var duz by remember { mutableStateOf<Bitmap?>(null) }; var kose by remember { mutableStateOf(Kose.tam) }; var ayarla by remember { mutableStateOf(false) }; var is_ by remember { mutableStateOf(false) }; var kayit by remember { mutableStateOf<TahtaIs.Kayit?>(null) }; var kart by remember { mutableStateOf(false) }; var formul by remember { mutableStateOf<Formul?>(null) }
    fun isle(b: Bitmap, k: FloatArray, eski: TahtaIs.Kayit?) { is_ = true; kapsam.launch { runCatching { val d = withContext(Dispatchers.Default) { TahtaIs.duzelt(b, k) }; duz = d; kose = k; kayit = TahtaIs.kaydet(ctx, d, ders, eski) }.onFailure { App.toast("Kaydedilemedi, yine dene") }; is_ = false } }
    fun geldi(f: File) { is_ = true; kapsam.launch { val b = runCatching { withContext(Dispatchers.IO) { TahtaIs.oku(f) } }.getOrNull(); if (b == null) { is_ = false; App.toast("Fotoğraf okunamadı") } else { ham = b; isle(b, withContext(Dispatchers.Default) { TahtaIs.koseler(b) }, null) } } }
    val galeri = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { u -> if (u != null) kapsam.launch { val f = File(ctx.cacheDir, "tahta-gelen.jpg"); val ok = withContext(Dispatchers.IO) { runCatching { ctx.contentResolver.openInputStream(u)!!.use { i -> f.outputStream().use { i.copyTo(it) } } }.isSuccess }; if (ok) geldi(f) else App.toast("Fotoğraf açılamadı") } }
    BackHandler(ayarla) { ayarla = false }
    Column(Modifier.fillMaxSize().masa().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = 24.dp)) {
        Column(Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(Color(0xFF2F4A46), Color(0xFF1B2F2D)))).statusBarsPadding().padding(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 22.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) { GeriDugmesi { nav.pop() }; Baslik("Tahtayı çek", Modifier.weight(1f), 30, satir = 1); Rozet(simdiki?.takeIf { it.first == ders }?.let { "${it.second.replace(':', '.')} dersi" } ?: kisaDers(ders)) { secim = true } }
            Spacer(Modifier.height(18.dp)); val s = dongu(2500, true); val b = if (ayarla) ham else duz
            Box(Modifier.fillMaxWidth().padding(horizontal = 6.dp).height(290.dp).clip(RoundedCornerShape(34.dp)).background(Color(0x33000000)).border(3.dp, Color(0xFFC4DAFF), RoundedCornerShape(34.dp)), contentAlignment = Alignment.Center) {
                if (b != null) { if (ayarla) KoseAyar(b, kose) { kose = it } else Image(b.asImageBitmap(), "Çekilen tahta", Modifier.fillMaxSize(), contentScale = ContentScale.Fit) }
                else if (izin) AndroidView({ c -> PreviewView(c).apply { implementationMode = PreviewView.ImplementationMode.COMPATIBLE; scaleType = PreviewView.ScaleType.FILL_CENTER; val gel = ProcessCameraProvider.getInstance(c); gel.addListener({ runCatching { val p = gel.get(); p.unbindAll(); p.bindToLifecycle(yasam, CameraSelector.DEFAULT_BACK_CAMERA, Preview.Builder().build().also { it.surfaceProvider = surfaceProvider }, cek) }.onFailure { App.toast("Kamera açılamadı, galeriden seçebilirsin") } }, ContextCompat.getMainExecutor(c)) } }, Modifier.fillMaxSize().clipToBounds(), onRelease = { runCatching { ProcessCameraProvider.getInstance(ctx).get().unbindAll() } })
                else TahtaCizimi()
                if (b == null || is_) Canvas(Modifier.fillMaxSize()) { val y = size.height * (.25f + .5f * s.value); drawRect(Mv.sari, Offset(0f, y), Size(size.width, 3.dp.toPx())) } }
            Spacer(Modifier.height(16.dp))
            if (ayarla) Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { Dugme("Vazgeç", Modifier.weight(1f), Mv.nav, Mv.murekkep) { ayarla = false }; Dugme("Düzelt", Modifier.weight(1f)) { ayarla = false; ham?.let { isle(it, kose, kayit) } } }
            else Row(Modifier.fillMaxWidth().height(84.dp), verticalAlignment = Alignment.CenterVertically) { Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { IkonDugme(Icons.Rounded.PhotoLibrary, "Galeriden seç", Color(0x40FFFFFF), boy = 56) { galeri.launch("image/*") } }
                Box(Modifier.size(84.dp).clip(CircleShape).background(Color.White).padding(6.dp).clip(CircleShape).background(Color(0xFF1B2F2D)).padding(3.dp).clip(CircleShape).background(if (is_) Mv.buz else Color.White).clickable(enabled = !is_, role = Role.Button, onClickLabel = "Çek") { if (kayit != null || duz != null) { kayit = null; duz = null; ham = null } else if (!izin) iste.launch(android.Manifest.permission.CAMERA) else { is_ = true; val f = File(ctx.cacheDir, "tahta-ham.jpg")
                    cek.takePicture(ImageCapture.OutputFileOptions.Builder(f).build(), ContextCompat.getMainExecutor(ctx), object : ImageCapture.OnImageSavedCallback { override fun onImageSaved(r: ImageCapture.OutputFileResults) { geldi(f) }
                        override fun onError(e: ImageCaptureException) { is_ = false; App.toast("Çekilemedi, yine dene") } }) } }.semantics { contentDescription = if (kayit != null) "Yeni tahta çek" else "Çek" }, contentAlignment = Alignment.Center) { if (kayit != null) Icon(Icons.Rounded.Add, null, tint = Mv.zemin, modifier = Modifier.size(34.dp)) }
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { if (ham != null && kayit != null) IkonDugme(Icons.Rounded.Crop, "Köşeleri ayarla", Color(0x40FFFFFF), boy = 56) { ayarla = true } } }
        }
        Column(Modifier.padding(20.dp)) { val k = kayit
            Kagit(Modifier.gir(0, k)) {
                if (is_) { Yazi("Tahta düzeltiliyor", 19, Mv.murekkep, true); Yazi("Yazılar okunuyor, sonra ${kisaDers(ders)} klasörüne girer.", 16, Mv.murekkep) }
                else if (k == null) { Yazi("$ders klasörüne gidecek", 19, Mv.murekkep, true); Yazi(if (izin) "Tahtayı çerçeveye al, yuvarlak düğmeye bas." else "Yuvarlak düğmeye bas, kamera izni ver.", 16, Mv.murekkep) }
                else { Yazi("$ders klasörüne eklendi", 19, Mv.murekkep, true); Spacer(Modifier.height(4.dp)); val kel = k.metin.split(Regex("\\s+")).firstOrNull { it.length > 4 && it.all(Char::isLetter) }
                    Yazi((if (kose.contentEquals(Kose.tam)) "Tahta kenarı bulunamadı, köşeleri sen ayarlayabilirsin. " else "Yamukluğu düzeltildi. ") + if (k.metin.isBlank()) "Yazı tanınamadı, fotoğraf duruyor." else if (kel != null) "Yazılar okundu, \"$kel\" yazınca bulunur." else "Yazılar okundu.", 16, Mv.murekkep); Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { Dugme("Karta çevir", Modifier.weight(1f), Mv.cizgi, Mv.murekkep, 50) { kart = true }; Dugme("Formülü al", Modifier.weight(1f), boy = 50) { val fd = Formuller.dersBul(ders) ?: kisaDers(ders); val g = duz; if (Yapay.acik && g != null) { is_ = true; kapsam.launch { runCatching { val o = java.io.ByteArrayOutputStream(); withContext(Dispatchers.IO) { val r = min(1f, 1400f / max(g.width, g.height)); Bitmap.createScaledBitmap(g, (g.width * r).toInt(), (g.height * r).toInt(), true).compress(Bitmap.CompressFormat.JPEG, 82, o) }; Yapay.formulOku(o.toByteArray()) }.onSuccess { l -> l.forEach { (a, y) -> Ek.formulEkle(Formul(Store.newId(), fd, a.ifBlank { "Tahtadan" }, y, "Tahtadan, kontrol et")) }; App.toast(if (l.isEmpty()) "Formül bulunamadı" else "${l.size} formül eklendi, bir göz at") }.onFailure { App.toast((it as? Yapay.Hata)?.message ?: "Formül okunamadı") }; is_ = false } } else formul = Formul("", fd, "", k.metin.lineSequence().firstOrNull { '=' in it }?.trim() ?: "") } }
                    Spacer(Modifier.height(6.dp)); Box(Modifier.heightIn(min = 48.dp).clickable { nav.openReader(k.docId, k.sayfa) }, contentAlignment = Alignment.CenterStart) { Yazi("Belgede aç", 17, Mv.sari, true) } } }
            Spacer(Modifier.height(16.dp)); Yazi(if (Ek.tahtaSayi == 0) "Bugün henüz tahta çekmedin" else "Bugün ${Ek.tahtaSayi} tahta çektin", 16, Mv.buzYazi) }
    }
    if (secim) AlertDialog({ secim = false }, title = { Baslik("Hangi ders?", boy = 26) }, text = { Column(Modifier.verticalScroll(rememberScrollState())) { dersler.forEach { d -> Box(Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable { ders = d; secim = false }, contentAlignment = Alignment.CenterStart) { Yazi(d, 18, if (d == ders) Mv.sari else Mv.murekkep, d == ders) } } } }, confirmButton = { TextButton({ secim = false }) { Text("Kapat") } })
    if (kart) TextInputDialog("Karta çevir", label = "Soru", confirm = "Kaydet", onDismiss = { kart = false }) { q -> val k = kayit; val g = duz; if (k != null && g != null) { App.store.update { it.copy(cards = it.cards + FlashCard(Store.newId(), k.docId, k.sayfa, floatArrayOf(0f, 0f, 842f, 842f * g.height / g.width), q, System.currentTimeMillis())) }; App.toast("Kart eklendi") }; kart = false }
    formul?.let { f -> FormulDialog(f, { formul = null }) { Ek.formulEkle(it); formul = null; App.toast("Formüllere eklendi") } }
}
private fun Modifier.clipToBounds() = clip(androidx.compose.ui.graphics.RectangleShape)

@Composable
private fun TahtaCizimi() { val t = dongu(3000); val o = androidx.compose.ui.text.rememberTextMeasurer(); val a = acilis(2000)
    Cizim(290f, 250f, Modifier.fillMaxSize()) { val st = Stroke(3f, cap = StrokeCap.Round); drawPath(yol("M20 160H100C122 160 126 176 148 176H200M20 226H100C122 226 126 210 148 210H200"), Mv.murekkep.copy(alpha = a.value), style = st); drawPath(yol("M24 180H96M24 206H96M152 193H198"), Mv.sari, style = Stroke(3f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(9f, 8f), -t.value * 68)))
        val y = TextStyle(Mv.murekkep, 24.sp / density / fontScale, FontWeight.Bold, fontFamily = Plex); drawText(o, "P₁ + ½ρV₁² = P₂ + ½ρV₂²", Offset(16f, 20f), y); drawText(o, "A₁V₁ = A₂V₂", Offset(16f, 68f), y) } }

@Composable
private fun KoseAyar(b: Bitmap, r: FloatArray, degis: (FloatArray) -> Unit) { val im = remember(b) { b.asImageBitmap() }; val son by rememberUpdatedState(r); var tut by remember { mutableIntStateOf(-1) }
    Canvas(Modifier.aspectRatio(b.width.toFloat() / b.height).semantics { contentDescription = "Köşeleri sürükle" }.pointerInput(b) { detectDragGestures(onDragStart = { p -> tut = (0..3).minByOrNull { hypot(son[2 * it] * size.width - p.x, son[2 * it + 1] * size.height - p.y) } ?: -1 }, onDragEnd = { tut = -1 }) { c, d -> c.consume(); if (tut >= 0) degis(son.copyOf().also { it[2 * tut] = (it[2 * tut] + d.x / size.width).coerceIn(0f, 1f); it[2 * tut + 1] = (it[2 * tut + 1] + d.y / size.height).coerceIn(0f, 1f) }) } }) {
        drawImage(im, dstSize = IntSize(size.width.toInt(), size.height.toInt())); val n = (0..3).map { Offset(r[2 * it] * size.width, r[2 * it + 1] * size.height) }; for (i in 0..3) drawLine(Mv.sari, n[i], n[(i + 1) % 4], 3.dp.toPx()); n.forEach { drawCircle(Mv.murekkep, 13.dp.toPx(), it); drawCircle(Mv.sari, 10.dp.toPx(), it) } } }
