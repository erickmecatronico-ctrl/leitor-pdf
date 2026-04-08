package com.example.model;

public class Produto {
    public String codigo;
    public String descricao;
    public String ncm;
    public String cfop;
    public String unidade;
    public Double quantidade;
    public Double valorUnitario;
    public Double valorTotal;

    @Override
    public String toString() {
        return codigo + " - " + descricao;
    }
}
