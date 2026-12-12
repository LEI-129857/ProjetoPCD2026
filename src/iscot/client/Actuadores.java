package iscot.client;

import iscot.client.gui.ACIcon;
import iscot.client.gui.IrrigationIcon;
import iscot.client.gui.LightIcon;
import iscot.client.gui.VentilatorIcon;
import iscot.enums.Areas;
import iscot.events.AreaIrrigationOrderEvent;
import iscot.events.AreaLightingOrderEvent;
import iscot.events.AreaTemperatureOrderEvent;
import iscot.events.AreaVentilationOrderEvent;
import iscot.events.Event;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;

/**
 * Window with the four actuators of an area. Orders received from the server
 * update the matching icon.
 */
public final class Actuadores {

    private Actuadores() {
    }

    public static void abrir(Areas area, ServerConnection connection) {
        SwingUtilities.invokeLater(() -> criarJanela(area, connection));
    }

    private static void criarJanela(Areas area, ServerConnection connection) {
        JFrame janela = new JFrame("Atuadores em " + area + " [" + connection.getDeviceId() + "]");
        janela.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        VentilatorIcon ventilador = new VentilatorIcon();
        LightIcon luz = new LightIcon();
        ACIcon arCondicionado = new ACIcon();
        IrrigationIcon rega = new IrrigationIcon();

        JPanel grade = new JPanel(new GridLayout(2, 2, 12, 12));
        grade.add(painel("Ventilador", ventilador));
        grade.add(painel("Luz", luz));
        grade.add(painel("Ar condicionado", arCondicionado));
        grade.add(painel("Rega", rega));

        janela.setContentPane(grade);
        janela.setLocation(900, 300);
        janela.pack();
        janela.setVisible(true);

        connection.startReceiving(evento -> atualizar(area, evento,
                ventilador, luz, arCondicionado, rega));
    }

    private static JPanel painel(String titulo, JComponent icone) {
        JLabel etiqueta = new JLabel(titulo, SwingConstants.CENTER);
        JPanel painel = new JPanel(new BorderLayout(4, 4));
        painel.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));
        painel.add(etiqueta, BorderLayout.NORTH);
        painel.add(icone, BorderLayout.CENTER);
        return painel;
    }

    private static void atualizar(Areas area, Event evento, VentilatorIcon ventilador,
                                  LightIcon luz, ACIcon arCondicionado, IrrigationIcon rega) {
        if (evento.getArea() != area) {
            return;
        }

        if (evento instanceof AreaVentilationOrderEvent ordem) {
            ventilador.setLigado(ordem.isActionOn());
        } else if (evento instanceof AreaLightingOrderEvent ordem) {
            luz.setLigada(ordem.isActionOn());
        } else if (evento instanceof AreaIrrigationOrderEvent ordem) {
            rega.setAtiva(ordem.isActionOn());
        } else if (evento instanceof AreaTemperatureOrderEvent ordem) {
            arCondicionado.setModo(ordem.getMode());
        } else {
            return;
        }

        System.out.println("[Atuadores] Ordem aplicada em " + area + ": "
                + evento.getClass().getSimpleName());
    }
}
