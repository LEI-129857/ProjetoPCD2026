package iscot.server;

import iscot.enums.Areas;
import iscot.enums.Type;
import iscot.events.Event;
import iscot.events.HighLevelOrderEvent;
import iscot.events.ReceptionConfirmationMessage;
import iscot.events.SensorEvent;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class IscoTServer {
    public static final String TOPICO_SENSOR = "Sensor";
    public static final String TOPICO_HIGH_LEVEL = "HighLevel";

    private static final String PREFIXO_ARRANQUE = Long.toString(System.currentTimeMillis(), 36);

    private final int port;
    private int nextDeviceId = 1;
    private long nextEventId = 1;

    private final Map<Areas, List<ClientHandler>> decidersByArea = new HashMap<>();
    private final Map<Areas, List<ClientHandler>> actuatorsByArea = new HashMap<>();
    private final Map<Areas, TopicQueue> filasSensor = new HashMap<>();
    private final Map<Areas, TopicQueue> filasHighLevel = new HashMap<>();

    public IscoTServer(int port) {
        this.port = port;
    }

    public synchronized String generateUniqueDeviceId() {
        return "DEV-" + PREFIXO_ARRANQUE + "-" + (nextDeviceId++);
    }

    public synchronized long generateEventId() {
        return nextEventId++;
    }

    private Map<Areas, List<ClientHandler>> tabelaDoTipo(Type tipo) {
        if (tipo == null) {
            return null;
        }
        return switch (tipo) {
            case DECIDER -> decidersByArea;
            case ACTUATOR -> actuatorsByArea;
            default -> null;
        };
    }

    private String topicoDoTipo(Type tipo) {
        if (tipo == null) {
            return null;
        }
        return switch (tipo) {
            case DECIDER -> TOPICO_SENSOR;
            case ACTUATOR -> TOPICO_HIGH_LEVEL;
            default -> null;
        };
    }

    private String topicoDoEvento(Event evento) {
        if (evento instanceof SensorEvent) {
            return TOPICO_SENSOR;
        }
        if (evento instanceof HighLevelOrderEvent) {
            return TOPICO_HIGH_LEVEL;
        }
        return null;
    }

    private Map<Areas, TopicQueue> filasDoTopico(String topico) {
        return TOPICO_SENSOR.equals(topico) ? filasSensor : filasHighLevel;
    }

    public synchronized void registerClient(Areas area, Type tipo, ClientHandler handler) {
        Map<Areas, List<ClientHandler>> tabela = tabelaDoTipo(tipo);
        if (tabela == null) {
            return;
        }
        tabela.computeIfAbsent(area, k -> new ArrayList<>()).add(handler);
    }

    public synchronized void unregisterClient(Areas area, Type tipo, ClientHandler handler) {
        Map<Areas, List<ClientHandler>> tabela = tabelaDoTipo(tipo);
        if (tabela != null) {
            List<ClientHandler> inscritos = tabela.get(area);
            if (inscritos != null) {
                inscritos.remove(handler);
            }
        }

        String topico = topicoDoTipo(tipo);
        if (topico != null) {
            TopicQueue fila = filasDoTopico(topico).get(area);
            if (fila != null && handler.getDeviceId() != null) {
                fila.sinalizarSaida(handler.getDeviceId());
            }
        }
    }

    public synchronized List<ClientHandler> assinantes(String topico, Areas area) {
        Map<Areas, List<ClientHandler>> tabela =
                TOPICO_SENSOR.equals(topico) ? decidersByArea : actuatorsByArea;
        List<ClientHandler> inscritos = tabela.get(area);
        return inscritos == null ? new ArrayList<>() : new ArrayList<>(inscritos);
    }

    private synchronized TopicQueue fila(String topico, Areas area) {
        return filasDoTopico(topico).computeIfAbsent(area, a -> {
            TopicQueue nova = new TopicQueue(topico, a, this);
            nova.iniciar();
            return nova;
        });
    }

    public void dispatch(ClientHandler origem, Event evento) {
        if (evento == null || evento.getArea() == null) {
            return;
        }

        String topico = topicoDoEvento(evento);
        if (topico == null) {
            System.out.println("[IscoTServer] Evento ignorado (sem topico): "
                    + evento.getClass().getSimpleName());
            return;
        }

        evento.setEventId(generateEventId());
        String origemId = origem == null ? null : origem.getDeviceId();
        fila(topico, evento.getArea()).publicar(evento, origemId);
    }

    public void confirmarRececao(ClientHandler cliente, ReceptionConfirmationMessage confirmacao) {
        if (cliente.getTipo() == null || cliente.getArea() == null) {
            return;
        }

        String topico = topicoDoTipo(cliente.getTipo());
        if (topico == null) {
            return;
        }

        TopicQueue fila;
        synchronized (this) {
            fila = filasDoTopico(topico).get(cliente.getArea());
        }
        if (fila == null) {
            return;
        }

        String deviceId = confirmacao.getDeviceId() == null
                ? cliente.getDeviceId()
                : confirmacao.getDeviceId();

        if (!ReceptionConfirmationMessage.OK.equals(confirmacao.getStatus())) {
            System.out.println("[IscoTServer] Confirmacao " + confirmacao.getStatus()
                    + " de " + deviceId + " para " + topico + "/" + cliente.getArea());
        }

        fila.confirmar(confirmacao.getEventId(), deviceId, confirmacao.getStatus());
    }

    public void start() {
        try (ServerSocket serverSocket = new ServerSocket(port)) {
            System.out.println("[IscoTServer] Servidor a escutar no porto " + port);

            while (true) {
                Socket clientSocket = serverSocket.accept();
                System.out.println("[IscoTServer] Nova ligacao: " + clientSocket.getRemoteSocketAddress());

                ClientHandler handler = new ClientHandler(clientSocket, this);
                handler.start();
            }
        } catch (IOException e) {
            System.err.println("[IscoTServer] Erro no servidor: " + e.getMessage());
        }
    }

    public static void main(String[] args) {
        int port = (args.length > 0) ? Integer.parseInt(args[0]) : 8080;
        new IscoTServer(port).start();
    }
}
