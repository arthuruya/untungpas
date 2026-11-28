package com.example.hpp.domain

/** One Pengguna holds exactly one Peran. [kode] is the value stored in the database. */
enum class Peran(val kode: String, val label: String) {
    PEMILIK("pemilik", "Pemilik"),
    OPERATOR("operator", "Operator produksi"),
    KEUANGAN("keuangan", "Bagian keuangan"),
    MANAJER("manajer", "Manajer"),
}

enum class StatusBatch(val kode: String, val label: String) {
    DRAFT("draft", "Draft"),
    LENGKAP("lengkap", "Lengkap"),
}

enum class ModeBop(val kode: String, val label: String) {
    LANGSUNG("langsung", "BOP langsung"),
    PERSENTASE_BTKL("persentase_btkl", "BOP persentase BTKL"),
}
