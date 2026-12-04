package edu.bluejack24_2.novera.utils

import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec
import java.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom

object CryptoUtils {
    fun decryptAesBase64(encryptedBase64: String, key: String): String {
        val decoded = Base64.getDecoder().decode(encryptedBase64)
        val keyBytes = MessageDigest.getInstance("SHA-256").digest(key.toByteArray())
        
        val iv = decoded.copyOfRange(0, 16)
        val cipherText = decoded.copyOfRange(16, decoded.size)
        
        val secretKey = SecretKeySpec(keyBytes, "AES")
        val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding")
        val ivSpec = IvParameterSpec(iv)
        cipher.init(Cipher.DECRYPT_MODE, secretKey, ivSpec)

        val decryptedBytes = cipher.doFinal(cipherText)
        return String(decryptedBytes, Charsets.UTF_8)
    }
}
