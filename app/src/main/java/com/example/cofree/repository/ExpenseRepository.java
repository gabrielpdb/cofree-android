package com.example.cofree.repository;

import android.content.Context;

import com.example.cofree.api.ApiClient;
import com.example.cofree.api.ApiResponse;

import org.json.JSONObject;

import java.io.IOException;

public class ExpenseRepository {

    private final ApiClient apiClient;

    public ExpenseRepository(Context context) {
        apiClient = new ApiClient(context);
    }

    public ApiResponse getExpense(int id) throws IOException {
        return apiClient.request("/expenses/" + id, "GET", null);
    }

    public ApiResponse createExpense(JSONObject body) throws IOException {
        return apiClient.request("/expenses", "POST", body);
    }

    public ApiResponse updateExpense(int id, JSONObject body) throws IOException {
        return apiClient.request("/expenses/" + id, "PUT", body);
    }

    public ApiResponse deleteExpense(int id) throws IOException {
        return apiClient.request("/expenses/" + id, "DELETE", null);
    }

    public ApiResponse getAccounts() throws IOException {
        return apiClient.request("/accounts", "GET", null);
    }

    public ApiResponse getExpenseCategories() throws IOException {
        return apiClient.request("/expense_categories", "GET", null);
    }
}
