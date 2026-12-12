package iscot.events;

import java.io.Serial;
import iscot.enums.Areas;

public class SensorEvent extends Event{
    @Serial
    private static final long serialVersionUID = 1L;

    private float value;
    public SensorEvent(String deviceId, Areas area, float value) {

        super(deviceId, area);
        this.value = value;
    }

    public float getValue() {
        return value;
    }
}
