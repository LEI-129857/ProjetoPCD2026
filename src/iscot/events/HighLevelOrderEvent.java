package iscot.events;

import java.io.Serial;

import iscot.enums.Areas;

public class HighLevelOrderEvent extends Event {
    @Serial
    private static final long serialVersionUID = 1L;


    private final boolean actionOn;

    public HighLevelOrderEvent(String deviceId, Areas area, boolean actionOn) {
        super(deviceId, area);
        this.actionOn = actionOn;
    }

    public boolean isActionOn() {
        return actionOn;
    }
}