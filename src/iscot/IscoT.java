package iscot;

import iscot.client.AirConditioner;
import iscot.client.ClientArguments;
import iscot.client.Decider;
import iscot.client.GroundMoistureSensor;
import iscot.client.HumiditySensor;
import iscot.client.Irrigation;
import iscot.client.Light;
import iscot.client.LightSensor;
import iscot.client.ServerConnection;
import iscot.client.TemperatureSensor;
import iscot.client.Ventilator;
import iscot.enums.Areas;
import iscot.enums.Type;

import java.io.IOException;
import java.util.Arrays;
import java.util.Locale;

/**
 * Launches a single independent IscoT client component per process.
 * Each sensor, actuator, or decider establishes its own connection and deviceId.
 */
public final class IscoT {

    private IscoT() {
    }

    public static void main(String[] args) {
        if (args.length < 4 || args.length > 5) {
            imprimirUso("numero de argumentos invalido");
            return;
        }

        ClientArguments config = ClientArguments.parse(Arrays.copyOf(args, 4), "iscot.IscoT");
        if (config == null) {
            return;
        }

        Type tipo = config.type();
        if (tipo != Type.SENSOR && tipo != Type.DECIDER && tipo != Type.ACTUATOR) {
            System.err.println("Tipo de dispositivo nao suportado: " + tipo);
            return;
        }

        String componente = args.length == 5 ? args[4].trim().toLowerCase(Locale.ROOT) : null;
        if (tipo == Type.SENSOR && !isSensorValido(componente)) {
            imprimirUso("para SENSOR indique um componente: Light, Temperature, Humidity ou GroundMoisture");
            return;
        }
        if (tipo == Type.ACTUATOR && !isActuatorValido(componente)) {
            imprimirUso("para ACTUATOR indique um componente: Ventilator, Light, AirConditioner ou Irrigation");
            return;
        }

        ServerConnection connection;
        try {
            connection = ServerConnection.connect(config);
        } catch (IOException | ClassNotFoundException e) {
            System.err.println("[IscoT] Falha na ligacao inicial ao servidor: " + e.getMessage());
            return;
        }

        switch (tipo) {
            case SENSOR -> iniciarSensor(componente, config.area(), connection);
            case DECIDER -> {
                Decider decisor = new Decider(connection);
                decisor.setName("Decisor-" + connection.getDeviceId());
                decisor.start();
                System.out.println("[IscoT] Decisor ligado ao servidor com deviceId=" + connection.getDeviceId());
                try {
                    decisor.join();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
            case ACTUATOR -> iniciarAtuador(componente, config.area(), connection);
            default -> throw new IllegalStateException("Tipo ja validado: " + tipo);
        }
    }

    private static boolean isSensorValido(String componente) {
        if (componente == null) {
            return false;
        }
        return switch (componente) {
            case "light", "luz", "temperature", "temperatura",
                 "humidity", "humidade", "groundmoisture", "solo" -> true;
            default -> false;
        };
    }

    private static boolean isActuatorValido(String componente) {
        if (componente == null) {
            return false;
        }
        return switch (componente) {
            case "ventilator", "ventilador", "light", "luz",
                 "airconditioner", "ac", "arcondicionado", "irrigation", "rega" -> true;
            default -> false;
        };
    }

    private static void iniciarSensor(String componente, Areas area, ServerConnection connection) {
        switch (componente) {
            case "light", "luz" -> LightSensor.abrir(area, connection);
            case "temperature", "temperatura" -> TemperatureSensor.abrir(area, connection);
            case "humidity", "humidade" -> HumiditySensor.abrir(area, connection);
            case "groundmoisture", "solo" -> GroundMoistureSensor.abrir(area, connection);
            default -> throw new IllegalStateException("Sensor ja validado: " + componente);
        }
    }

    private static void iniciarAtuador(String componente, Areas area, ServerConnection connection) {
        switch (componente) {
            case "ventilator", "ventilador" -> Ventilator.abrir(area, connection);
            case "light", "luz" -> Light.abrir(area, connection);
            case "airconditioner", "ac", "arcondicionado" -> AirConditioner.abrir(area, connection);
            case "irrigation", "rega" -> Irrigation.abrir(area, connection);
            default -> throw new IllegalStateException("Atuador ja validado: " + componente);
        }
    }

    private static void imprimirUso(String motivo) {
        System.err.println("Argumentos invalidos (" + motivo + ").");
        System.err.println("Uso:");
        System.err.println("  java iscot.IscoT <IP> <PORT> <Area> DECIDER");
        System.err.println("  java iscot.IscoT <IP> <PORT> <Area> SENSOR <Light|Temperature|Humidity|GroundMoisture>");
        System.err.println("  java iscot.IscoT <IP> <PORT> <Area> ACTUATOR <Ventilator|Light|AirConditioner|Irrigation>");
        System.err.println("Ou execute cada componente diretamente (ex.: java iscot.client.LightSensor <IP> <PORT> <Area> SENSOR).");
    }
}
