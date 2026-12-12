package iscot.events;

import java.io.Serial;

import iscot.enums.Areas;

public class TemperatureSensorEvent extends SensorEvent{
    @Serial
    private static final long serialVersionUID = 1L;

    public TemperatureSensorEvent(String deviceId, Areas area, float value) {
        super(deviceId, area, value);
    }
}
