package iscot.events;

import java.io.Serial;
import java.io.Serializable;
import iscot.enums.Areas;

public abstract class Event implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    private final String deviceId;
    private final Areas area;
    private long eventId;

    public Event(String deviceId, Areas area) {
        this.deviceId = deviceId;
        this.area = area;
    }

    public String getDeviceId() {
        return deviceId;
    }

    public Areas getArea() {
        return area;
    }

    /**
     * Correlation identifier assigned by the server when the event is queued.
     * Clients echo it back in the consumption confirmation so the server can
     * tell which event each confirmation refers to.
     */
    public long getEventId() {
        return eventId;
    }

    public void setEventId(long eventId) {
        this.eventId = eventId;
    }
}