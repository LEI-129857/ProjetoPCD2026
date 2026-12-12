package iscot.client;

import iscot.enums.AirConditioningMode;
import iscot.events.AreaIrrigationOrderEvent;
import iscot.events.AreaLightingOrderEvent;
import iscot.events.AreaTemperatureOrderEvent;
import iscot.events.AreaVentilationOrderEvent;
import iscot.events.Event;
import iscot.events.GroundMoistureSensorEvent;
import iscot.events.HumiditySensorEvent;
import iscot.events.LightSensorEvent;
import iscot.events.TemperatureSensorEvent;

public class Decider extends Thread {
    private final CorretorMensagens table;
    private final CorretorMensagens saida;
    private final String deviceId;
    private final ServerConnection connection;

    public Decider(CorretorMensagens table, CorretorMensagens saida, String deviceId) {
        this.table = table;
        this.saida = saida;
        this.deviceId = deviceId;
        this.connection = null;
    }

    /**
     * Socket mode (phase 5): receives events from the server and sends
     * high-level orders back through the same connection.
     */
    public Decider(ServerConnection connection) {
        this.table = new CorretorMensagens();
        this.saida = null;
        this.deviceId = connection.getDeviceId();
        this.connection = connection;

        connection.startReceiving(event -> {
            try {
                table.put(event);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });
    }

    @Override
    public void run() {
        try {
            while (true) {
                Object event = this.table.get();

                if (event instanceof TemperatureSensorEvent e) {
                    if (e.getValue() > 30) {
                        enviarOrdem(new AreaTemperatureOrderEvent(deviceId, e.getArea(), AirConditioningMode.Frio));
                        enviarOrdem(new AreaVentilationOrderEvent(deviceId, e.getArea(), true));
                    } else if (e.getValue() < 15) {
                        enviarOrdem(new AreaTemperatureOrderEvent(deviceId, e.getArea(), AirConditioningMode.Aquecimento));
                        enviarOrdem(new AreaVentilationOrderEvent(deviceId, e.getArea(), false));
                    } else {
                        enviarOrdem(new AreaTemperatureOrderEvent(deviceId, e.getArea(), AirConditioningMode.Desligado));
                        enviarOrdem(new AreaVentilationOrderEvent(deviceId, e.getArea(), false));
                    }
                } else if (event instanceof LightSensorEvent e) {
                    enviarOrdem(new AreaLightingOrderEvent(deviceId, e.getArea(), e.getValue() < 30));
                } else if (event instanceof GroundMoistureSensorEvent e) {
                    enviarOrdem(new AreaIrrigationOrderEvent(deviceId, e.getArea(), e.getValue() < 20));
                } else if (event instanceof HumiditySensorEvent e) {
                    if (e.getValue() > 60) {
                        enviarOrdem(new AreaVentilationOrderEvent(deviceId, e.getArea(), true));
                    }
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            System.out.println("Consumidor (Decisor) interrompido.");
        }
    }

    private void enviarOrdem(Event ordem) throws InterruptedException {
        if (connection != null) {
            connection.sendAsync(ordem);
            return;
        }
        saida.put(ordem);
    }
}
