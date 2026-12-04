package com.example.cofree.repository;

import android.content.Context;

import com.example.cofree.api.ApiClient;
import com.example.cofree.api.ApiResponse;

import org.json.JSONObject;

import java.io.IOException;

public class IncomeRepository {

    private final ApiClient apiClient;

    public IncomeRepository(Context context) {
        apiClient = new ApiClient(context);
    }

    public ApiResponse getIncome(int id) throws IOException {
        return apiClient.request("/incomes/" + id, "GET", null);
    }

    public ApiResponse createIncome(JSONObject body) throws IOException {
        return apiClient.request("/incomes", "POST", body);
    }

    public ApiResponse updateIncome(int id, JSONObject body) throws IOException {
        return apiClient.request("/incomes/" + id, "PUT", body);
    }

    public ApiResponse deleteIncome(int id) throws IOException {
        return apiClient.request("/incomes/" + id, "DELETE", null);
    }

    public ApiResponse getAccounts() throws IOException {
        return apiClient.request("/accounts", "GET", null);
    }

    public ApiResponse getIncomeCategories() throws IOException {
        return apiClient.request("/income_categories", "GET", null);
    }
}
