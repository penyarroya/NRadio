package es.jlrn.miradio.core.network.api

import com.google.gson.annotations.SerializedName
import retrofit2.http.GET
import retrofit2.http.Query

internal data class RadioStationDto(
    @SerializedName("stationuuid") val id: String,
    @SerializedName("name") val nombre: String,
    @SerializedName("url_resolved") val urlResuelta: String?,
    @SerializedName("favicon") val favicon: String?,
    @SerializedName("tags") val tags: String?,
    @SerializedName("state") val estado: String?,
    @SerializedName("lastcheckok") val activa: Int
)

internal interface RadioBrowserApi {
    @GET("json/stations/search")
    suspend fun obtenerEmisorasPorZona(
        @Query("countrycode") codigoPais: String = "ES",
        @Query("state") provincia: String? = null,
        @Query("hidebroken") ocultarRotas: Boolean = true,
        @Query("order") orden: String = "clickcount",
        @Query("reverse") descendente: Boolean = true,
        @Query("limit") limite: Int = 50
    ): List<RadioStationDto>

    @GET("json/stations/search")
    suspend fun buscarEmisoras(
        @Query("name") nombre: String,
        @Query("hidebroken") ocultarRotas: Boolean = true,
        @Query("order") orden: String = "clickcount",
        @Query("reverse") descendente: Boolean = true,
        @Query("limit") limite: Int = 40
    ): List<RadioStationDto>
}