package com.example.cofree.repository;

import android.content.Context;

import com.example.cofree.model.Categoria;
import com.example.cofree.api.ApiClient;
import com.example.cofree.api.ApiResponse;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public class CategoriaRepository {

    private final ApiClient apiClient;

    public CategoriaRepository(Context context) {
        apiClient = new ApiClient(context);
    }

    private String getEndpoint(Categoria.TipoCategoria tipo) {
        return tipo == Categoria.TipoCategoria.RECEITA
                ? "/income_categories"
                : "/expense_categories";
    }

    public List<Categoria> getCategorias(Categoria.TipoCategoria tipo)
            throws Exception {

        ApiResponse response = apiClient.request(
                getEndpoint(tipo),
                "GET",
                null
        );

        if (!response.isSuccessful()) {
            throw new Exception("Erro ao buscar categorias: "
                    + response.getBody());
        }

        JSONArray array = getArrayFromResponse(response.getBody());
        List<Categoria> categorias = new ArrayList<>();

        for (int i = 0; i < array.length(); i++) {
            JSONObject item = array.getJSONObject(i);

            categorias.add(new Categoria(
                    item.getInt("id"),
                    item.getString("title"),
                    item.optString("color", "#808080"),
                    tipo
            ));
        }

        return categorias;
    }

    public void criarCategoria(
            Categoria.TipoCategoria tipo,
            String nome,
            String cor
    ) throws Exception {

        JSONObject body = new JSONObject();
        body.put("title", nome);
        body.put("color", cor);

        ApiResponse response = apiClient.request(
                getEndpoint(tipo),
                "POST",
                body
        );

        if (!response.isSuccessful()) {
            throw new Exception("Erro ao criar categoria: "
                    + response.getBody());
        }
    }

    public void atualizarCategoria(
            Categoria.TipoCategoria tipo,
            int id,
            String nome,
            String cor
    ) throws Exception {

        JSONObject body = new JSONObject();
        body.put("title", nome);
        body.put("color", cor);

        ApiResponse response = apiClient.request(
                getEndpoint(tipo) + "/" + id,
                "PUT",
                body
        );

        if (!response.isSuccessful()) {
            throw new Exception("Erro ao atualizar categoria: "
                    + response.getBody());
        }
    }


    public void excluirCategoria(
            Categoria.TipoCategoria tipo,
            int id
    ) throws Exception {

        ApiResponse response = apiClient.request(
                getEndpoint(tipo) + "/" + id,
                "DELETE",
                null
        );

        if (!response.isSuccessful()) {
            String mensagem = extrairMensagemErro(response.getBody());
            throw new Exception(mensagem);
        }
    }

    private String extrairMensagemErro(String body) {
        if (body == null || body.trim().isEmpty()) {
            return "Não foi possível realizar a operação.";
        }

        try {
            JSONObject json = new JSONObject(body);

            String mensagem = json.optString("message", "");

            if (!mensagem.isEmpty()) {
                return mensagem;
            }

            return "Não foi possível realizar a operação.";

        } catch (Exception e) {
            return body;
        }
    }

    private JSONArray getArrayFromResponse(String body)
            throws Exception {

        if (body == null || body.trim().isEmpty()) {
            return new JSONArray();
        }

        String json = body.trim();

        if (json.startsWith("[")) {
            return new JSONArray(json);
        }

        JSONObject object = new JSONObject(json);

        if (object.has("data")) {
            Object data = object.get("data");

            if (data instanceof JSONArray) {
                return (JSONArray) data;
            }

            if (data instanceof JSONObject) {
                object = (JSONObject) data;
            }
        }

        if (object.has("categories")) {
            return object.getJSONArray("categories");
        }

        if (object.has("income_categories")) {
            return object.getJSONArray("income_categories");
        }

        if (object.has("expense_categories")) {
            return object.getJSONArray("expense_categories");
        }

        throw new Exception("Formato inesperado na resposta de categorias.");
    }
}
