package iscot.client;

import java.awt.BorderLayout;
import java.io.IOException;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

import iscot.client.gui.SensorControl;
import iscot.enums.Areas;
import iscot.events.LightSensorEvent;

public class LightSensor {

    public static void main(String[] args) {
        ClientArguments config = ClientArguments.parse(args, "iscot.client.LightSensor");
        if (config == null) {
            return;
        }

        ServerConnection connection;
        try {
            connection = ServerConnection.connect(config);
        } catch (IOException | ClassNotFoundException e) {
            System.err.println("[LightSensor] Falha na ligacao inicial: " + e.getMessage());
            return;
        }

        SwingUtilities.invokeLater(() -> abrir(config.area(), connection));
    }

    private static void abrir(Areas area, ServerConnection connection) {
        JFrame janela = new JFrame("Luz em " + area + " [" + connection.getDeviceId() + "]");
        janela.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);

        JPanel painel = new JPanel();
        painel.setLayout(new BorderLayout());

        SensorControl sensorControl = new SensorControl("", "Luminosidade - " + area, "%",
                0, 100, 1, 50,
                valor -> connection.sendAsync(new LightSensorEvent(
                        connection.getDeviceId(), area, (float) valor)));

        painel.add(sensorControl, BorderLayout.CENTER);
        janela.setContentPane(painel);
        janela.setLocation(600, 400);
        janela.pack();
        janela.setVisible(true);
    }
}
