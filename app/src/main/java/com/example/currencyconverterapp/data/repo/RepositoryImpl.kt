package com.example.currencyconverterapp.data.repo

import com.example.currencyconverterapp.data.api.ApiService
import com.example.currencyconverterapp.domain.model.CurrencyResponse
import com.example.currencyconverterapp.domain.repository.Repository
import com.example.currencyconverterapp.domain.util.Resource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import javax.inject.Inject

/**
 * Fetches rates on the I/O dispatcher. Request cancellation passes back to the caller.
 *
 * @author Stefan Bayne
 * @since 2024-09-23
 */
class RepositoryImpl @Inject constructor(
    private val apiService: ApiService
) : Repository {

    /*
    Method to get all the rates and check the state of the request
     */
    override suspend fun getRates(base: String): Resource<CurrencyResponse> {
        return withContext(Dispatchers.IO) {
            try {
                val response = apiService.getRates(base)
                val result = response.body()
                if ((response.isSuccessful) && (result != null)) {
                    Resource.Success(result)
                } else {
                    Resource.Error(
                        response.message().takeUnless { it.isBlank() }
                            ?: "Unable to retrieve rates."
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: IOException) {
                Resource.Error("Unable to retrieve rates.", isConnectionFailure = true)
            } catch (e: Exception) {
                Resource.Error(e.message ?: "Unable to retrieve rates.")
            }
        }
    }
}
