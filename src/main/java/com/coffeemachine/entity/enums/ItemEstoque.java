package com.coffeemachine.entity.enums;

import lombok.Getter;

@Getter
public enum ItemEstoque {
    AGUA("Água"),
    CAFE("Café em grãos"),
    LEITE("Leite"),
    CHOCOLATE("Chocolate em pó"),
    ACUCAR("Açúcar"),
    COPOS("Copos");

    private final String nome;

    ItemEstoque(String nome) {
        this.nome = nome;
    }
}
