# Uang dan jumlah disimpan sebagai INTEGER berskala

SQLite tidak punya tipe desimal; `REAL` menimbulkan galat pembulatan pada HPP. Maka uang disimpan sebagai sen (×100), jumlah bahan ×1000, persen dan jam ×100, dan dihitung di Kotlin dengan `BigDecimal`.

Akibatnya, di DB Browser `Rp2.577,32` tampil sebagai `257732`. View `v_*` menampilkan nilai yang sudah dibagi skalanya.
