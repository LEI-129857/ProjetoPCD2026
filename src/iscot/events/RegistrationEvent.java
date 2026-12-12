package iscot.events;

import java.io.Serial;

import iscot.enums.Areas;
import iscot.enums.Type;

public class RegistrationEvent extends Event {
    @Serial
    private static final long serialVersionUID = 1L;

    private final Type type;

    public RegistrationEvent(String deviceId, Areas area, Type type) {

        super(deviceId, area);
        this.type = type;
    }

    public Type getType() {
        return type;
    }
}
