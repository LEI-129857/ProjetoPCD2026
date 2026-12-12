package iscot.events;

import java.io.Serial;

import iscot.enums.Areas;

public class HumiditySensorEvent extends SensorEvent{
    @Serial
    private static final long serialVersionUID = 1L;

    public HumiditySensorEvent(String deviceId, Areas area, float value) {
        super(deviceId, area, value);
    }
}
