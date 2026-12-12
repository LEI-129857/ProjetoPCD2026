package iscot.events;

import java.io.Serial;

import iscot.enums.Areas;

public class AreaLightingOrderEvent extends HighLevelOrderEvent {
    @Serial
    private static final long serialVersionUID = 1L;


    public AreaLightingOrderEvent(String deviceId, Areas area, boolean actionOn) {
        super(deviceId, area, actionOn);
    }
}
