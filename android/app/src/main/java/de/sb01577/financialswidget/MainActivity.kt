package de.sb01577.financialswidget

import android.os.Bundle
import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import de.sb01577.financialswidget.data.SyncWorker
import de.sb01577.financialswidget.data.marketRepository

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        SyncWorker.schedule(this)
        setContent {
            MaterialTheme {
                var count by remember { mutableStateOf(marketRepository().loadCached().size) }
                Column(Modifier.padding(24.dp)) {
                    Text("Financials Widget")
                    Text("Gecachte Datenpunkte: $count")
                    Button(onClick = {
                        startActivity(Intent(this@MainActivity, DetailActivity::class.java))
                    }) { Text("Chart öffnen") }
                    Button(onClick = {
                        SyncWorker.syncNow(this@MainActivity)
                        count = marketRepository().loadCached().size
                    }) { Text("Jetzt aktualisieren") }
                }
            }
        }
    }
}
