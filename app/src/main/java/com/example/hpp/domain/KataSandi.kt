package com.example.hpp.domain

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * PBKDF2-HMAC-SHA256 hashes for passwords and the Kode pemulihan, stored as
 * `pbkdf2_sha256$iterations$salt$hash` (salt and hash in Base64).
 */
object KataSandi {
    private const val ALGORITMA = "pbkdf2_sha256"
    private const val ITERASI = 210_000
    private const val PANJANG_BIT = 256

    fun buatHash(rahasia: String): String {
        val garam = ByteArray(16).also(SecureRandom()::nextBytes)
        val b64 = Base64.getEncoder()
        return listOf(
            ALGORITMA,
            ITERASI,
            b64.encodeToString(garam),
            b64.encodeToString(turunkan(rahasia, garam, ITERASI)),
        ).joinToString("$")
    }

    fun cocok(rahasia: String, tersimpan: String): Boolean {
        val bagian = tersimpan.split("$")
        if (bagian.size != 4 || bagian[0] != ALGORITMA) return false
        val iterasi = bagian[1].toIntOrNull()?.takeIf { it > 0 } ?: return false
        return try {
            val b64 = Base64.getDecoder()
            MessageDigest.isEqual(
                turunkan(rahasia, b64.decode(bagian[2]), iterasi),
                b64.decode(bagian[3]),
            )
        } catch (e: IllegalArgumentException) {
            false
        }
    }

    private fun turunkan(rahasia: String, garam: ByteArray, iterasi: Int): ByteArray =
        SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            .generateSecret(PBEKeySpec(rahasia.toCharArray(), garam, iterasi, PANJANG_BIT))
            .encoded
}
