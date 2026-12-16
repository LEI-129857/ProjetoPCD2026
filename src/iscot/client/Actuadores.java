package iscot.client;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingConstants;

/**
 * Shared UI helpers (panel layout and timestamped action history) used by each
 * independent actuator process.
 */
public final class Actuadores {

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("HH:mm:ss");

    private Actuadores() {
    }

    public static final class Historico {
        private final DefaultListModel<String> modelo = new DefaultListModel<>();
        private final JList<String> lista = new JList<>(modelo);
        private final JScrollPane scroll = new JScrollPane(lista);

        public Historico() {
            lista.setVisibleRowCount(6);
            scroll.setPreferredSize(new Dimension(210, 120));
            scroll.setBorder(BorderFactory.createTitledBorder("Histórico"));
        }

        public void limpar() {
            modelo.clear();
        }

        public void registar(String acao) {
            modelo.addElement(acao + " - " + LocalTime.now().format(FORMATTER));
            lista.ensureIndexIsVisible(modelo.size() - 1);
        }

        public JScrollPane componente() {
            return scroll;
        }
    }

    public static JPanel painel(String titulo, JComponent icone, JLabel estado, Historico historico) {
        JLabel etiqueta = new JLabel(titulo, SwingConstants.CENTER);
        JPanel painel = new JPanel(new BorderLayout(4, 4));
        painel.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));
        painel.add(etiqueta, BorderLayout.NORTH);
        painel.add(icone, BorderLayout.CENTER);
        painel.add(estado, BorderLayout.SOUTH);
        painel.add(historico.componente(), BorderLayout.EAST);
        return painel;
    }
}
