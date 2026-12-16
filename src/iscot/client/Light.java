package iscot.client;

import java.io.IOException;
import javax.swing.JLabel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;

import iscot.client.gui.LightIcon;
import iscot.enums.Areas;
import iscot.enums.Type;
import iscot.events.AreaLightingOrderEvent;
import iscot.events.Event;

public class Light {

    /**
     * @param args IP PORT Area Tipo
     */
    public static void main(String[] args) {
        ClientArguments config = ClientArguments.parse(args, "iscot.client.Light");
        if (config == null) {
            return;
        }
        if (config.type() != Type.ACTUATOR) {
            System.err.println("[Light] Tipo de dispositivo invalido: esperado ACTUATOR, recebido " + config.type());
            return;
        }

        ServerConnection connection;
        try {
            connection = ServerConnection.connect(config);
        } catch (IOException | ClassNotFoundException e) {
            System.err.println("[Light] Falha na ligacao inicial: " + e.getMessage());
            return;
        }

        abrir(config.area(), connection);
    }

    public static void abrir(Areas area, ServerConnection connection) {
        SwingUtilities.invokeLater(() -> criarJanela(area, connection));
    }

    private static void criarJanela(Areas area, ServerConnection connection) {
        LightIcon luz = new LightIcon();
        JLabel estado = new JLabel("Desligada", SwingConstants.CENTER);
        Actuadores.Historico historico = new Actuadores.Historico();

        JanelaDispositivo.abrir("Luz - " + area + " [" + connection.getDeviceId() + "]",
                Actuadores.painel("Luz", luz, estado, historico), 850, 200);

        connection.startReceiving((Event event) -> {
            if (event instanceof AreaLightingOrderEvent ordem && ordem.getArea() == area) {
                boolean ligada = ordem.isActionOn();
                SwingUtilities.invokeLater(() -> {
                    luz.setLigada(ligada);
                    estado.setText(ligada ? "Ligada" : "Desligada");
                    if (ligada) {
                        historico.limpar();
                    }
                    historico.registar("Luz " + (ligada ? "ligada" : "desligada"));
                });
                System.out.println("[Light] Ordem recebida em " + area + ": ligada=" + ligada);
            }
        });
    }
}
