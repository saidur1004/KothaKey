package io.github.saidur1004.kothakey.core.data

import android.content.Context
import android.os.UserManager
import androidx.core.content.ContextCompat

/**
 * Direct Boot safety helper.
 *
 * When the IME starts on the lock screen before first unlock (android:directBootAware="true"),
 * credential-encrypted storage (standard DataStore/Room paths) throws IllegalStateException.
 * Callers must check [isUserUnlocked] before touching credential-encrypted stores.
 */
object DirectBootStorageHelper {
    fun isUserUnlocked(context: Context): Boolean {
        val userManager = context.getSystemService(UserManager::class.java) ?: return true
        return userManager.isUserUnlocked
    }

    fun deviceProtectedContext(context: Context): Context {
        return ContextCompat.createDeviceProtectedStorageContext(context) ?: context
    }
}
