package com.example;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.border.EmptyBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;

import com.example.excel.ExcelExporter;
import com.example.model.NotaFiscal;
import com.example.model.Produto;
import com.example.parser.NotaFiscalParser;
import com.example.pdf.PdfReader;

public class NotaFiscalApp extends JFrame {

    private final JTable tabela;
    private final DefaultTableModel tableModel;
    private final List<NotaFiscal> notasLidas = new ArrayList<>();
    private final JLabel lblStatus;
    private final JProgressBar progressBar;
    private final JButton btnExportar;

    // Cores do Tema
    private final Color COLOR_PRIMARY = new Color(0, 120, 215);
    private final Color COLOR_SUCCESS = new Color(40, 167, 69);
    private final Color COLOR_DANGER  = new Color(220, 53, 69);
    private final Color COLOR_BG      = new Color(245, 245, 245);
    private final Font  FONT_MAIN     = new Font("Segoe UI", Font.PLAIN, 13);
    private final Font  FONT_HEADER   = new Font("Segoe UI", Font.BOLD, 13);

    public NotaFiscalApp() {
        setTitle("Extrator de Dados - Notas Fiscais");
        setSize(1400, 800);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());
        getContentPane().setBackground(COLOR_BG);

        // --- 1. CABEÇALHO ---
        JPanel panelTopo = new JPanel(new BorderLayout());
        panelTopo.setBackground(Color.WHITE);
        panelTopo.setBorder(new EmptyBorder(15, 20, 15, 20));

        JLabel lblTitulo = new JLabel("Gerenciador de Notas Fiscais");
        lblTitulo.setFont(new Font("Segoe UI", Font.BOLD, 22));
        lblTitulo.setForeground(new Color(50, 50, 50));
        lblTitulo.setIcon(UIManager.getIcon("FileView.computerIcon"));
        
        panelTopo.add(lblTitulo, BorderLayout.WEST);

        // --- 2. BOTÕES ---
        JPanel panelBotoes = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        panelBotoes.setOpaque(false);

        JButton btnImportar = criarBotao("📂 Selecionar PDFs", COLOR_PRIMARY);
        btnExportar = criarBotao("📊 Exportar Excel", COLOR_SUCCESS);
        btnExportar.setEnabled(false);
        JButton btnLimpar = criarBotao("🗑 Limpar", COLOR_DANGER);

        panelBotoes.add(btnImportar);
        panelBotoes.add(btnExportar);
        panelBotoes.add(btnLimpar);
        
        panelTopo.add(panelBotoes, BorderLayout.EAST);
        add(panelTopo, BorderLayout.NORTH);

        // --- 3. TABELA (ALTERAÇÃO AQUI) ---
        // No array de Colunas (Linha 75 aprox)
    String[] colunas = {
        "Num.", "Emissão", 
        "Emitente", 
        "NOME / RAZÃO SOCIAL", 
        "Bairro", "Endereço", "Cep", // <--- ADICIONADOS AQUI
        "Município", "UF", "Fone", 
        "Cód.", "Descrição do Produto", "NCM", "Qtd", "V. Unit", "V. Total"
    };
        tableModel = new DefaultTableModel(colunas, 0) {
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        };

        tabela = new JTable(tableModel);
        configurarEstiloTabela();

        JScrollPane scrollPane = new JScrollPane(tabela);
        scrollPane.setBorder(new EmptyBorder(10, 20, 10, 20));
        scrollPane.getViewport().setBackground(Color.WHITE);
        
        add(scrollPane, BorderLayout.CENTER);

        // --- 4. RODAPÉ ---
        JPanel panelRodape = new JPanel(new BorderLayout());
        panelRodape.setBorder(new EmptyBorder(10, 20, 10, 20));
        panelRodape.setBackground(COLOR_BG);

        lblStatus = new JLabel("Pronto para iniciar.");
        lblStatus.setFont(new Font("Segoe UI", Font.ITALIC, 12));
        
        progressBar = new JProgressBar();
        progressBar.setStringPainted(true);
        progressBar.setVisible(false);

        panelRodape.add(lblStatus, BorderLayout.WEST);
        panelRodape.add(progressBar, BorderLayout.EAST);
        
        add(panelRodape, BorderLayout.SOUTH);

        // --- AÇÕES ---
        btnImportar.addActionListener(e -> {
            JFileChooser fileChooser = new JFileChooser();
            fileChooser.setDialogTitle("Selecione os arquivos PDF");
            fileChooser.setMultiSelectionEnabled(true);
            fileChooser.setFileFilter(new FileNameExtensionFilter("Arquivos PDF", "pdf"));
            
            int retorno = fileChooser.showOpenDialog(this);
            if (retorno == JFileChooser.APPROVE_OPTION) {
                processarArquivos(fileChooser.getSelectedFiles());
            }
        });

        btnExportar.addActionListener(e -> exportarParaExcel());

        btnLimpar.addActionListener(e -> {
            notasLidas.clear();
            tableModel.setRowCount(0);
            lblStatus.setText("Lista limpa.");
            btnExportar.setEnabled(false);
            progressBar.setValue(0);
            progressBar.setVisible(false);
        });
    }

    private void processarArquivos(File[] arquivos) {
        lblStatus.setText("Lendo " + arquivos.length + " arquivos...");
        lblStatus.setForeground(Color.BLUE);
        btnExportar.setEnabled(false);
        progressBar.setVisible(true);
        progressBar.setMinimum(0);
        progressBar.setMaximum(arquivos.length);
        progressBar.setValue(0);

        new Thread(() -> {
            int sucesso = 0;
            int erro = 0;
            int progresso = 0;

            for (File arquivo : arquivos) {
                try {
                    String texto = PdfReader.read(arquivo.getAbsolutePath());
                    List<NotaFiscal> listaNfsDoArquivo = NotaFiscalParser.parse(texto);
                    
                    if (listaNfsDoArquivo.isEmpty()) System.err.println("Nenhuma nota: " + arquivo.getName());

                    for (NotaFiscal nf : listaNfsDoArquivo) {
                        notasLidas.add(nf);
                        SwingUtilities.invokeLater(() -> adicionarNotaNaTabela(nf));
                        sucesso++;
                    }
                } catch (Exception e) {
                    erro++;
                }
                progresso++;
                final int p = progresso;
                SwingUtilities.invokeLater(() -> progressBar.setValue(p));
            }
            
            final int s = sucesso;
            final int er = erro;
            SwingUtilities.invokeLater(() -> {
                String msg = String.format("Concluído: %d notas lidas. (%d erros)", s, er);
                lblStatus.setText(msg);
                lblStatus.setForeground(er > 0 ? new Color(200, 0, 0) : new Color(0, 100, 0));
                if (!notasLidas.isEmpty()) btnExportar.setEnabled(true);
                progressBar.setString("Finalizado");
            });
        }).start();
    }

  // No método adicionarNotaNaTabela (Linha ~190)
private void adicionarNotaNaTabela(NotaFiscal nf) {
    String mun = nf.destinatarioMunicipio != null ? nf.destinatarioMunicipio : "";
    String uf = nf.destinatarioUf != null ? nf.destinatarioUf : "";
    String fone = nf.destinatarioFone != null ? nf.destinatarioFone : "";
    
    // Novas Variáveis
    String end = nf.destinatarioEndereco != null ? nf.destinatarioEndereco : "";
    String bai = nf.destinatarioBairro != null ? nf.destinatarioBairro : "";
    String cep = nf.destinatarioCep != null ? nf.destinatarioCep : "";

    if (nf.produtos.isEmpty()) {
        tableModel.addRow(new Object[]{
            nf.numero, nf.dataEmissao, 
            nf.emitenteNome, nf.destinatarioNome, 
            end, bai, cep, // <--- ADICIONAR AQUI
            mun, uf, fone,
            "SEM ITENS", "", "", "", "", formatMoney(nf.totalNota)
        });
    } else {
        for (Produto p : nf.produtos) {
            tableModel.addRow(new Object[]{
                nf.numero, nf.dataEmissao,
                nf.emitenteNome, nf.destinatarioNome,
                end, bai, cep, // <--- ADICIONAR AQUI
                mun, uf, fone,
                p.codigo, p.descricao, p.ncm,
                formatMoney(p.quantidade), formatMoney(p.valorUnitario), formatMoney(p.valorTotal)
            });
        }
    }
}

    private void exportarParaExcel() {
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setDialogTitle("Salvar Relatório Excel");
        fileChooser.setSelectedFile(new File("Relatorio_Notas.xlsx"));
        fileChooser.setFileFilter(new FileNameExtensionFilter("Planilha Excel", "xlsx"));

        int userSelection = fileChooser.showSaveDialog(this);
        if (userSelection == JFileChooser.APPROVE_OPTION) {
            File fileToSave = fileChooser.getSelectedFile();
            String path = fileToSave.getAbsolutePath();
            if (!path.endsWith(".xlsx")) path += ".xlsx";
            try {
                ExcelExporter.exportLista(notasLidas, path);
                JOptionPane.showMessageDialog(this, "Arquivo salvo com sucesso!");
                try { Runtime.getRuntime().exec("explorer.exe /select," + path); } catch(Exception ignored){}
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Erro: " + ex.getMessage());
            }
        }
    }

    private JButton criarBotao(String texto, Color corFundo) {
        JButton btn = new JButton(texto);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btn.setBackground(corFundo);
        btn.setForeground(Color.WHITE);
        btn.setFocusPainted(false);
        btn.setBorder(BorderFactory.createEmptyBorder(10, 20, 10, 20));
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btn.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseEntered(java.awt.event.MouseEvent evt) { btn.setBackground(corFundo.darker()); }
            public void mouseExited(java.awt.event.MouseEvent evt) { btn.setBackground(corFundo); }
        });
        return btn;
    }

    private void configurarEstiloTabela() {
        tabela.setRowHeight(28);
        tabela.setFont(FONT_MAIN);
        tabela.setShowVerticalLines(false);
        tabela.setGridColor(new Color(230, 230, 230));
        tabela.setSelectionBackground(new Color(232, 242, 254));
        tabela.setSelectionForeground(Color.BLACK);
        
        tabela.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);

        JTableHeader header = tabela.getTableHeader();
        header.setFont(FONT_HEADER);
        header.setBackground(Color.WHITE);
        header.setForeground(Color.DARK_GRAY);
        header.setPreferredSize(new Dimension(0, 35));

        // Ajuste manual de largura das colunas
        tabela.getColumnModel().getColumn(0).setPreferredWidth(70);  // Num
        tabela.getColumnModel().getColumn(1).setPreferredWidth(90);  // Emissão
        tabela.getColumnModel().getColumn(2).setPreferredWidth(150); // Emitente
        tabela.getColumnModel().getColumn(3).setPreferredWidth(200); // NOME / RAZÃO SOCIAL (Aumentei um pouco)
        tabela.getColumnModel().getColumn(4).setPreferredWidth(100); // Município
        tabela.getColumnModel().getColumn(5).setPreferredWidth(40);  // UF
        tabela.getColumnModel().getColumn(6).setPreferredWidth(100); // Fone
        tabela.getColumnModel().getColumn(7).setPreferredWidth(100); // IE
        tabela.getColumnModel().getColumn(8).setPreferredWidth(80);  // Cod
        tabela.getColumnModel().getColumn(9).setPreferredWidth(300); // Descrição
        tabela.getColumnModel().getColumn(10).setPreferredWidth(80); // NCM
        tabela.getColumnModel().getColumn(4).setPreferredWidth(200); // Endereço
        tabela.getColumnModel().getColumn(5).setPreferredWidth(120); // Bairro
        tabela.getColumnModel().getColumn(6).setPreferredWidth(80);    
        DefaultTableCellRenderer centerRenderer = new DefaultTableCellRenderer();
        centerRenderer.setHorizontalAlignment(JLabel.CENTER);
        
        int[] colunasCentralizadas = {0, 1, 5, 8, 10};
        for (int i : colunasCentralizadas) {
            tabela.getColumnModel().getColumn(i).setCellRenderer(centerRenderer);
        }
        
        tabela.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
                Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                if (!isSelected) {
                    c.setBackground(row % 2 == 0 ? Color.WHITE : new Color(248, 248, 248));
                }
                return c;
            }
        });
    }

    private String formatMoney(Double val) {
        if (val == null) return "";
        return String.format("R$ %.2f", val);
    }

    public static void main(String[] args) {
        try {
            for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (Exception e) {
            try { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()); } catch (Exception ex) {}
        }
        SwingUtilities.invokeLater(() -> new NotaFiscalApp().setVisible(true));
    }
}
