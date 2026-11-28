package com.amirnourhan.zarpulse.data
import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

class SecretStore(context:Context) {
 private val prefs=context.getSharedPreferences("encrypted_secrets",0)
 private fun key():SecretKey=synchronized(SecretStore::class.java) {
  val store=KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
  (store.getKey("zar-pulse-v1",null) as? SecretKey) ?: KeyGenerator.getInstance("AES","AndroidKeyStore").apply {
   init(KeyGenParameterSpec.Builder("zar-pulse-v1",KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT).setBlockModes("GCM").setEncryptionPaddings("NoPadding").build())
  }.generateKey()
 }
 fun put(id:String,value:String) {
  if(value.isEmpty()) { check(prefs.edit().remove(id).commit());return }
  val c=Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.ENCRYPT_MODE,key()) }
  check(prefs.edit().putString(id,Base64.encodeToString(c.iv+c.doFinal(value.toByteArray(Charsets.UTF_8)),Base64.NO_WRAP)).commit())
 }
 fun get(id:String):String {
  val raw=prefs.getString(id,null) ?: return ""
  val bytes=Base64.decode(raw,Base64.NO_WRAP)
  val c=Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.DECRYPT_MODE,key(),GCMParameterSpec(128,bytes.copyOfRange(0,12))) }
  return String(c.doFinal(bytes.copyOfRange(12,bytes.size)),Charsets.UTF_8)
 }
}
