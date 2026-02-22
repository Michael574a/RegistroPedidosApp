package com.example.registropedidosapp;
import java.util.List;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.Field;
import retrofit2.http.FormUrlEncoded;
import retrofit2.http.GET;
import retrofit2.http.Header;
import retrofit2.http.POST;
import retrofit2.http.Path;

public interface ApiService {
    @POST("/auth/login")
    Call<LoginResponse> login(@Body LoginRequest request);
    @POST("orders")
    Call<Void> enviarPedido(
            @Header("Authorization") String token,
            @Body PedidoDTO pedido
    );
    @POST("orders")
    Call<Void> enviarsPedido(
            @Header("Authorization") String token,
            @Body PedidoDTO pedido
    );
    @GET("orders")
    Call<List<PedidoDTO>> obtenerPedidos(@Header("Authorization") String token);
    @GET("orders/{id}")
    Call<PedidoDTO> obtenerDetallePedido(
            @Header("Authorization") String token,
            @Path("id") int pedidoId
    );
}