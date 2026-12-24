package com.example.gastitos.red;

import retrofit2.Call;
import retrofit2.http.GET;

// Endpoint HTTPS para obtener un consejo
public interface ApiConsejo {
    @GET("advice")
    Call<RespuestaConsejo> obtenerConsejo();
}
