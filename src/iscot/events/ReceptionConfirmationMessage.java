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
    private final String deviceId;
    private final String status;

    public ReceptionConfirmationMessage(String deviceId, String status) {
        if (!OK.equals(status) && !NOK.equals(status)) {
            throw new IllegalArgumentException("Estado invalido: " + status);
        }
        this.deviceId = deviceId;
        this.status = status;
    }

    public String getEvent() {
        return event;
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
                + ", deviceId=" + deviceId
                + ", status=" + status + "}";
    }
}
