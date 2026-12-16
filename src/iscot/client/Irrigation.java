package iscot.client;

import java.io.IOException;
import javax.swing.JLabel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;

import iscot.client.gui.IrrigationIcon;
import iscot.enums.Areas;
import iscot.enums.Type;
import iscot.events.AreaIrrigationOrderEvent;
import iscot.events.Event;

public class Irrigation {

    /**
     * @param args IP PORT Area Tipo
     */
    public static void main(String[] args) {
        ClientArguments config = ClientArguments.parse(args, "iscot.client.Irrigation");
        if (config == null) {
            return;
        }
        if (config.type() != Type.ACTUATOR) {
            System.err.println("[Irrigation] Tipo de dispositivo invalido: esperado ACTUATOR, recebido " + config.type());
            return;
        }

        ServerConnection connection;
        try {
            connection = ServerConnection.connect(config);
        } catch (IOException | ClassNotFoundException e) {
            System.err.println("[Irrigation] Falha na ligacao inicial: " + e.getMessage());
            return;
        }

        abrir(config.area(), connection);
    }

    public static void abrir(Areas area, ServerConnection connection) {
        SwingUtilities.invokeLater(() -> criarJanela(area, connection));
    }

    private static void criarJanela(Areas area, ServerConnection connection) {
        IrrigationIcon rega = new IrrigationIcon();
        JLabel estado = new JLabel("Desligada", SwingConstants.CENTER);
        Actuadores.Historico historico = new Actuadores.Historico();

        JanelaDispositivo.abrir("Rega - " + area + " [" + connection.getDeviceId() + "]",
                Actuadores.painel("Rega", rega, estado, historico), 850, 420);

        connection.startReceiving((Event event) -> {
            if (event instanceof AreaIrrigationOrderEvent ordem && ordem.getArea() == area) {
                boolean ativa = ordem.isActionOn();
                SwingUtilities.invokeLater(() -> {
                    rega.setAtiva(ativa);
                    estado.setText(ativa ? "Ligada" : "Desligada");
                    if (ativa) {
                        historico.limpar();
                    }
                    historico.registar("Rega " + (ativa ? "ligada" : "desligada"));
                });
                System.out.println("[Irrigation] Ordem recebida em " + area + ": ativa=" + ativa);
            }
        });
    }
}
