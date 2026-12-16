package cl.duoc.tutorvirtual.data.remote

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Contrato Retrofit hacia el microservicio Spring Boot `academico-service` (puerto 8082),
 * independiente de la API externa Crossref (`ApiService`).
 */
interface AcademicoApiService {

    // ==================== HITOS ====================
    @GET("api/hitos")
    suspend fun listarHitos(@Query("estado") estado: String? = null): List<HitoDto>

    @POST("api/hitos")
    suspend fun crearHito(@Body request: HitoRequestDto): HitoDto

    @PUT("api/hitos/{id}")
    suspend fun actualizarHito(
        @Path("id") id: Long,
        @Body request: HitoRequestDto
    ): HitoDto

    @DELETE("api/hitos/{id}")
    suspend fun eliminarHito(@Path("id") id: Long): Response<Unit>

    // ==================== AVANCES ====================
    @GET("api/avances")
    suspend fun listarAvances(@Query("hitoId") hitoId: Long? = null): List<AvanceDto>

    @POST("api/avances")
    suspend fun crearAvance(@Body request: AvanceRequestDto): AvanceDto

    @PUT("api/avances/{id}")
    suspend fun actualizarAvance(
        @Path("id") id: Long,
        @Body request: AvanceRequestDto
    ): AvanceDto

    @DELETE("api/avances/{id}")
    suspend fun eliminarAvance(@Path("id") id: Long): Response<Unit>

    // ==================== FAQS ====================
    @GET("api/faqs")
    suspend fun listarFaqs(
        @Query("categoria") categoria: String? = null,
        @Query("q") query: String? = null
    ): List<FaqDto>

    @GET("api/faqs/categorias")
    suspend fun listarCategoriasFaq(): List<String>

    @POST("api/faqs")
    suspend fun crearFaq(@Body request: FaqRequestDto): FaqDto

    @PUT("api/faqs/{id}")
    suspend fun actualizarFaq(
        @Path("id") id: Long,
        @Body request: FaqRequestDto
    ): FaqDto

    @DELETE("api/faqs/{id}")
    suspend fun eliminarFaq(@Path("id") id: Long): Response<Unit>
}
