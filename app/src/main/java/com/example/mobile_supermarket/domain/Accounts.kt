package com.example.mobile_supermarket.domain

internal data class ProfileInfo(val nickname: String, val name: String, val phone: String)
internal data class Account(val id: Int, val username: String, val admin: Boolean, val profile: ProfileInfo)

internal sealed interface SignInResult {
    data class Success(val account: Account) : SignInResult
    data object Invalid : SignInResult
    data object Taken : SignInResult
    data object Denied : SignInResult
}

internal interface Accounts {
    suspend fun register(username: String, password: String): SignInResult
    suspend fun login(username: String, password: String): SignInResult
    suspend fun update(account: Account, profile: ProfileInfo): Account
    fun shoppingFor(account: Account): ShoppingRepository
}
