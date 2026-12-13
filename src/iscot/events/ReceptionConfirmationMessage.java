package iscot.events;

import java.io.Serial;
import java.io.Serializable;

/**
 * Confirmation sent by an actuator after it processes a high level order.
 */
public class ReceptionConfirmationMessage implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    public static final String EVENTO = "evento-recebido";
    public static final String OK = "OK";
    public static final String NOK = "NOK";

    private final String event = EVENTO;
    private final long eventId;
    private final String deviceId;
    private final String status;

    public ReceptionConfirmationMessage(long eventId, String deviceId, String status) {
        if (!OK.equals(status) && !NOK.equals(status)) {
            throw new IllegalArgumentException("Estado invalido: " + status);
        }
        this.eventId = eventId;
        this.deviceId = deviceId;
        this.status = status;
    }

    /**
     * Confirmation without correlation identifier. Kept for compatibility with
     * callers that only need the message shape; the TopicQueue only accepts
     * confirmations whose eventId matches the event currently being delivered.
     */
    public ReceptionConfirmationMessage(String deviceId, String status) {
        this(0L, deviceId, status);
    }

    public String getEvent() {
        return event;
    }

    public long getEventId() {
        return eventId;
    }

    public String getDeviceId() {
        return deviceId;
    }

    public String getStatus() {
        return status;
    }

    @Override
    public String toString() {
        return "ReceptionConfirmationMessage{event=" + event
                + ", eventId=" + eventId
                + ", deviceId=" + deviceId
                + ", status=" + status + "}";
    }
}
