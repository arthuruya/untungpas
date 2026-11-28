package com.example.hpp.domain

/** A broken rule. [kolom] names the field so a form can show [message] under it. */
class AturanDilanggar(val kolom: String, message: String) : RuntimeException(message)

/** The signed-in Pengguna may not do this. */
class AksesDitolak(message: String = "Peran Anda tidak boleh melakukan ini.") : RuntimeException(message)
