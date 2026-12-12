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
import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;

/**
 * One window per actuator of an area. Orders received from the server update
 * the matching icon and the state label.
 */
public final class Actuadores {

    private Actuadores() {
    }

    public static void abrir(Areas area, ServerConnection connection) {
        SwingUtilities.invokeLater(() -> criarJanelas(area, connection));
    }

    private static void criarJanelas(Areas area, ServerConnection connection) {
        String deviceId = connection.getDeviceId();

        VentilatorIcon ventilador = new VentilatorIcon();
        LightIcon luz = new LightIcon();
        ACIcon arCondicionado = new ACIcon();
        IrrigationIcon rega = new IrrigationIcon();

        JLabel estadoVentilador = new JLabel("Desligado", SwingConstants.CENTER);
        JLabel estadoLuz = new JLabel("Desligada", SwingConstants.CENTER);
        JLabel estadoAr = new JLabel("Desligado", SwingConstants.CENTER);
        JLabel estadoRega = new JLabel("Desligada", SwingConstants.CENTER);

        JanelaDispositivo.abrir("Ventilador - " + area + " [" + deviceId + "]",
                painel("Ventilador", ventilador, estadoVentilador), 620, 200);
        JanelaDispositivo.abrir("Luz - " + area + " [" + deviceId + "]",
                painel("Luz", luz, estadoLuz), 850, 200);
        JanelaDispositivo.abrir("Ar condicionado - " + area + " [" + deviceId + "]",
                painel("Ar condicionado", arCondicionado, estadoAr), 620, 420);
        JanelaDispositivo.abrir("Rega - " + area + " [" + deviceId + "]",
                painel("Rega", rega, estadoRega), 850, 420);

        connection.startReceiving(evento -> atualizar(area, evento, ventilador, luz,
                arCondicionado, rega, estadoVentilador, estadoLuz, estadoAr, estadoRega));
    }

    private static JPanel painel(String titulo, JComponent icone, JLabel estado) {
        JLabel etiqueta = new JLabel(titulo, SwingConstants.CENTER);
        JPanel painel = new JPanel(new BorderLayout(4, 4));
        painel.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));
        painel.add(etiqueta, BorderLayout.NORTH);
        painel.add(icone, BorderLayout.CENTER);
        painel.add(estado, BorderLayout.SOUTH);
        return painel;
    }

    private static void atualizar(Areas area, Event evento, VentilatorIcon ventilador,
                                  LightIcon luz, ACIcon arCondicionado, IrrigationIcon rega,
                                  JLabel estadoVentilador, JLabel estadoLuz,
                                  JLabel estadoAr, JLabel estadoRega) {
        if (evento.getArea() != area) {
            return;
        }

        if (evento instanceof AreaVentilationOrderEvent ordem) {
            ventilador.setLigado(ordem.isActionOn());
            estadoVentilador.setText(ordem.isActionOn() ? "Ligado" : "Desligado");
        } else if (evento instanceof AreaLightingOrderEvent ordem) {
            luz.setLigada(ordem.isActionOn());
            estadoLuz.setText(ordem.isActionOn() ? "Ligada" : "Desligada");
        } else if (evento instanceof AreaIrrigationOrderEvent ordem) {
            rega.setAtiva(ordem.isActionOn());
            estadoRega.setText(ordem.isActionOn() ? "Ligada" : "Desligada");
        } else if (evento instanceof AreaTemperatureOrderEvent ordem) {
            arCondicionado.setModo(ordem.getMode());
            estadoAr.setText(ordem.getMode().name());
        } else {
            return;
        }

        System.out.println("[Atuadores] Ordem aplicada em " + area + ": "
                + evento.getClass().getSimpleName());
    }
}
