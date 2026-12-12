package iscot.client;

import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import javax.swing.JComponent;
import javax.swing.JFrame;

/**
 * One window per device. The process exits when the last window is closed.
 */
public final class JanelaDispositivo {

    private static int abertas;

    private JanelaDispositivo() {
    }

    public static JFrame abrir(String titulo, JComponent conteudo, int x, int y) {
        JFrame janela = new JFrame(titulo);
        janela.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        janela.setContentPane(conteudo);
        janela.setLocation(x, y);
        janela.pack();

        synchronized (JanelaDispositivo.class) {
            abertas++;
        }
        janela.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent e) {
                boolean ultima;
                synchronized (JanelaDispositivo.class) {
                    ultima = --abertas == 0;
                }
                if (ultima) {
                    System.exit(0);
                }
            }
        });
        janela.setVisible(true);
        return janela;
    }
}
