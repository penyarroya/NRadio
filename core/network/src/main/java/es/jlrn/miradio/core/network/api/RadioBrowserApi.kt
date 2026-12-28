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
    @SerializedName("lastcheckok") val activa: Int
)

internal interface RadioBrowserApi {
    @GET("json/stations/bycountrycodeexact/ES")
    suspend fun obtenerEmisorasEspana(
        @Query("limit") limite: Int = 60,
        @Query("order") orden: String = "clickcount",
        @Query("reverse") inverso: Boolean = true,
        @Query("hidebroken") ocultarRotas: Boolean = true
    ): List<RadioStationDto>

    @GET("json/stations/search")
    suspend fun buscarEmisoras(
        @Query("name") nombre: String,
        @Query("countrycode") codigoPais: String = "ES",
        @Query("limit") limite: Int = 40,
        @Query("hidebroken") ocultarRotas: Boolean = true
    ): List<RadioStationDto>
}
