package com.example.model;

import java.util.ArrayList;
import java.util.List;

public class NotaFiscal {
    public String numero;
    public String serie;
    public String naturezaOperacao;
    public String chaveAcesso;
    public String dataEmissao;
    public String dataSaida;
    public String horaSaida;
    public String emitenteNome;
    public String emitenteCnpj;
    
    // --- DADOS DO DESTINATÁRIO ---
    public String destinatarioNome;
    public String destinatarioCnpj;
    
    // Novos campos adicionados:
    public String destinatarioEndereco; // Rua/Logradouro
    public String destinatarioBairro;
    public String destinatarioCep;
    
    public String destinatarioMunicipio;
    public String destinatarioUf;
    public String destinatarioFone;
    public String destinatarioInscricaoEstadual;

    public Double totalProdutos;
    public Double totalNota;
    
    public List<Produto> produtos = new ArrayList<>();
}
