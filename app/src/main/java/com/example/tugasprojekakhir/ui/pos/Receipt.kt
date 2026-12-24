package com.tokoberas.app.ui.pos

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tokoberas.app.data.TxStatus
import com.tokoberas.app.data.TxWithItems
import com.tokoberas.app.ui.LocalContainer
import com.tokoberas.app.util.Documents
import com.tokoberas.app.util.Exporter
import java.io.File

/** Struk transaksi: tampil di layar, bagikan sebagai PDF (TRX-04), dan pembatalan oleh Pemilik (TRX-06). */
@Composable
fun ReceiptDialog(txw: TxWithItems, onDismiss: () -> Unit, onVoid: ((String) -> Unit)? = null) {
    val c = LocalContainer.current
    val ctx = LocalContext.current
    val store by c.repo.store.collectAsState(initial = null)
    val lines = Documents.receipt(store, txw)
    var askVoid by remember { mutableStateOf(false) }
    var reason by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Struk") },
        text = {
            Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState())) {
                Text(lines.joinToString("\n"), fontFamily = FontFamily.Monospace, fontSize = 11.sp, lineHeight = 15.sp)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val f = File(Exporter.dir(ctx), "struk_${Exporter.safeName(txw.tx.number)}.pdf")
                Exporter.writePdf(f, lines, receipt = true)
                Exporter.share(ctx, f, "application/pdf")
            }) { Text("Bagikan") }
        },
        dismissButton = {
            Column {
                if (onVoid != null && txw.tx.status == TxStatus.SELESAI) {
                    TextButton(onClick = { askVoid = true }) { Text("Batalkan Transaksi") }
                }
                TextButton(onClick = onDismiss) { Text("Tutup") }
            }
        },
    )

    if (askVoid && onVoid != null) {
        AlertDialog(
            onDismissRequest = { askVoid = false },
            title = { Text("Batalkan transaksi?") },
            text = {
                Column {
                    Text("Stok akan dikembalikan dan transaksi ditandai \"Dibatalkan\". Tindakan ini tidak dapat diurungkan.")
                    OutlinedTextField(reason, { reason = it }, label = { Text("Alasan (wajib)") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                TextButton(enabled = reason.isNotBlank(), onClick = { onVoid(reason); askVoid = false; onDismiss() }) { Text("Batalkan") }
            },
            dismissButton = { TextButton(onClick = { askVoid = false }) { Text("Kembali") } },
        )
    }
}
