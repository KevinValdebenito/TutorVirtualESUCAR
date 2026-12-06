package cl.duoc.tutorvirtual.data.remote

import cl.duoc.tutorvirtual.data.model.RespuestaCrossref
import retrofit2.http.GET

interface ApiService {
    @GET(
        "works?query.bibliographic=metodolog%C3%ADa%20de%20la%20investigaci%C3%B3n" +
            "%20cient%C3%ADfica%20ciencias%20sociales&filter=type:journal-article&rows=3&select=DOI,title"
    )
    suspend fun obtenerReferencias(): RespuestaCrossref
}