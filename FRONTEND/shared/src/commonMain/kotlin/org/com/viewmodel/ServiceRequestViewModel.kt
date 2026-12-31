package org.com.viewmodel

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.com.model.FundiListing
import org.com.model.ServiceRequest
import org.com.model.ServiceRequestCreatePayload
import org.com.network.ServiceRequestApi

data class ServiceRequestUiState(
    val selectedCategory: String = "Plumber",
    val verifiedOnly: Boolean = false,
    val fundis: List<FundiListing> = emptyList(),
    val isLoadingFundis: Boolean = false,
    val myRequests: List<ServiceRequest> = emptyList(),
    val isLoadingMyRequests: Boolean = false,
    val incomingRequests: List<ServiceRequest> = emptyList(),
    val isLoadingIncoming: Boolean = false,
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null
)

class ServiceRequestViewModel(
    private val api: ServiceRequestApi = ServiceRequestApi(),
    private val scope: CoroutineScope
) {
    private val _uiState = MutableStateFlow(ServiceRequestUiState())
    val uiState: StateFlow<ServiceRequestUiState> = _uiState.asStateFlow()

    fun clearMessages() {
        _uiState.update { it.copy(errorMessage = null, successMessage = null) }
    }

    fun selectCategory(category: String, lat: Double? = null, lng: Double? = null) {
        _uiState.update { it.copy(selectedCategory = category) }
        loadFundis(category = category, lat = lat, lng = lng, verifiedOnly = _uiState.value.verifiedOnly)
    }

    fun setVerifiedOnly(verifiedOnly: Boolean, lat: Double? = null, lng: Double? = null) {
        _uiState.update { it.copy(verifiedOnly = verifiedOnly) }
        loadFundis(category = _uiState.value.selectedCategory, lat = lat, lng = lng, verifiedOnly = verifiedOnly)
    }

    fun loadFundis(
        category: String = _uiState.value.selectedCategory,
        lat: Double? = null,
        lng: Double? = null,
        verifiedOnly: Boolean = _uiState.value.verifiedOnly
    ) {
        scope.launch {
            _uiState.update { it.copy(isLoadingFundis = true, errorMessage = null) }
            try {
                val res = api.findFundis(category = category, lat = lat, lng = lng, verifiedOnly = verifiedOnly)
                _uiState.update { state ->
                    if (res.success && res.data != null) {
                        state.copy(fundis = res.data, isLoadingFundis = false)
                    } else {
                        state.copy(
                            isLoadingFundis = false,
                            errorMessage = res.message.ifBlank { "Failed to load Fundis" }
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isLoadingFundis = false, errorMessage = e.message ?: "Failed to load Fundis")
                }
            }
        }
    }

    fun loadMyRequests() {
        scope.launch {
            _uiState.update { it.copy(isLoadingMyRequests = true, errorMessage = null) }
            try {
                val res = api.getMine()
                _uiState.update { state ->
                    if (res.success && res.data != null) {
                        state.copy(myRequests = res.data, isLoadingMyRequests = false)
                    } else {
                        state.copy(
                            isLoadingMyRequests = false,
                            errorMessage = res.message.ifBlank { "Failed to load your requests" }
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isLoadingMyRequests = false, errorMessage = e.message ?: "Failed to load your requests")
                }
            }
        }
    }

    fun loadIncomingRequests() {
        scope.launch {
            _uiState.update { it.copy(isLoadingIncoming = true, errorMessage = null) }
            try {
                val res = api.getIncoming()
                _uiState.update { state ->
                    if (res.success && res.data != null) {
                        state.copy(incomingRequests = res.data, isLoadingIncoming = false)
                    } else {
                        state.copy(
                            isLoadingIncoming = false,
                            errorMessage = res.message.ifBlank { "Failed to load incoming requests" }
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isLoadingIncoming = false, errorMessage = e.message ?: "Failed to load incoming requests")
                }
            }
        }
    }

    fun submitRequest(
        payload: ServiceRequestCreatePayload,
        onSuccess: (List<ServiceRequest>) -> Unit = {}
    ) {
        scope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null, successMessage = null) }
            try {
                if (payload.quickRequest) {
                    val res = api.createQuick(payload)
                    if (res.success && res.data != null) {
                        _uiState.update { state ->
                            state.copy(
                                isSubmitting = false,
                                myRequests = res.data + state.myRequests,
                                successMessage = res.message.ifBlank { "Quick request sent to nearest Fundis" }
                            )
                        }
                        onSuccess(res.data)
                    } else {
                        _uiState.update {
                            it.copy(isSubmitting = false, errorMessage = res.message.ifBlank { "Failed to send quick request" })
                        }
                    }
                } else {
                    val res = api.create(payload)
                    if (res.success && res.data != null) {
                        val created = res.data
                        _uiState.update { state ->
                            state.copy(
                                isSubmitting = false,
                                myRequests = listOf(created) + state.myRequests,
                                successMessage = res.message.ifBlank { "Service request sent" }
                            )
                        }
                        onSuccess(listOf(created))
                    } else {
                        _uiState.update {
                            it.copy(isSubmitting = false, errorMessage = res.message.ifBlank { "Failed to send request" })
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isSubmitting = false, errorMessage = e.message ?: "Failed to send request")
                }
            }
        }
    }

    fun acceptRequest(id: Long, agreedPrice: Double? = null) {
        runAction(
            call = { api.accept(id, agreedPrice) },
            isFundiSide = true,
            fallbackError = "Failed to accept request"
        )
    }

    fun declineRequest(id: Long, reason: String? = null) {
        runAction(
            call = { api.decline(id, reason) },
            isFundiSide = true,
            fallbackError = "Failed to decline request"
        )
    }

    fun counterOffer(id: Long, price: Double, note: String? = null) {
        runAction(
            call = { api.counterOffer(id, price, note) },
            isFundiSide = true,
            fallbackError = "Failed to send counter-offer"
        )
    }

    fun startRequest(id: Long) {
        runAction(
            call = { api.start(id) },
            isFundiSide = true,
            fallbackError = "Failed to start job"
        )
    }

    fun completeRequest(id: Long, agreedPrice: Double? = null) {
        runAction(
            call = { api.complete(id, agreedPrice) },
            isFundiSide = true,
            fallbackError = "Failed to complete job"
        )
    }

    fun cancelRequest(id: Long, reason: String? = null) {
        runAction(
            call = { api.cancel(id, reason) },
            isFundiSide = false,
            fallbackError = "Failed to cancel request"
        )
    }

    fun confirmCompletion(id: Long) {
        runAction(
            call = { api.confirm(id) },
            isFundiSide = false,
            fallbackError = "Failed to confirm completion"
        )
    }

    fun rateRequest(id: Long, rating: Int, comment: String? = null) {
        runAction(
            call = { api.rate(id, rating, comment) },
            isFundiSide = false,
            fallbackError = "Failed to submit rating"
        )
    }

    private fun runAction(
        call: suspend () -> org.com.model.ApiResponse<ServiceRequest>,
        isFundiSide: Boolean,
        fallbackError: String
    ) {
        scope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null, successMessage = null) }
            try {
                val res = call()
                _uiState.update { state ->
                    if (res.success && res.data != null) {
                        val updated = res.data
                        val nextIncoming = if (isFundiSide) {
                            state.incomingRequests.map { if (it.id == updated.id) updated else it }
                        } else state.incomingRequests
                        val nextMine = if (!isFundiSide) {
                            state.myRequests.map { if (it.id == updated.id) updated else it }
                        } else state.myRequests
                        state.copy(
                            isSubmitting = false,
                            incomingRequests = nextIncoming,
                            myRequests = nextMine,
                            successMessage = res.message.ifBlank { "Updated" }
                        )
                    } else {
                        state.copy(
                            isSubmitting = false,
                            errorMessage = res.message.ifBlank { fallbackError }
                        )
                    }
                }
                // Refresh incoming list if a quick request was accepted (siblings may have closed)
                if (res.success && isFundiSide) {
                    val refreshed = api.getIncoming()
                    if (refreshed.success && refreshed.data != null) {
                        _uiState.update { it.copy(incomingRequests = refreshed.data) }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isSubmitting = false, errorMessage = e.message ?: fallbackError)
                }
            }
        }
    }
}
