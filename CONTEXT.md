# UntungPas

Aplikasi Android offline untuk membantu pemilik UMKM menghitung Harga Pokok Produksi (HPP) per unit dengan metode full costing dan menentukan harga jual dengan cost-plus pricing.

## Language

**Batch produksi**:
Satu kali proses produksi satu produk; satuan dasar perhitungan HPP. Menghasilkan sejumlah unit dengan BBB, BTKL, dan BOP miliknya sendiri.
_Avoid_: Transaksi produksi, periode

**Status batch**:
Draft saat bahan baru diisi Operator (belum ada HPP); Lengkap setelah BTKL dan BOP diisi Keuangan (HPP dihitung). Batch Lengkap boleh diedit kapan saja, HPP dihitung ulang, dan sistem mencatat siapa dan kapan terakhir mengubah.
_Avoid_: Final, terkunci

**Produk**:
Barang jadi yang dihasilkan UMKM; batch produksi dan resep selalu milik satu produk.
_Avoid_: Barang, item

**Resep**:
Template batch yang disimpan dari batch produksi: pemakaian bahan (bahan + qty), baris tenaga kerja (jam × tarif), pengaturan BOP, dan hasil standar. Dipilih saat membuat batch berikutnya agar terisi otomatis dan bisa diedit.
_Avoid_: Komposisi, formula

**Nonaktif**:
Status bahan baku, produk, atau akun pengguna yang sudah dipakai dan tidak boleh dihapus; tidak muncul di pilihan baru tetapi tetap tampil di data dan laporan lama. Yang belum pernah dipakai boleh dihapus.
_Avoid_: Arsip, hapus lunak

**Data contoh**:
Data usaha fiktif (Roti Bu Sari) beserta akun demo yang sudah ada saat aplikasi dipasang. Dihapus seluruhnya ketika pengguna memilih "Mulai usaha saya".
_Avoid_: Data dummy

## Peran

Sistem multi-peran dengan login. Satu pengguna memegang tepat satu peran.

**Pemilik**:
Pemilik usaha; boleh melakukan semua hal yang boleh dilakukan ketiga peran lain, serta mengelola akun pengguna dan backup. Akun pertama pada usaha nyata selalu Pemilik; akun peran lain bersifat opsional.
_Avoid_: Superadmin

**Operator produksi**:
Mencatat batch produksi dan pemakaian bahan.

**Bagian keuangan**:
Mengisi dan menghitung biaya produksi (BBB, BTKL, BOP) dan memutakhirkan harga bahan baku.

**Manajer**:
Melihat semua data (hanya baca) dan laporan, serta menetapkan markup dan harga jual.

**Kode pemulihan**:
Kode rahasia milik Pemilik, ditampilkan sekali saat akun dibuat, untuk membuat password baru jika lupa. Password akun lain direset oleh Pemilik.

## Laporan

Detail batch menampilkan tiga laporan dari data yang sama: **Laporan Rincian Biaya** (BBB, BTKL, BOP), **Laporan HPP** (total, per unit, reject), dan **Laporan Harga Jual** (markup, harga rekomendasi, laba per unit).

**Rekapitulasi**:
Laporan lintas batch per periode dan produk, dengan total dan rata-rata HPP per unit.

**Log aktivitas**:
Catatan siapa mengubah apa dan kapan.
_Avoid_: Audit trail

## Perhitungan

**Full costing**:
Metode HPP yang membebankan seluruh biaya produksi (BBB + BTKL + BOP, termasuk BOP tetap dan variabel) ke produk.
_Avoid_: Absorption costing, full-cost pricing

**HPP (Harga Pokok Produksi)**:
Total biaya produksi suatu periode atau batch menurut full costing. Tidak termasuk biaya non-produksi.
_Avoid_: COGS, biaya pokok

**HPP per unit**:
HPP dibagi unit layak jual (jumlah diproduksi dikurangi reject). Biaya reject diserap oleh unit layak jual.
_Avoid_: Biaya per unit

**Reject**:
Unit yang diproduksi tetapi tidak layak jual; dicatat per batch (default 0) dan harus lebih kecil dari jumlah diproduksi.
_Avoid_: Waste, gagal produksi

**BBB (Biaya Bahan Baku)**:
Biaya bahan utama yang menjadi bagian produk jadi dan dapat ditelusuri langsung ke produk.
_Avoid_: Direct material

**Bahan baku**:
Data master bahan: nama, satuan, harga satuan, stok, dan stok minimum. Tidak melacak supplier atau nota pembelian. Harga master diperbarui saat pengguna menjawab "ada bahan berubah?" ketika memakai resep; edit harga langsung di baris batch hanya berlaku untuk batch itu.
_Avoid_: Material, item

**Stok**:
Jumlah suatu bahan baku yang tersedia. Bertambah lewat Tambah stok, berkurang oleh Pemakaian bahan. Boleh menjadi kurang dari nol (dengan peringatan) karena pencatatan belanja sering terlambat. Stok tidak memengaruhi harga satuan. Berkurang sejak batch disimpan (termasuk Draft); mengubah batch menyesuaikan selisihnya, menghapus batch mengembalikannya. Draft boleh dihapus pembuatnya; batch Lengkap hanya oleh Pemilik atau Bagian keuangan.
_Avoid_: Persediaan, inventori

**Tambah stok**:
Mencatat jumlah bahan yang masuk, misalnya setelah belanja.
_Avoid_: Pembelian (tidak ada supplier atau nota)

**Stok minimum**:
Batas per bahan; stok pada atau di bawah batas ini disebut menipis.

**Pemakaian bahan**:
Baris dalam batch produksi yang menyatakan jumlah suatu bahan baku yang dipakai; BBB batch = jumlah (qty × harga satuan). Harga satuan disalin (snapshot) dari bahan baku saat batch dibuat; perubahan harga master tidak mengubah batch lama.
_Avoid_: Konsumsi bahan

**BTKL (Biaya Tenaga Kerja Langsung)**:
Upah pekerja yang langsung mengubah bahan baku menjadi produk jadi. Per batch dihitung dari baris tenaga kerja: jam kerja × tarif per jam. Upah harian/borongan dicatat sebagai 1 jam × nominal.
_Avoid_: Direct labor

**BOP (Biaya Overhead Pabrik)**:
Semua biaya produksi selain BBB dan BTKL (bahan penolong, listrik, penyusutan, dll).
_Avoid_: Overhead, factory overhead

**BOP langsung**:
Mode BOP di mana nominal overhead diinput langsung per batch produksi, bisa beberapa item.

**BOP persentase BTKL**:
Mode BOP di mana overhead batch = persentase tetap × BTKL batch tersebut.

**Biaya non-produksi**:
Biaya pemasaran, administrasi, dan umum. Di luar sistem; dianggap tertutup oleh markup.
_Avoid_: Biaya operasional

**Markup**:
Persentase laba yang ditetapkan pemilik di atas HPP per unit untuk memperoleh harga jual.
_Avoid_: Margin (margin dihitung dari harga jual, markup dari HPP)

**Markup default**:
Markup yang ditetapkan Manajer pada Produk; dipakai otomatis oleh batch Lengkap, dan boleh ditimpa pada batch tertentu.

**Kelipatan pembulatan**:
Nilai kelipatan rupiah (default Rp100) yang ditetapkan Manajer per Produk; harga jual selalu dibulatkan ke atas ke kelipatan ini. HPP sendiri tidak pernah dibulatkan.

**Harga jual**:
Harga jual rekomendasi per batch = pembulatan-atas(HPP per unit × (1 + markup)) menurut kelipatan pembulatan produk; disertai potensi laba per unit = harga jual (setelah pembulatan) − HPP per unit. Melekat ke batch, bukan ke produk; sistem tidak mengelola harga aktif.
_Avoid_: Harga aktif, harga kasir
