package iscot.events;

import java.io.Serial;

import iscot.enums.Areas;

public class GroundMoistureSensorEvent extends SensorEvent{
    @Serial
    private static final long serialVersionUID = 1L;

    public GroundMoistureSensorEvent(String deviceId, Areas area, float value) {
        super(deviceId, area, value);
    }
}
