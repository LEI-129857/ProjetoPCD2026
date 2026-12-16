package iscot.client;

import java.io.IOException;
import javax.swing.SwingUtilities;

import iscot.client.gui.SensorControl;
import iscot.enums.Areas;
import iscot.enums.Type;
import iscot.events.TemperatureSensorEvent;

public class TemperatureSensor {

    public static void main(String[] args) {
        ClientArguments config = ClientArguments.parse(args, "iscot.client.TemperatureSensor");
        if (config == null) {
            return;
        }
        if (config.type() != Type.SENSOR) {
            System.err.println("[TemperatureSensor] Tipo de dispositivo invalido: esperado SENSOR, recebido " + config.type());
            return;
        }

        ServerConnection connection;
        try {
            connection = ServerConnection.connect(config);
        } catch (IOException | ClassNotFoundException e) {
            System.err.println("[TemperatureSensor] Falha na ligacao inicial: " + e.getMessage());
            return;
        }

        abrir(config.area(), connection);
    }

    public static void abrir(Areas area, ServerConnection connection) {
        SwingUtilities.invokeLater(() -> {
            SensorControl sensorControl = new SensorControl("", "Temperatura - " + area, "ºC",
                    -10, 50, 1, 20,
                    valor -> connection.sendAsync(new TemperatureSensorEvent(
                            connection.getDeviceId(), area, (float) valor)));

            JanelaDispositivo.abrir("Temperatura em " + area + " [" + connection.getDeviceId() + "]",
                    sensorControl, 350, 220);
        });
    }
}
