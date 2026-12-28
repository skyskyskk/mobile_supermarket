package com.example.mobile_supermarket.data

import android.database.sqlite.SQLiteConstraintException
import androidx.room.*
import com.example.mobile_supermarket.domain.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Locale
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

@Entity(tableName = "accounts", indices = [Index(value = ["username"], unique = true)])
internal data class AccountRow(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val username: String, val salt: ByteArray, val verifier: ByteArray, val admin: Boolean,
    val sha256: Boolean,
    val nickname: String, val name: String = "", val phone: String = ""
) {
    fun model() = Account(id, username, admin, ProfileInfo(nickname, name, phone))
}

@Dao
internal interface AccountDao {
    @Query("SELECT * FROM accounts WHERE username = :username") suspend fun find(username: String): AccountRow?
    @Insert suspend fun insert(row: AccountRow): Long
    @Query("UPDATE accounts SET nickname = :nickname, name = :name, phone = :phone WHERE id = :id")
    suspend fun update(id: Int, nickname: String, name: String, phone: String): Int
}

internal class LocalAccounts(private val database: MarketDatabase) : Accounts {
    private val dao = database.accountDao()
    private val usernames = Regex("[a-z0-9_]{3,24}")
    private fun String.normalized() = trim().lowercase(Locale.ROOT)

    private suspend fun derive(password: String, salt: ByteArray, sha256: Boolean): ByteArray = withContext(Dispatchers.Default) {
        val spec = PBEKeySpec(password.toCharArray(), salt, if (sha256) 600_000 else 1_300_000, 256)
        val algorithm = if (sha256) "PBKDF2WithHmacSHA256" else "PBKDF2WithHmacSHA1"
        try { SecretKeyFactory.getInstance(algorithm).generateSecret(spec).encoded }
        finally { spec.clearPassword() }
    }

    private suspend fun create(username: String, password: String, admin: Boolean): Account {
        val salt = ByteArray(16).also(SecureRandom()::nextBytes)
        val sha256 = android.os.Build.VERSION.SDK_INT >= 26
        val row = AccountRow(username = username, salt = salt, verifier = derive(password, salt, sha256),
            admin = admin, sha256 = sha256, nickname = if (admin) "管理员" else username)
        return row.copy(id = dao.insert(row).toInt()).model()
    }

    override suspend fun register(username: String, password: String): SignInResult {
        val key = username.normalized()
        if (!usernames.matches(key) || password.length !in 8..64 || password.isBlank()) return SignInResult.Invalid
        if (key == "admin" || dao.find(key) != null) return SignInResult.Taken
        return try { SignInResult.Success(create(key, password, false)) }
        catch (_: SQLiteConstraintException) { SignInResult.Taken }
    }

    override suspend fun login(username: String, password: String): SignInResult {
        val key = username.normalized()
        if (!usernames.matches(key) || password.length !in 8..64) return SignInResult.Denied
        if (key == "admin" && dao.find(key) == null) {
            try { create("admin", "admin123", true) } catch (_: SQLiteConstraintException) { }
        }
        val row = dao.find(key) ?: return SignInResult.Denied
        return if (MessageDigest.isEqual(row.verifier, derive(password, row.salt, row.sha256))) SignInResult.Success(row.model())
        else SignInResult.Denied
    }

    override suspend fun update(account: Account, profile: ProfileInfo): Account {
        val value = ProfileInfo(profile.nickname.trim(), profile.name.trim(), profile.phone.trim())
        require(value.nickname.length in 1..40 && value.name.length <= 40 && value.phone.length <= 32)
        check(dao.update(account.id, value.nickname, value.name, value.phone) == 1)
        return account.copy(profile = value)
    }

    override fun shoppingFor(account: Account): ShoppingRepository = RoomShoppingRepository(database, account)
}
