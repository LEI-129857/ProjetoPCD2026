package iscot.client;

import java.io.IOException;
import javax.swing.JLabel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;

import iscot.client.gui.VentilatorIcon;
import iscot.enums.Areas;
import iscot.enums.Type;
import iscot.events.AreaVentilationOrderEvent;
import iscot.events.Event;

public class Ventilator {

    /**
     * @param args IP PORT Area Tipo
     */
    public static void main(String[] args) {
        ClientArguments config = ClientArguments.parse(args, "iscot.client.Ventilator");
        if (config == null) {
            return;
        }
        if (config.type() != Type.ACTUATOR) {
            System.err.println("[Ventilator] Tipo de dispositivo invalido: esperado ACTUATOR, recebido " + config.type());
            return;
        }

        ServerConnection connection;
        try {
            connection = ServerConnection.connect(config);
        } catch (IOException | ClassNotFoundException e) {
            System.err.println("[Ventilator] Falha na ligacao inicial: " + e.getMessage());
            return;
        }

        abrir(config.area(), connection);
    }

    public static void abrir(Areas area, ServerConnection connection) {
        SwingUtilities.invokeLater(() -> criarJanela(area, connection));
    }

    private static void criarJanela(Areas area, ServerConnection connection) {
        VentilatorIcon ventilador = new VentilatorIcon();
        JLabel estado = new JLabel("Desligado", SwingConstants.CENTER);
        Actuadores.Historico historico = new Actuadores.Historico();

        JanelaDispositivo.abrir("Ventilador - " + area + " [" + connection.getDeviceId() + "]",
                Actuadores.painel("Ventilador", ventilador, estado, historico), 620, 200);

        connection.startReceiving((Event event) -> {
            if (event instanceof AreaVentilationOrderEvent ordem && ordem.getArea() == area) {
                boolean ligada = ordem.isActionOn();
                SwingUtilities.invokeLater(() -> {
                    ventilador.setLigado(ligada);
                    estado.setText(ligada ? "Ligado" : "Desligado");
                    if (ligada) {
                        historico.limpar();
                    }
                    historico.registar("Ventilador " + (ligada ? "ligado" : "desligado"));
                });
                System.out.println("[Ventilator] Ordem recebida em " + area + ": ligado=" + ligada);
            }
        });
    }
}
