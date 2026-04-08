package com.example.excel;

import java.io.FileOutputStream;
import java.io.IOException;
import java.util.List;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import com.example.model.NotaFiscal;
import com.example.model.Produto;

public class ExcelExporter {

    public static void exportLista(List<NotaFiscal> listaNotas, String filePath) {
        try (Workbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet("Relatório Detalhado");

            // Estilo do Cabeçalho (Negrito)
            CellStyle headerStyle = workbook.createCellStyle();
            Font headerFont = workbook.createFont();
            headerFont.setBold(true);
            headerStyle.setFont(headerFont);

            // --- 1. DEFINIÇÃO DAS COLUNAS ---
            String[] colunas = {
                // Dados da Nota
                "Número", 
                "Série", 
                "Natureza Op.", 
                "Chave de Acesso", 
                "Data Emissão", 
                
                // Emitente
                "Emitente", 
                
                // Destinatário Completo
                "Destinatário (Nome/Razão)", 
                "Endereço",
                "Bairro",
                "CEP",
                "Município", 
                "UF", 
                "Fone",
                "Inscr. Estadual",

                // Totais
                "Total Nota",
                
                // Dados do Produto
                "Cód. Prod", 
                "Descrição", 
                "NCM", 
                "CFOP", 
                "Unid", 
                "Qtd", 
                "Vlr. Unit", 
                "Vlr. Total"
            };

            // Cria o Cabeçalho
            Row headerRow = sheet.createRow(0);
            for (int i = 0; i < colunas.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(colunas[i]);
                cell.setCellStyle(headerStyle);
            }

            int rowNum = 1;

            // Preenche as linhas
            for (NotaFiscal nf : listaNotas) {
                if (nf.produtos.isEmpty()) {
                    // Caso não tenha produtos lidos, cria uma linha apenas com os dados da nota
                    Row row = sheet.createRow(rowNum++);
                    preencherLinha(row, nf, null);
                } else {
                    // Cria uma linha para cada produto, repetindo os dados da nota
                    for (Produto p : nf.produtos) {
                        Row row = sheet.createRow(rowNum++);
                        preencherLinha(row, nf, p);
                    }
                }
            }

            // Ajusta a largura das colunas automaticamente
            for (int i = 0; i < colunas.length; i++) {
                sheet.autoSizeColumn(i);
            }

            // Grava o arquivo
            try (FileOutputStream fileOut = new FileOutputStream(filePath)) {
                workbook.write(fileOut);
            }

        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    // --- 2. MÉTODO DE PREENCHIMENTO AUTOMÁTICO ---
    private static void preencherLinha(Row row, NotaFiscal nf, Produto p) {
        int col = 0; // Contador para garantir que a ordem bata com o cabeçalho acima

        // Dados da Nota
        createCell(row, col++, nf.numero);
        createCell(row, col++, nf.serie);
        createCell(row, col++, nf.naturezaOperacao);
        createCell(row, col++, nf.chaveAcesso);
        createCell(row, col++, nf.dataEmissao);
        
        // Emitente
        createCell(row, col++, nf.emitenteNome);
        
        // Destinatário (Todos os campos novos aqui)
        createCell(row, col++, nf.destinatarioNome);
        createCell(row, col++, nf.destinatarioEndereco);
        createCell(row, col++, nf.destinatarioBairro);
        createCell(row, col++, nf.destinatarioCep);
        createCell(row, col++, nf.destinatarioMunicipio);
        createCell(row, col++, nf.destinatarioUf);
        createCell(row, col++, nf.destinatarioFone);
        createCell(row, col++, nf.destinatarioInscricaoEstadual);

        // Totais
        createCellDouble(row, col++, nf.totalNota);

        // Dados do Produto
        if (p != null) {
            createCell(row, col++, p.codigo);
            createCell(row, col++, p.descricao);
            createCell(row, col++, p.ncm);
            createCell(row, col++, p.cfop);
            createCell(row, col++, p.unidade);
            createCellDouble(row, col++, p.quantidade);
            createCellDouble(row, col++, p.valorUnitario);
            createCellDouble(row, col++, p.valorTotal);
        }
    }

    // Métodos auxiliares para evitar NullPointerException
    private static void createCell(Row row, int column, String value) {
        Cell cell = row.createCell(column);
        cell.setCellValue(value != null ? value : "");
    }

    private static void createCellDouble(Row row, int column, Double value) {
        Cell cell = row.createCell(column);
        cell.setCellValue(value != null ? value : 0.0);
    }
}
