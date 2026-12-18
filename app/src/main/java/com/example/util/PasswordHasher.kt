package com.example.util

import java.security.MessageDigest
import java.security.SecureRandom

object PasswordHasher {

  private const val DEFAULT_SALT_HEX = "6d6f7a61696b3230323673616c743031"

  fun hashPassword(password: String, saltHex: String? = null): String {
    val salt = saltHex ?: generateSaltHex()
    val digest = MessageDigest.getInstance("SHA-256")
    val bytes = digest.digest("$salt:$password".toByteArray(Charsets.UTF_8))
    val hashHex = bytes.joinToString("") { "%02x".format(it) }
    return "$salt:$hashHex"
  }

  fun verifyPassword(candidate: String, storedSaltAndHash: String): Boolean {
    val parts = storedSaltAndHash.split(":")
    if (parts.size != 2) return false
    val salt = parts[0]
    val expected = hashPassword(candidate, salt).toByteArray(Charsets.UTF_8)
    val actual = storedSaltAndHash.toByteArray(Charsets.UTF_8)
    return MessageDigest.isEqual(expected, actual)
  }

  fun defaultAdminHash(): String = hashPassword("admin", DEFAULT_SALT_HEX)

  private fun generateSaltHex(): String {
    val buf = ByteArray(16)
    SecureRandom().nextBytes(buf)
    return buf.joinToString("") { "%02x".format(it) }
  }
}
