package io.github.radoslawbiesek.tankowania

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.time.Clock

/** Ekran próby technicznej (etap 1). Właściwe widoki zastąpią go w etapie 3. */
@Composable
fun App(store: CsvStore, backupFolder: BackupFolder, version: String) {
    val scope = rememberCoroutineScope()
    val initial = remember { runCatching(store::read) }
    var content by remember { mutableStateOf(initial.getOrDefault("")) }
    var folderName by remember { mutableStateOf(backupFolder.selectedName()) }
    var status by remember {
        mutableStateOf(initial.exceptionOrNull()?.let { "Błąd odczytu: ${it.message}" } ?: "Gotowe")
    }
    var busy by remember { mutableStateOf(false) }

    fun run(action: suspend () -> String) {
        busy = true
        scope.launch {
            status = try {
                withContext(Dispatchers.Default) { action() }
            } catch (e: Exception) {
                "Błąd: ${e.message}"
            }
            busy = false
        }
    }

    fun saveBackup(): String {
        if (backupFolder.selectedName() == null) return "Zapisano lokalnie, bez kopii"
        backUp(backupFolder, store.read())
        return "Kopia zapisana i sprawdzona: ${Clock.System.now()}"
    }

    MaterialTheme {
        Surface(Modifier.fillMaxSize()) {
            Column(
                Modifier.safeDrawingPadding().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("Tankowania: próba", style = MaterialTheme.typography.headlineSmall)
                Text("Wersja: $version")
                Text("Folder kopii: ${folderName ?: "brak"}")
                Text("Status: $status")
                Button(
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        run {
                            store.appendRow("${Clock.System.now()},Test,Test,1,1.00,1.00,0%")
                            content = store.read()
                            saveBackup()
                        }
                    },
                ) { Text("Dodaj testowy wiersz") }
                OutlinedButton(
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        backupFolder.pick { result ->
                            result.onSuccess { name ->
                                if (name != null) {
                                    folderName = name
                                    run(::saveBackup)
                                }
                            }.onFailure { status = "Błąd wyboru folderu: ${it.message}" }
                        }
                    },
                ) { Text("Wybierz folder kopii") }
                OutlinedButton(
                    enabled = !busy && folderName != null,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { run(::saveBackup) },
                ) { Text("Zapisz kopię teraz") }

                val rows = csvRows(content)
                Text("Wiersze w CSV: ${rows.size}", style = MaterialTheme.typography.titleMedium)
                LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    items(rows.asReversed()) { Text(it, style = MaterialTheme.typography.bodySmall) }
                }
            }
        }
    }
}
