package com.example.currencyconverterapp.domain.model


import android.os.Parcelable
import com.google.gson.annotations.SerializedName
import kotlinx.parcelize.Parcelize

/**
 * Holds the base currency, publication date, and rates returned by the service.
 *
 * @author Stefan Bayne
 * @since 2022-10-25
 */
@Parcelize
data class CurrencyResponse(
    @SerializedName("base")
    val base: String,
    @SerializedName("date")
    val date: String,
    @SerializedName("rates")
    val rates: Rates
) : Parcelable