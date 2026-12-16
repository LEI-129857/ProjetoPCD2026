package iscot.client;

import java.io.IOException;
import javax.swing.JLabel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;

import iscot.client.gui.ACIcon;
import iscot.enums.AirConditioningMode;
import iscot.enums.Areas;
import iscot.enums.Type;
import iscot.events.AreaTemperatureOrderEvent;
import iscot.events.Event;

public class AirConditioner {

    /**
     * @param args IP PORT Area Tipo
     */
    public static void main(String[] args) {
        ClientArguments config = ClientArguments.parse(args, "iscot.client.AirConditioner");
        if (config == null) {
            return;
        }
        if (config.type() != Type.ACTUATOR) {
            System.err.println("[AirConditioner] Tipo de dispositivo invalido: esperado ACTUATOR, recebido " + config.type());
            return;
        }

        ServerConnection connection;
        try {
            connection = ServerConnection.connect(config);
        } catch (IOException | ClassNotFoundException e) {
            System.err.println("[AirConditioner] Falha na ligacao inicial: " + e.getMessage());
            return;
        }

        abrir(config.area(), connection);
    }

    public static void abrir(Areas area, ServerConnection connection) {
        SwingUtilities.invokeLater(() -> criarJanela(area, connection));
    }

    private static void criarJanela(Areas area, ServerConnection connection) {
        ACIcon arCondicionado = new ACIcon();
        JLabel estado = new JLabel("Desligado", SwingConstants.CENTER);
        Actuadores.Historico historico = new Actuadores.Historico();

        JanelaDispositivo.abrir("Ar condicionado - " + area + " [" + connection.getDeviceId() + "]",
                Actuadores.painel("Ar condicionado", arCondicionado, estado, historico), 620, 420);

        connection.startReceiving((Event event) -> {
            if (event instanceof AreaTemperatureOrderEvent ordem && ordem.getArea() == area) {
                AirConditioningMode novoModo = ordem.getMode();
                SwingUtilities.invokeLater(() -> {
                    boolean estavaDesligado = "Desligado".equals(estado.getText());
                    arCondicionado.setModo(novoModo);
                    estado.setText(novoModo.name());
                    if (estavaDesligado && novoModo != AirConditioningMode.Desligado) {
                        historico.limpar();
                    }
                    String acao = switch (novoModo) {
                        case Desligado -> "Ar condicionado desligado";
                        case Frio -> "Ar condicionado frio";
                        case Aquecimento -> "Ar condicionado aquecimento";
                        case Ventilação -> "Ar condicionado ventilação";
                    };
                    historico.registar(acao);
                });
                System.out.println("[AirConditioner] Ordem recebida em " + area + ": modo=" + novoModo);
            }
        });
    }
}
