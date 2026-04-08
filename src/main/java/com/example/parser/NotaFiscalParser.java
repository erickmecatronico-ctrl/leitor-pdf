package com.example.parser;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import com.example.model.NotaFiscal;
import com.example.model.Produto;

public class NotaFiscalParser {

    // --- MUDANÇA PRINCIPAL: Agora retorna uma LISTA de notas ---
    public static List<NotaFiscal> parse(String textoCompleto) {
        List<NotaFiscal> listaNotas = new ArrayList<>();

        // O Regex (?=...) é um "Lookahead". Ele quebra o texto ANTES de encontrar a frase.
        // Usamos "DATA DE RECEBIMENTO" pois é a primeira frase do canhoto da nota.
        // Se o PDF não tiver canhoto, tente usar "(?=DANFE)" ou "(?=RECEBEMOS DE)"
        String[] blocosNota = textoCompleto.split("(?=DATA DE RECEBIMENTO)");

        for (String bloco : blocosNota) {
            // Ignora blocos muito pequenos (lixo de leitura ou páginas em branco)
            if (bloco.trim().length() < 50) continue;

            // Processa cada bloco como se fosse uma nota única
            NotaFiscal nf = parseNotaIndividual(bloco);
            
            // Só adiciona se encontrou pelo menos um número de nota ou chave
            if (nf.numero != null || nf.chaveAcesso != null) {
                listaNotas.add(nf);
            }
        }

        return listaNotas;
    }

    // Transformei o antigo método "parse" neste método privado "parseNotaIndividual"
    private static NotaFiscal parseNotaIndividual(String texto) {
        NotaFiscal nf = new NotaFiscal();

        // --- CAMPOS SIMPLES ---
        nf.numero = find(texto, "Nº\\s+(\\d+)");
        nf.serie = find(texto, "SÉRIE\\s+(\\d+)");
        nf.chaveAcesso = find(texto, "(\\d{44})");
        nf.dataEmissao = find(texto, "DATA DE EMISSÃO[\\s\\S]*?(\\d{2}/\\d{2}/\\d{4})");
        nf.dataSaida = find(texto, "DATA DA ENTRADA / SAÍDA[\\s\\S]*?(\\d{2}/\\d{2}/\\d{4})");
        nf.horaSaida = find(texto, "HORA DA SAÍDA[\\s\\S]*?(\\d{2}:\\d{2}:\\d{2})");
        nf.emitenteNome = find(texto, "RECEBEMOS DE\\s+(.+?)\\s+OS PRODUTOS");
        nf.emitenteCnpj = find(texto, "(\\d{2}\\.\\d{3}\\.\\d{3}/\\d{4}-\\d{2})");
        nf.destinatarioCnpj = find(texto, "DESTINATÁRIO[\\s\\S]*?(\\d{2}\\.\\d{3}\\.\\d{3}/\\d{4}-\\d{2}|\\d{3}\\.\\d{3}\\.\\d{3}-\\d{2})");
                nf.destinatarioCep = find(texto, "CEP[\\s\\S]*?(\\d{2}\\.\\d{3}\\.\\d{3}/\\d{4}-\\d{2}|\\d{3}\\.\\d{3}\\.\\d{3}-\\d{2})");

        // --- NATUREZA DA OPERAÇÃO ---
        nf.naturezaOperacao = find(texto, "NATUREZA DA OPERAÇÃO[\\s\\S]*?(Venda.+|Compra.+|Devolu.+|Remessa.+|Transf.+|Retorno.+)");
        if (nf.naturezaOperacao != null && nf.naturezaOperacao.contains("\n")) {
            nf.naturezaOperacao = nf.naturezaOperacao.split("\n")[0].trim();
        }

        // --- DADOS DO DESTINATÁRIO (MUNICIPIO, ETC) ---
        Pattern pDet = Pattern.compile("MUNICÍPIO\\s+FONE\\s*/\\s*FAX\\s+UF\\s+INSCRIÇÃO\\s+ESTADUAL[\\s\\S]*?\\r?\\n\\s*(.+?)\\s+(\\d+)\\s+([A-Z]{2})\\s+(\\d+)");
        Matcher mDet = pDet.matcher(texto);

        if (mDet.find()) {
            nf.destinatarioMunicipio = mDet.group(1).trim();
            nf.destinatarioFone = mDet.group(2).trim();
            nf.destinatarioUf = mDet.group(3).trim();
            nf.destinatarioInscricaoEstadual = mDet.group(4).trim();
        } else {
             Pattern pDetBackup = Pattern.compile("\\n\\s*([A-Za-zÀ-ÿ ]+?)\\s+(\\d{8,14})\\s+([A-Z]{2})\\s+(\\d{8,14})");
             Matcher mBackup = pDetBackup.matcher(texto);
             if(mBackup.find()) {
                nf.destinatarioMunicipio = mBackup.group(1).trim();
                nf.destinatarioFone = mBackup.group(2).trim();
                nf.destinatarioUf = mBackup.group(3).trim();
                nf.destinatarioInscricaoEstadual = mBackup.group(4).trim();
             }
        }

        // --- TOTAIS ---
        nf.totalProdutos = parseDouble(find(texto, "VALOR TOTAL DOS PRODUTOS[\\s\\S]*?([0-9.]+,[0-9]{2})"));
        nf.totalNota = parseDouble(find(texto, "VALOR TOTAL DA NOTA[\\s\\S]*?([0-9.]+,[0-9]{2})"));

        // --- CORREÇÃO DO NOME ---
// =====================================================
// EXTRAÇÃO ROBUSTA DO NOME / RAZÃO SOCIAL
// =====================================================
String nomeEncontrado = null;

// Isola apenas o bloco do destinatário
Pattern pBloco = Pattern.compile(
    "DESTINATÁRIO/REMETENTE([\\s\\S]*?)FATURA",
    Pattern.CASE_INSENSITIVE
);
Matcher mBloco = pBloco.matcher(texto);

if (mBloco.find()) {
    String bloco = mBloco.group(1);
    String[] linhas = bloco.split("\\r?\\n");

    for (int i = linhas.length - 1; i >= 0; i--) {
        String linha = linhas[i].trim();

        if (linha.length() < 5) continue;

        // ignora datas
        if (linha.matches("\\d{2}/\\d{2}/\\d{4}")) continue;

        // ignora hora
        if (linha.matches("\\d{2}:\\d{2}:\\d{2}")) continue;

        // ignora CNPJ
        if (linha.matches("\\d{2}\\.\\d{3}\\.\\d{3}/\\d{4}-\\d{2}")) continue;

        // ignora CEP
        if (linha.matches(".*\\d{5}-?\\d{3}.*")) continue;

        // precisa ter letras
        if (!linha.matches(".*[A-ZÀ-Ú].*")) continue;

        nomeEncontrado = linha;
        break;
    }
}

nf.destinatarioNome = nomeEncontrado != null
    ? nomeEncontrado
    : "Não identificado";

// =====================================================
// EXTRAÇÃO ROBUSTA DE ENDEREÇO, BAIRRO E CEP
// =====================================================
String endereco = null;
String bairro = null;
String cep = null;

Pattern pEndereco = Pattern.compile(
    "ENDEREÇO[\\s\\S]*?\\n(.+)",
    Pattern.CASE_INSENSITIVE
);
Matcher mEnd = pEndereco.matcher(texto);

if (mEnd.find()) {
    endereco = mEnd.group(1).trim();
}

// --- BAIRRO ---
Pattern pBairro = Pattern.compile(
    "BAIRRO\\s*/\\s*DISTRITO\\s+CEP[\\s\\S]*?\\n(.+)",
    Pattern.CASE_INSENSITIVE
);
Matcher mBai = pBairro.matcher(texto);

if (mBai.find()) {
    bairro = mBai.group(1).trim();
}

// --- CEP (fallback se não veio antes) ---
Pattern pCep = Pattern.compile("(\\d{5}-?\\d{3})");
Matcher mCep = pCep.matcher(texto);

if (mCep.find()) {
    cep = mCep.group(1);
}

// --- LIMPEZA ---
if (endereco != null && endereco.length() > 120)
    endereco = endereco.substring(0, 120);

if (bairro != null && bairro.matches(".*\\d{2}/\\d{2}/\\d{4}.*"))
    bairro = null;

// --- ATRIBUI ---
nf.destinatarioEndereco = endereco != null ? endereco : "";
nf.destinatarioBairro = bairro != null ? bairro : "";
nf.destinatarioCep = cep != null ? cep : nf.destinatarioCep;

        // --- PRODUTOS ---
        parseProdutos(texto, nf);

        return nf;
    }

    private static void parseProdutos(String texto, NotaFiscal nf) {
        String inicioSecao = "DADOS DO PRODUTO / SERVIÇO";
        String fimSecao = "CÁLCULO DO ISSQN"; 
        
        int startIndex = texto.indexOf(inicioSecao);
        int endIndex = texto.lastIndexOf(fimSecao); // Usei lastIndexOf para pegar o último, caso haja repetição

        if (startIndex == -1) return;
        if (endIndex == -1 || endIndex < startIndex) endIndex = texto.length();

        String textoProdutos = texto.substring(startIndex, endIndex);
        String[] linhas = textoProdutos.split("\\r?\\n");

        Pattern patternNCM = Pattern.compile("(\\d{8})");
        Pattern patternValoresOcultos = Pattern.compile("([0-9.]+,[0-9]{2})\\s+([0-9.]+,[0-9]{2})\\s+([0-9.]+,[0-9]{2})");

        StringBuilder descricaoBuffer = new StringBuilder();

        for (String linhaOriginal : linhas) {
            String linha = linhaOriginal.replaceAll("[\\h]+", " ").trim();
            if (linha.isEmpty()) continue;

            // Ignora cabeçalhos repetidos de outras páginas
            if (linha.contains("DADOS DO PRODUTO") || linha.contains("DESCRIÇÃO DO") || linha.contains("DATA DE RECEBIMENTO")) continue;

            Matcher matcherNCM = patternNCM.matcher(linha);

            if (matcherNCM.find()) {
                Produto prod = new Produto();
                prod.ncm = matcherNCM.group(1); 
                int inicioNCM = matcherNCM.start();
                int fimNCM = matcherNCM.end();
                
                String ladoEsquerdo = linha.substring(0, inicioNCM).trim();
                String ladoDireito = linha.substring(fimNCM).trim();

                int ultimoEspaco = ladoEsquerdo.lastIndexOf(" ");
                if (ultimoEspaco != -1) {
                    prod.codigo = ladoEsquerdo.substring(ultimoEspaco + 1);
                    String restoDesc = ladoEsquerdo.substring(0, ultimoEspaco);
                    if (!restoDesc.isEmpty()) {
                        if (descricaoBuffer.length() > 0) descricaoBuffer.append(" ");
                        descricaoBuffer.append(restoDesc);
                    }
                } else {
                    prod.codigo = ladoEsquerdo;
                }

                // --- LIMPEZA DO CÓDIGO (0,00) ---
                if (prod.codigo != null) {
                    prod.codigo = prod.codigo.replace("0,00", "").replace("0.00", "").trim();
                }

                String[] tokens = ladoDireito.split(" ");
                int indexCFOP = -1;
                for (int i = 0; i < tokens.length; i++) {
                    if (tokens[i].matches("\\d{4}")) { indexCFOP = i; break; }
                }
                if (indexCFOP != -1) {
                    try {
                        prod.cfop = tokens[indexCFOP];
                        if (indexCFOP + 1 < tokens.length) prod.unidade = tokens[indexCFOP + 1];
                        if (indexCFOP + 2 < tokens.length) prod.quantidade = parseDouble(tokens[indexCFOP + 2]);
                        if (indexCFOP + 3 < tokens.length) prod.valorUnitario = parseDouble(tokens[indexCFOP + 3]);
                        if (indexCFOP + 4 < tokens.length) prod.valorTotal = parseDouble(tokens[indexCFOP + 4]);
                    } catch (Exception e) {}
                }

                String descFinal = descricaoBuffer.toString().trim();
                prod.descricao = descFinal.isEmpty() ? "Descrição não detectada" : descFinal;

                if (prod.valorTotal == null || prod.valorTotal == 0.0) {
                    Matcher mVal = patternValoresOcultos.matcher(prod.descricao);
                    String qtdEncontrada = null;
                    String unitEncontrada = null;
                    String totalEncontrado = null;
                    int fimDaDescricaoReal = -1;
                    while (mVal.find()) {
                        qtdEncontrada = mVal.group(1);
                        unitEncontrada = mVal.group(2);
                        totalEncontrado = mVal.group(3);
                        fimDaDescricaoReal = mVal.start();
                    }
                    if (totalEncontrado != null) {
                        prod.quantidade = parseDouble(qtdEncontrada);
                        prod.valorUnitario = parseDouble(unitEncontrada);
                        prod.valorTotal = parseDouble(totalEncontrado);
                        prod.descricao = prod.descricao.substring(0, fimDaDescricaoReal).trim();
                    }
                }
                nf.produtos.add(prod);
                descricaoBuffer.setLength(0);
            } else {
                if (descricaoBuffer.length() > 0) descricaoBuffer.append(" ");
                descricaoBuffer.append(linha);
            }
        }
    }

    private static String find(String texto, String regex) {
        Pattern p = Pattern.compile(regex, Pattern.CASE_INSENSITIVE);
        Matcher m = p.matcher(texto);
        if (m.find()) return m.group(1).trim();
        return null;
    }

    private static Double parseDouble(String v) {
        if (v == null) return null;
        try {
            return Double.parseDouble(v.replace(".", "").replace(",", "."));
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
