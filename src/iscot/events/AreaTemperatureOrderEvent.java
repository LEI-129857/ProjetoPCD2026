package iscot.events;

import java.io.Serial;

import iscot.enums.AirConditioningMode;
import iscot.enums.Areas;

public class AreaTemperatureOrderEvent extends HighLevelOrderEvent {
    @Serial
    private static final long serialVersionUID = 1L;

    private final AirConditioningMode mode;

    public AreaTemperatureOrderEvent(String deviceId, Areas area, AirConditioningMode mode) {
        super(deviceId, area, true);
        this.mode = mode;
    }

    public AirConditioningMode getMode() {
        return mode;
    }
}