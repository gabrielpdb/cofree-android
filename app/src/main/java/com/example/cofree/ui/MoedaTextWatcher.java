package com.example.cofree.ui;

import android.text.Editable;
import android.text.TextWatcher;
import android.widget.EditText;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.Locale;

public class MoedaTextWatcher implements TextWatcher {

    private final EditText editText;
    private boolean atualizando = false;

    public MoedaTextWatcher(EditText editText) {
        this.editText = editText;
    }

    @Override
    public void beforeTextChanged(
            CharSequence s,
            int start,
            int count,
            int after
    ) {
    }

    @Override
    public void onTextChanged(
            CharSequence s,
            int start,
            int before,
            int count
    ) {
    }

    @Override
    public void afterTextChanged(Editable editable) {

        if (atualizando) {
            return;
        }

        atualizando = true;

        String valor = editable.toString();

        // Mantém somente os números digitados
        String numeros = valor.replaceAll("[^0-9]", "");

        if (numeros.isEmpty()) {
            editText.setText("");
            atualizando = false;
            return;
        }

        BigDecimal valorDecimal = new BigDecimal(numeros)
                .divide(new BigDecimal("100"));

        NumberFormat formato = NumberFormat.getCurrencyInstance(
                new Locale("pt", "BR")
        );

        formato.setMinimumFractionDigits(2);
        formato.setMaximumFractionDigits(2);

        String valorFormatado = formato.format(valorDecimal);

        editText.setText(valorFormatado);
        editText.setSelection(valorFormatado.length());

        atualizando = false;
    }
}
