package com.example.eismoapplication.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonPrimitive
import retrofit2.http.GET

@Serializable
data class StationDto(
    val id: JsonPrimitive? = null,
    val irenginys: JsonPrimitive? = null,
    val numeris: JsonPrimitive? = null,
    val pavadinimas: JsonPrimitive? = null,
    val kilometras: JsonPrimitive? = null,
    @SerialName("surinkimo_data_unix")
    val surinkimoDataUnix: JsonPrimitive? = null,
    @SerialName("oro_temperatura")
    val oroTemperatura: JsonPrimitive? = null,
    @SerialName("dangos_temperatura")
    val dangosTemperatura: JsonPrimitive? = null,
    @SerialName("vejo_greitis_vidut")
    val vejoGreitisVidut: JsonPrimitive? = null,
    @SerialName("vejo_greitis_maks")
    val vejoGreitisMaks: JsonPrimitive? = null,
    @SerialName("vejo_kryptis")
    val vejoKryptis: JsonPrimitive? = null,
    @SerialName("krituliu_tipas")
    val krituliuTipas: JsonPrimitive? = null,
    @SerialName("krituliu_kiekis")
    val krituliuKiekis: JsonPrimitive? = null,
    val matomumas: JsonPrimitive? = null,
    @SerialName("kelio_danga")
    val kelioDanga: JsonPrimitive? = null,
    @SerialName("sukibimo_koeficientas")
    val sukibimoKoeficientas: JsonPrimitive? = null,
    val lat: JsonPrimitive? = null,
    val lng: JsonPrimitive? = null,
    val perspejimai: List<WarningDto?>? = null
)

@Serializable
data class WarningDto(
    val pavadinimas: JsonPrimitive? = null,
    val kodas: JsonPrimitive? = null
)

interface EismoApiService {
    @GET("weather-conditions-service")
    suspend fun getWeatherConditions(): List<StationDto>
}
