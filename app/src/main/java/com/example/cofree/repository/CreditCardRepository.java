package com.example.cofree.repository;

import android.content.Context;

import com.example.cofree.api.ApiClient;
import com.example.cofree.api.ApiResponse;
import com.example.cofree.model.CartaoCredito;
import com.example.cofree.model.SelectOption;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class CreditCardRepository {

    private final ApiClient apiClient;

    public CreditCardRepository(Context context) {
        this.apiClient = new ApiClient(context);
    }

    // LISTAR CARTÕES
    public ApiResponse getCards() throws IOException {
        return apiClient.request(
                "/credit_cards",
                "GET",
                null
        );
    }

    // BUSCAR CARTÃO POR ID
    public ApiResponse getCard(int id) throws IOException {
        return apiClient.request(
                "/credit_cards/" + id,
                "GET",
                null
        );
    }

    // LISTAR BANDEIRAS
    public ApiResponse getBrands() throws IOException {
        return apiClient.request(
                "/credit_cards/brands",
                "GET",
                null
        );
    }

    // CADASTRAR CARTÃO
    public ApiResponse createCard(JSONObject data) throws IOException {
        return apiClient.request(
                "/credit_cards",
                "POST",
                data
        );
    }

    // EDITAR CARTÃO
    public ApiResponse updateCard(int id, JSONObject data)
            throws IOException {

        return apiClient.request(
                "/credit_cards/" + id,
                "PUT",
                data
        );
    }

    // EXCLUIR CARTÃO
    public ApiResponse deleteCard(int id) throws IOException {
        return apiClient.request(
                "/credit_cards/" + id,
                "DELETE",
                null
        );
    }

    // CONVERTER RESPOSTA EM LISTA DE CARTÕES
    public List<CartaoCredito> parseCards(String responseBody)
            throws Exception {

        List<CartaoCredito> cartoes = new ArrayList<>();

        JSONArray jsonArray = new JSONArray(responseBody);

        for (int i = 0; i < jsonArray.length(); i++) {

            JSONObject json = jsonArray.getJSONObject(i);

            int id = json.getInt("id");

            String nome = json.getString("title");

            String bandeira = json.optString("brand", "");

            double limiteTotal = Double.parseDouble(
                    json.getString("limit")
            );

            double limiteUsado = Double.parseDouble(
                    json.getString("used_limit")
            );

            cartoes.add(new CartaoCredito(
                    id,
                    nome,
                    bandeira,
                    limiteTotal,
                    limiteUsado
            ));
        }

        return cartoes;
    }

    // CONVERTER RESPOSTA EM LISTA DE BANDEIRAS
    public SelectOption[] parseBrands(String responseBody)
            throws Exception {

        JSONArray jsonArray = new JSONArray(responseBody);

        SelectOption[] options = new SelectOption[jsonArray.length()];

        for (int i = 0; i < jsonArray.length(); i++) {

            JSONObject json = jsonArray.getJSONObject(i);

            int id = json.getInt("id");

            String description = json.getString("description");

            options[i] = new SelectOption(
                    id,
                    description
            );
        }

        return options;
    }
}
