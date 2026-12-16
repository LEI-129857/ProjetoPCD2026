package iscot.client;

import java.io.IOException;
import javax.swing.SwingUtilities;

import iscot.client.gui.SensorControl;
import iscot.enums.Areas;
import iscot.enums.Type;
import iscot.events.GroundMoistureSensorEvent;

public class GroundMoistureSensor {

    public static void main(String[] args) {
        ClientArguments config = ClientArguments.parse(args, "iscot.client.GroundMoistureSensor");
        if (config == null) {
            return;
        }
        if (config.type() != Type.SENSOR) {
            System.err.println("[GroundMoistureSensor] Tipo de dispositivo invalido: esperado SENSOR, recebido " + config.type());
            return;
        }

        ServerConnection connection;
        try {
            connection = ServerConnection.connect(config);
        } catch (IOException | ClassNotFoundException e) {
            System.err.println("[GroundMoistureSensor] Falha na ligacao inicial: " + e.getMessage());
            return;
        }

        abrir(config.area(), connection);
    }

    public static void abrir(Areas area, ServerConnection connection) {
        SwingUtilities.invokeLater(() -> {
            SensorControl sensorControl = new SensorControl("", "Solo - " + area, "%",
                    0, 100, 1, 50,
                    valor -> connection.sendAsync(new GroundMoistureSensorEvent(
                            connection.getDeviceId(), area, (float) valor)));

            JanelaDispositivo.abrir("Solo em " + area + " [" + connection.getDeviceId() + "]",
                    sensorControl, 580, 220);
        });
    }
}
