package com.example.cofree.repository;

import android.content.Context;

import com.example.cofree.api.ApiClient;
import com.example.cofree.api.ApiResponse;

import org.json.JSONObject;

import java.io.IOException;

public class TransactionRepository {

    private final ApiClient apiClient;

    public TransactionRepository(Context context) {
        apiClient = new ApiClient(context);
    }

    /**
     * Consulta as movimentações de um período.
     *
     * @param start Data inicial no formato YYYY-MM-DD
     * @param end   Data final no formato YYYY-MM-DD
     */
    public ApiResponse getTransactions(
            String start,
            String end
    ) throws IOException {

        JSONObject body = new JSONObject();

        try {
            body.put("start", start);
            body.put("end", end);

        } catch (Exception e) {
            throw new IllegalArgumentException(
                    "Erro ao montar os parâmetros da consulta.", e
            );
        }

        return apiClient.request(
                "/transactions",
                "POST",
                body
        );
    }

    /**
     * Consulta movimentações com filtros.
     *
     * @param start   Data inicial
     * @param end     Data final
     * @param filters Objeto JSON contendo os filtros opcionais
     */
    public ApiResponse getTransactions(
            String start,
            String end,
            JSONObject filters
    ) throws IOException {

        JSONObject body = new JSONObject();

        try {
            body.put("start", start);
            body.put("end", end);

            if (filters != null) {

                if (filters.has("types")) {
                    body.put("types", filters.get("types"));
                }

                if (filters.has("search")) {
                    body.put("search", filters.get("search"));
                }

                if (filters.has("category")) {
                    body.put("category", filters.get("category"));
                }
            }

        } catch (Exception e) {
            throw new IllegalArgumentException(
                    "Erro ao montar os parâmetros da consulta.", e
            );
        }

        return apiClient.request(
                "/transactions",
                "POST",
                body
        );
    }
}
