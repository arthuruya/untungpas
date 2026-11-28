package com.example.hpp

import android.app.Application
import android.content.Context
import com.example.hpp.data.BasisData
import com.example.hpp.data.RepoAkun
import com.example.hpp.data.RepoBatch
import com.example.hpp.data.RepoCadangan
import com.example.hpp.data.RepoMaster
import com.example.hpp.data.Sesi

/** The few objects the whole app shares; no dependency injection library. */
class Wadah(context: Context, val db: BasisData, val sesi: Sesi) {
    val akun = RepoAkun(db, sesi)
    val master = RepoMaster(db, sesi)
    val batch = RepoBatch(db, sesi)
    val cadangan = RepoCadangan(context, db, sesi)
}

class Aplikasi : Application() {
    val wadah by lazy {
        val db = BasisData.buka(this)
        Wadah(this, db, Sesi(this, db))
    }
}
