package com.tokoberas.app.ui.history

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.tokoberas.app.data.Role
import com.tokoberas.app.ui.AppTopBar
import com.tokoberas.app.ui.LocalContainer
import com.tokoberas.app.ui.LogoutButton
import com.tokoberas.app.ui.reports.SalesReportTab
import com.tokoberas.app.ui.reports.StockReportTab

/** Tab Laporan: Riwayat (semua peran), Transaksi dan Stok (hanya Pemilik). */
@Composable
fun ReportsHostScreen() {
    val c = LocalContainer.current
    val isOwner = c.session.user.value?.role == Role.OWNER
    var tab by remember { mutableIntStateOf(0) }
    val titles = if (isOwner) listOf("Riwayat", "Transaksi", "Stok") else listOf("Riwayat")

    Scaffold(topBar = { AppTopBar(if (isOwner) "Laporan" else "Riwayat Transaksi", actions = { LogoutButton() }) }) { pad ->
        Column(Modifier.padding(pad)) {
            if (isOwner) TabRow(selectedTabIndex = tab) {
                titles.forEachIndexed { i, t -> Tab(selected = tab == i, onClick = { tab = i }, text = { Text(t) }) }
            }
            when (tab) {
                0 -> HistoryTab()
                1 -> SalesReportTab()
                else -> StockReportTab()
            }
        }
    }
}
