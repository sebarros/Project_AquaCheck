package cl.aquacheck.data.remote
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query

data class MarineCurrent(val time: String?, val wave_height: Double?, val wave_direction: Double?, val wave_period: Double?)
data class MarineResponse(val current: MarineCurrent?)
interface MarineApi {
    @GET("v1/marine") suspend fun consultar(@Query("latitude") lat: Double, @Query("longitude") lon: Double,
        @Query("current") campos: String = "wave_height,wave_direction,wave_period"): MarineResponse
}
class MarineRepository(private val api: MarineApi = Retrofit.Builder().baseUrl("https://marine-api.open-meteo.com/").addConverterFactory(GsonConverterFactory.create()).build().create(MarineApi::class.java)) {
    suspend fun consultar(centro: String): MarineCurrent? {
        val (lat, lon) = when (centro) {
            "Centro Calbuco" -> -41.78 to - 73.12
            "Centro Puerto Montt" -> -41.54 to - 72.92
            "Centro Chiloé" -> -42.52 to - 73.72
            else -> return null
        }
        return api.consultar(lat, lon).current
    }
}
