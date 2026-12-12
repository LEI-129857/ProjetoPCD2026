package iscot.events;

import java.io.Serial;

import iscot.enums.Areas;

public class LightSensorEvent extends SensorEvent{
    @Serial
    private static final long serialVersionUID = 1L;


    public LightSensorEvent(String deviceId, Areas area, float value) {
        super(deviceId, area, value);
    }
}
