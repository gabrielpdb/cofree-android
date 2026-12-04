package com.example.cofree.repository;

import android.content.Context;

import com.example.cofree.api.ApiClient;
import com.example.cofree.api.ApiResponse;
import com.example.cofree.model.Conta;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class ContaRepository {

    private final ApiClient apiClient;

    public ContaRepository(Context context) {
        this.apiClient = new ApiClient(context);
    }

    public ApiResponse getAccounts() throws IOException {
        return apiClient.request("/accounts", "GET", null);
    }

    public ApiResponse createAccount(JSONObject body) throws IOException {
        return apiClient.request("/accounts", "POST", body);
    }


    public ApiResponse updateAccount(int id, JSONObject body) throws IOException {
        return apiClient.request("/accounts/" + id, "PUT", body);
    }

    public ApiResponse deleteAccount(int id) throws IOException {
        return apiClient.request("/accounts/" + id, "DELETE", null);
    }


    public List<Conta> parseAccounts(String responseBody) throws Exception {

        List<Conta> contas = new ArrayList<>();

        JSONArray jsonArray = new JSONArray(responseBody);

        for (int i = 0; i < jsonArray.length(); i++) {

            JSONObject json = jsonArray.getJSONObject(i);

            int userId = json.getInt("user_id");

            int id = json.getInt("id");
            String nome = json.getString("title");
            double saldo = Double.parseDouble(
                    json.getString("current_balance")
            );

            String cor = json.getString("color");
            boolean hasYield = json.getBoolean("has_yield");
            int accountTypeId = json.getInt("account_type_id");

            Conta conta = new Conta(
                    id,
                    nome,
                    saldo,
                    0,
                    cor,
                    hasYield,
                    accountTypeId
            );

            contas.add(conta);
        }

        return contas;
    }
}
