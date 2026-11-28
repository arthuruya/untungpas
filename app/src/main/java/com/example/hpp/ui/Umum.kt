package com.example.hpp.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.hpp.R
import com.example.hpp.domain.AksesDitolak
import com.example.hpp.domain.AturanDilanggar
import com.example.hpp.domain.Format
import com.example.hpp.ui.theme.angkaTabular
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

/** Runs one write at a time and turns broken rules into messages. */
class Pelaksana(private val scope: CoroutineScope) {
    var sibuk by mutableStateOf(false)
        private set
    var pesan by mutableStateOf<String?>(null)

    /** Field name to message. */
    var galat by mutableStateOf<Map<String, String>>(emptyMap())

    fun jalankan(kerja: suspend () -> Unit) {
        if (sibuk) return
        sibuk = true
        galat = emptyMap()
        pesan = null
        scope.launch {
            try {
                kerja()
            } catch (e: AturanDilanggar) {
                galat = mapOf(e.kolom to e.message.orEmpty())
                pesan = e.message
            } catch (e: AksesDitolak) {
                pesan = e.message
            } finally {
                sibuk = false
            }
        }
    }
}

@Composable
fun ingatPelaksana(): Pelaksana {
    val scope = rememberCoroutineScope()
    return remember { Pelaksana(scope) }
}

/** Collects a repository flow; null while loading. */
@Composable
fun <T> pantau(vararg kunci: Any?, sumber: () -> Flow<T>): T? {
    val aliran = remember(*kunci) { sumber().catch { } }
    val nilai by aliran.collectAsState(initial = null)
    return nilai
}

/** A screen with at most one primary action, fixed at the bottom. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Layar(
    judul: String,
    kembali: (() -> Unit)? = null,
    aksiUtama: String? = null,
    padaAksiUtama: () -> Unit = {},
    pelaksana: Pelaksana? = null,
    isi: @Composable ColumnScope.() -> Unit,
) {
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(pelaksana?.pesan) {
        pelaksana?.pesan?.let {
            snackbar.showSnackbar(it)
            pelaksana.pesan = null
        }
    }
    Scaffold(
        modifier = Modifier.imePadding(),
        topBar = {
            TopAppBar(
                title = { Text(judul) },
                navigationIcon = {
                    if (kembali != null) {
                        IconButton(onClick = kembali) {
                            Icon(painterResource(R.drawable.ic_kembali), contentDescription = "Kembali")
                        }
                    }
                },
            )
        },
        bottomBar = {
            if (aksiUtama != null) {
                Button(
                    onClick = padaAksiUtama,
                    enabled = pelaksana?.sibuk != true,
                    modifier = Modifier.fillMaxWidth().navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 8.dp).heightIn(min = 52.dp),
                ) { Text(if (pelaksana?.sibuk == true) "Memproses…" else aksiUtama) }
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { sela ->
        Column(
            modifier = Modifier.fillMaxSize().padding(sela).verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = isi,
        )
    }
}

@Composable
fun Bidang(
    label: String,
    nilai: String,
    ubah: (String) -> Unit,
    modifier: Modifier = Modifier,
    galat: String? = null,
    bantuan: String? = null,
    papanKetik: KeyboardType = KeyboardType.Text,
    aktif: Boolean = true,
) {
    val rahasia = papanKetik == KeyboardType.Password
    var tampak by rememberSaveable { mutableStateOf(false) }
    val keterangan = galat ?: bantuan
    OutlinedTextField(
        value = nilai,
        onValueChange = ubah,
        label = { Text(label) },
        isError = galat != null,
        supportingText = keterangan?.let { { Text(it) } },
        enabled = aktif,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = papanKetik),
        visualTransformation = if (rahasia && !tampak) PasswordVisualTransformation() else VisualTransformation.None,
        trailingIcon = if (rahasia) {
            { TextButton(onClick = { tampak = !tampak }) { Text(if (tampak) "Tutup" else "Lihat") } }
        } else {
            null
        },
        modifier = modifier.fillMaxWidth(),
    )
}

/** A money field that echoes the amount in Rupiah. */
@Composable
fun BidangUang(
    label: String,
    nilai: String,
    ubah: (String) -> Unit,
    galat: String? = null,
    bantuan: String? = null,
    aktif: Boolean = true,
) = Bidang(
    label = label,
    nilai = nilai,
    ubah = ubah,
    galat = galat,
    bantuan = Format.baca(nilai)?.let { "= ${Format.rupiah(it)}" } ?: bantuan,
    papanKetik = KeyboardType.Decimal,
    aktif = aktif,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> Pilihan(
    label: String,
    terpilih: String,
    daftar: List<T>,
    teks: (T) -> String,
    pilih: (T) -> Unit,
    galat: String? = null,
    bantuan: String? = null,
) {
    var buka by remember { mutableStateOf(false) }
    val keterangan = galat ?: bantuan
    ExposedDropdownMenuBox(expanded = buka, onExpandedChange = { buka = it }) {
        OutlinedTextField(
            value = terpilih,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            isError = galat != null,
            supportingText = keterangan?.let { { Text(it) } },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = buka) },
            modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
        )
        ExposedDropdownMenu(expanded = buka, onDismissRequest = { buka = false }) {
            daftar.forEach { satu ->
                DropdownMenuItem(
                    text = { Text(teks(satu)) },
                    onClick = {
                        pilih(satu)
                        buka = false
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PilihTanggal(label: String, iso: String?, ubah: (String) -> Unit) {
    var buka by rememberSaveable { mutableStateOf(false) }
    Column {
        Text(label, style = MaterialTheme.typography.labelLarge)
        OutlinedButton(onClick = { buka = true }, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
            Text(iso?.let(Format::tanggal) ?: "Semua")
        }
    }
    if (buka) {
        // The picker works in UTC milliseconds.
        val keadaan = rememberDatePickerState(
            initialSelectedDateMillis = iso?.let { LocalDate.parse(it).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli() },
        )
        DatePickerDialog(
            onDismissRequest = { buka = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        keadaan.selectedDateMillis?.let {
                            ubah(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate().toString())
                        }
                        buka = false
                    },
                ) { Text("Pilih") }
            },
            dismissButton = { TextButton(onClick = { buka = false }) { Text("Batal") } },
        ) { DatePicker(state = keadaan) }
    }
}

@Composable
fun Sakelar(label: String, nyala: Boolean, ubah: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            .toggleable(value = nyala, role = Role.Switch, onValueChange = ubah),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, modifier = Modifier.weight(1f))
        Switch(checked = nyala, onCheckedChange = null)
    }
}

/** Confirmation before a destructive action. */
@Composable
fun Konfirmasi(judul: String, isi: String, tombol: String, batal: () -> Unit, lanjut: () -> Unit) {
    AlertDialog(
        onDismissRequest = batal,
        title = { Text(judul) },
        text = { Text(isi) },
        confirmButton = {
            TextButton(onClick = lanjut) { Text(tombol, color = MaterialTheme.colorScheme.error) }
        },
        dismissButton = { TextButton(onClick = batal) { Text("Batal") } },
    )
}

@Composable
fun TombolHapus(label: String, klik: () -> Unit) {
    TextButton(onClick = klik, modifier = Modifier.heightIn(min = 48.dp)) {
        Text(label, color = MaterialTheme.colorScheme.error)
    }
}

@Composable
fun TombolLain(label: String, klik: () -> Unit) {
    OutlinedButton(onClick = klik, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text(label) }
}

@Composable
fun Kartu(klik: (() -> Unit)? = null, isi: @Composable ColumnScope.() -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = (if (klik == null) Modifier else Modifier.clickable(onClick = klik))
                .fillMaxWidth().heightIn(min = 48.dp).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            content = isi,
        )
    }
}

@Composable
fun Judul(teks: String, penjelasan: String? = null) {
    Column(modifier = Modifier.padding(top = 8.dp)) {
        Text(teks, style = MaterialTheme.typography.titleMedium)
        if (penjelasan != null) Penjelasan(penjelasan)
    }
}

@Composable
fun Penjelasan(teks: String) {
    Text(teks, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
fun Peringatan(teks: String) {
    Text("Perhatian: $teks", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
}

/** A label on the left, an amount on the right in tabular figures. */
@Composable
fun Angkanya(label: String, nilai: String, tebal: Boolean = false) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(label, modifier = Modifier.weight(1f), fontWeight = if (tebal) FontWeight.Bold else null)
        Text(
            nilai,
            style = MaterialTheme.typography.bodyLarge.angkaTabular(),
            fontWeight = if (tebal) FontWeight.Bold else FontWeight.Medium,
            textAlign = TextAlign.End,
        )
    }
}

@Composable
fun Kosong(pesan: String, tombol: String? = null, klik: () -> Unit = {}) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(pesan, textAlign = TextAlign.Center)
        if (tombol != null) OutlinedButton(onClick = klik, modifier = Modifier.heightIn(min = 48.dp)) { Text(tombol) }
    }
}
