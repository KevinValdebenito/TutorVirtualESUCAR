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
 * Contrato Retrofit hacia el microservicio Spring Boot `usuarios-service` (puerto 8081).
 */
interface UsuariosApiService {

    @POST("api/auth/login")
    suspend fun login(@Body request: LoginRequestDto): AuthResponseDto

    @POST("api/auth/register")
    suspend fun register(@Body request: RegisterRequestDto): UsuarioDto

    @POST("api/auth/recover")
    suspend fun recoverPassword(@Body request: RecoverPasswordRequestDto): RecoverResponseDto

    @POST("api/auth/reset-password")
    suspend fun resetPassword(@Body request: ResetPasswordRequestDto): ResetPasswordResponseDto

    @GET("api/usuarios")
    suspend fun listarUsuarios(@Query("rol") rol: String? = null): List<UsuarioDto>

    @GET("api/usuarios/{id}")
    suspend fun obtenerUsuario(@Path("id") id: Long): UsuarioDto

    @POST("api/usuarios")
    suspend fun crearUsuario(@Body request: RegisterRequestDto): UsuarioDto

    @PUT("api/usuarios/{id}")
    suspend fun actualizarUsuario(
        @Path("id") id: Long,
        @Body request: UpdateUsuarioRequestDto
    ): UsuarioDto

    @DELETE("api/usuarios/{id}")
    suspend fun eliminarUsuario(@Path("id") id: Long): Response<Unit>

    @GET("api/roles")
    suspend fun listarRoles(): List<RolInfoDto>
}
