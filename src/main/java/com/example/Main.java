package com.example;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;

public class Main {

    public static void main(String[] args) {
        // Tenta aplicar o visual padrão do sistema operacional (Windows/Mac/Linux)
        // para a janela não ficar com "cara de Java antigo"
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception e) {
            e.printStackTrace();
        }

        // Inicia a aplicação na Thread de Eventos do Swing (Padrão para interfaces gráficas)
        SwingUtilities.invokeLater(() -> {
            // Cria a instância da tela e a torna visível
            NotaFiscalApp app = new NotaFiscalApp();
            app.setVisible(true);
        });
    }
}
