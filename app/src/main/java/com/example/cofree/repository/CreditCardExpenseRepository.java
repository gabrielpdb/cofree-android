package com.example.cofree.repository;

import android.content.Context;

import com.example.cofree.api.ApiClient;
import com.example.cofree.api.ApiResponse;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;

public class CreditCardExpenseRepository {

    private final ApiClient apiClient;

    public CreditCardExpenseRepository(Context context) {
        this.apiClient = new ApiClient(context);
    }


    public ApiResponse getInstallment(int installmentId) throws IOException {
        return apiClient.request(
                "/installments/" + installmentId,
                "GET",
                null
        );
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

    public ApiResponse getCurrentInvoice(int cardId) throws IOException {
        return apiClient.request(
                "/invoices/" + cardId + "/current",
                "GET",
                null
        );
    }

    public ApiResponse getInvoice(int invoiceId) throws IOException {
        return apiClient.request(
                "/invoices/" + invoiceId,
                "GET",
                null
        );
    }

    public ApiResponse getPreviousInvoice(int invoiceId) throws IOException {
        return apiClient.request(
                "/invoices/" + invoiceId + "/prev",
                "GET",
                null
        );
    }

    public ApiResponse getNextInvoice(int invoiceId) throws IOException {
        return apiClient.request(
                "/invoices/" + invoiceId + "/next",
                "GET",
                null
        );
    }

    public ApiResponse getInstallmentsByInvoice(int invoiceId) throws IOException {
        return apiClient.request(
                "/installments/invoice/" + invoiceId,
                "GET",
                null
        );
    }

    /**
     * Realiza o pagamento integral de uma fatura.
     */
    public ApiResponse payInvoice(
            int invoiceId,
            int accountId,
            String date
    ) throws IOException, JSONException {

        JSONObject body = new JSONObject();

        body.put("invoice_id", invoiceId);
        body.put("account_id", accountId);
        body.put("date", date);

        return apiClient.request(
                "/invoices/pay",
                "POST",
                body
        );
    }
}
