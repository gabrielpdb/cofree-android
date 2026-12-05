package com.example.cofree.repository;

import android.content.Context;

import com.example.cofree.api.ApiClient;
import com.example.cofree.api.ApiResponse;

import org.json.JSONObject;

import java.io.IOException;

public class CreditCardExpenseRepository {

    private final ApiClient apiClient;

    public CreditCardExpenseRepository(Context context) {
        this.apiClient = new ApiClient(context);
    }

    public ApiResponse getExpensesByCard(int cardId) throws IOException {
        return apiClient.request(
                "/credit_card_expenses/card/" + cardId,
                "GET",
                null
        );
    }

    public ApiResponse getExpense(int id) throws IOException {
        return apiClient.request(
                "/credit_card_expenses/" + id,
                "GET",
                null
        );
    }

    public ApiResponse createExpense(JSONObject body) throws IOException {
        return apiClient.request(
                "/credit_card_expenses",
                "POST",
                body
        );
    }

    public ApiResponse updateExpense(int id, JSONObject body) throws IOException {
        return apiClient.request(
                "/credit_card_expenses/" + id,
                "PUT",
                body
        );
    }

    public ApiResponse deleteExpense(int id) throws IOException {
        return apiClient.request(
                "/credit_card_expenses/" + id,
                "DELETE",
                null
        );
    }
}
