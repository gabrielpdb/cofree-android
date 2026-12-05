package com.example.cofree.repository;

import android.content.Context;

import com.example.cofree.api.ApiClient;
import com.example.cofree.api.ApiResponse;

import org.json.JSONObject;

import java.io.IOException;

public class TransferRepository {

    private final ApiClient apiClient;

    public TransferRepository(Context context) {
        this.apiClient = new ApiClient(context);
    }

    // Listar transferências
    public ApiResponse getTransfers() throws IOException {
        return apiClient.request("/transfers", "GET", null);
    }

    // Consultar transferência por ID
    public ApiResponse getTransfer(int id) throws IOException {
        return apiClient.request("/transfers/" + id, "GET", null);
    }

    // Criar transferência
    public ApiResponse createTransfer(JSONObject body) throws IOException {
        return apiClient.request("/transfers", "POST", body);
    }

    // Atualizar transferência
    public ApiResponse updateTransfer(int id, JSONObject body) throws IOException {
        return apiClient.request("/transfers/" + id, "PUT", body);
    }

    // Excluir transferência
    public ApiResponse deleteTransfer(int id) throws IOException {
        return apiClient.request("/transfers/" + id, "DELETE", null);
    }
}
