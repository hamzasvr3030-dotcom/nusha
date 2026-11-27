package com.nusha.okuyucu.ui.common

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.nusha.okuyucu.util.Updater
import kotlinx.coroutines.launch

/** Yeni sürüm penceresi: notları gösterir, indirir, kurar. */
@Composable
fun UpdateDialog(r: Updater.Rel, onSkip: (() -> Unit)? = null, dismiss: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var prog by remember { mutableStateOf<Float?>(null) }
    var err by remember { mutableStateOf<String?>(null) }
    val mb = if (r.size > 0) " · %.1f MB".format(r.size / 1048576.0) else ""
    AlertDialog(
        onDismissRequest = { if (prog == null) dismiss() }, shape = RoundedCornerShape(28.dp),
        title = { Text("Yeni sürüm: ${r.version}") },
        text = {
            Column {
                Text("Şu an: ${Updater.current(ctx)}$mb", style = MaterialTheme.typography.bodySmall)
                if (r.notes.isNotBlank()) {
                    Spacer(Modifier.height(10.dp))
                    Column(Modifier.heightIn(max = 260.dp).verticalScroll(rememberScrollState())) { Text(r.notes.trim()) }
                }
                prog?.let { Spacer(Modifier.height(14.dp)); LinearProgressIndicator(progress = { it }, modifier = Modifier.fillMaxWidth()) }
                err?.let { Spacer(Modifier.height(10.dp)); Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(enabled = prog == null || err != null || prog == 1f, onClick = {
                err = null; prog = 0f
                scope.launch {
                    val f = Updater.download(ctx, r) { p -> prog = p }
                    if (f == null) { err = Updater.lastError ?: "İndirilemedi"; prog = null }
                    else if (!Updater.install(ctx, f)) { err = "Bilinmeyen kaynaklardan yükleme iznini verip tekrar dokun."; prog = 1f }
                }
            }) { Text(if (prog == 1f) "Kur" else "Güncelle") }
        },
        dismissButton = {
            if (prog == null || err != null) Column {
                TextButton(onClick = dismiss) { Text("Sonra") }
                if (onSkip != null) TextButton(onClick = { onSkip(); dismiss() }) { Text("Bu sürümü atla") }
            }
        },
    )
}
