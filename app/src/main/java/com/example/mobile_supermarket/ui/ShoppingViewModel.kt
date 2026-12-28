package com.example.mobile_supermarket.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mobile_supermarket.domain.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

internal sealed interface ShoppingLoad {
    data object Loading : ShoppingLoad
    data object Failed : ShoppingLoad
    data class Ready(val shopping: ShoppingState) : ShoppingLoad
}

internal enum class AccountError { INVALID, TAKEN, DENIED, STORAGE }
internal data class AuthState(val account: Account? = null, val busy: Boolean = false, val error: AccountError? = null)

internal class ShoppingViewModel(private val accounts: Accounts) : ViewModel() {
    private val authState = MutableStateFlow(AuthState())
    val auth = authState.asStateFlow()
    private val state = MutableStateFlow<ShoppingLoad>(ShoppingLoad.Loading)
    val shopping = state.asStateFlow()
    private val failures = Channel<Unit>(Channel.CONFLATED)
    val writeFailures = failures.receiveAsFlow()
    private val writes = Mutex()
    private var repository: ShoppingRepository? = null
    private var observer: Job? = null

    fun authenticate(username: String, password: String, registering: Boolean) {
        if (authState.value.busy || authState.value.account != null) return
        authState.value = AuthState(busy = true)
        viewModelScope.launch {
            try {
                when (val result = if (registering) accounts.register(username, password) else accounts.login(username, password)) {
                    is SignInResult.Success -> {
                        repository = accounts.shoppingFor(result.account)
                        load()
                        authState.value = AuthState(account = result.account)
                    }
                    SignInResult.Invalid -> authState.value = AuthState(error = AccountError.INVALID)
                    SignInResult.Taken -> authState.value = AuthState(error = AccountError.TAKEN)
                    SignInResult.Denied -> authState.value = AuthState(error = AccountError.DENIED)
                }
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) { authState.value = AuthState(error = AccountError.STORAGE) }
        }
    }

    fun clearAuthError() { authState.value = authState.value.copy(error = null) }

    fun signOut() {
        if (submitting.value) return
        observer?.cancel()
        repository = null
        state.value = ShoppingLoad.Loading
        while (failures.tryReceive().isSuccess) { }
        authState.value = AuthState()
    }

    fun load() {
        val current = repository ?: return
        observer?.cancel()
        state.value = ShoppingLoad.Loading
        observer = viewModelScope.launch {
            current.shopping.catch { state.value = ShoppingLoad.Failed }
                .collect { state.value = ShoppingLoad.Ready(it) }
        }
    }

    private fun write(block: suspend (ShoppingRepository) -> Unit) {
        val current = repository ?: return
        viewModelScope.launch {
            writes.withLock {
                if (repository !== current) return@withLock
                try { block(current) }
                catch (cancelled: CancellationException) { throw cancelled }
                catch (_: Exception) { if (repository === current) failures.trySend(Unit) }
            }
        }
    }

    fun saveProfile(profile: ProfileInfo, onSaved: () -> Unit) = write { current ->
        val account = authState.value.account ?: return@write
        val saved = accounts.update(account, profile)
        if (repository === current) {
            authState.value = AuthState(account = saved)
            onSaved()
        }
    }

    fun saveAddress(id: Int, delivery: Delivery) = write { it.saveAddress(id, delivery) }
    fun deleteAddress(id: Int) = write { it.deleteAddress(id) }
    fun changeCart(productId: Int, delta: Int) = write { it.changeCart(productId, delta) }
    fun removeFromCart(productId: Int) = write { it.removeFromCart(productId) }
    fun saveProduct(product: Product, onSaved: () -> Unit) = write { current ->
        current.saveProduct(product)
        if (repository === current) onSaved()
    }
    fun remindShipment(orderId: Int, onSent: () -> Unit) = write { current ->
        if (current.remindShipment(orderId) && repository === current) onSent()
    }
    fun readReminder(orderId: Int) = write { it.markReminderRead(orderId) }
    fun shipOrder(orderId: Int) = write { it.shipOrder(orderId) }

    private val submitting = MutableStateFlow(false)
    val isSubmitting = submitting.asStateFlow()

    fun submit(request: CheckoutRequest, onResult: (CheckoutResult) -> Unit) {
        val current = repository ?: return
        if (!submitting.compareAndSet(false, true)) return
        viewModelScope.launch {
            try {
                writes.withLock { if (repository === current) onResult(current.submitCheckout(request)) }
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) { failures.trySend(Unit) }
            finally { submitting.value = false }
        }
    }
}
