package iscot.server;

import iscot.enums.Areas;
import iscot.events.Event;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Queue of events for one topic in one area.
 *
 * Only the head of the queue is delivered to the clients subscribed to the
 * topic. The next event is only delivered after every subscribed client has
 * confirmed the consumption, or after the confirmation timeout.
 */
public class TopicQueue implements Runnable {

    public static final int ESPERA_CONFIRMACAO_MS = 3000;

    private record Entrada(Event evento, String origemId) {
    }

    private final String topico;
    private final Areas area;
    private final IscoTServer servidor;
    private final Deque<Entrada> eventos = new ArrayDeque<>();
    private final Thread thread;

    private ModifiedCountdownLatch latchAtual;
    private final Set<String> destinatarios = new HashSet<>();
    private final Set<String> confirmados = new HashSet<>();

    public TopicQueue(String topico, Areas area, IscoTServer servidor) {
        this.topico = topico;
        this.area = area;
        this.servidor = servidor;
        this.thread = new Thread(this, "fila-" + topico + "-" + area.name());
        this.thread.setDaemon(true);
    }

    public String getTopico() {
        return topico;
    }

    public Areas getArea() {
        return area;
    }

    public void iniciar() {
        thread.start();
    }

    public synchronized void publicar(Event evento, String origemId) {
        eventos.addLast(new Entrada(evento, origemId));
        System.out.println("[Fila " + topico + "/" + area + "] Evento em fila: "
                + evento.getClass().getSimpleName() + " (posicao " + eventos.size() + ")");
        notifyAll();
    }

    public synchronized void confirmar(String deviceId) {
        if (latchAtual == null || !destinatarios.contains(deviceId)) {
            return;
        }
        if (!confirmados.add(deviceId)) {
            return;
        }
        System.out.println("[Fila " + topico + "/" + area + "] Confirmacao de " + deviceId);
        latchAtual.countdown();
    }

    /**
     * A client that leaves the system is considered to have consumed the event
     * it was holding, otherwise the queue would wait for it forever.
     */
    public synchronized void sinalizarSaida(String deviceId) {
        if (latchAtual == null || !destinatarios.contains(deviceId)) {
            return;
        }
        if (!confirmados.add(deviceId)) {
            return;
        }
        System.out.println("[Fila " + topico + "/" + area + "] Cliente " + deviceId
                + " saiu; consumo assumido.");
        latchAtual.countdown();
    }

    @Override
    public void run() {
        try {
            while (true) {
                Entrada entrada = proximaEntrada();

                List<ClientHandler> destinos = servidor.assinantes(topico, area);
                destinos.removeIf(destino -> entrada.origemId() != null
                        && entrada.origemId().equals(destino.getDeviceId()));

                if (destinos.isEmpty()) {
                    System.out.println("[Fila " + topico + "/" + area
                            + "] Sem assinantes; evento removido: "
                            + entrada.evento().getClass().getSimpleName());
                    concluir();
                    continue;
                }

                ModifiedCountdownLatch espera = new ModifiedCountdownLatch(destinos.size());
                synchronized (this) {
                    this.latchAtual = espera;
                    destinatarios.clear();
                    confirmados.clear();
                    for (ClientHandler destino : destinos) {
                        if (destino.getDeviceId() != null) {
                            destinatarios.add(destino.getDeviceId());
                        }
                    }
                }

                for (ClientHandler destino : destinos) {
                    destino.sendEvent(entrada.evento());
                }

                espera.await(ESPERA_CONFIRMACAO_MS);

                int pendentes = espera.getCount();
                if (pendentes == 0) {
                    System.out.println("[Fila " + topico + "/" + area
                            + "] Evento consumido por todos os assinantes: "
                            + entrada.evento().getClass().getSimpleName());
                } else {
                    System.out.println("[Fila " + topico + "/" + area
                            + "] Tempo de espera esgotado; " + pendentes
                            + " cliente(s) sem confirmacao: "
                            + entrada.evento().getClass().getSimpleName());
                }

                concluir();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private synchronized Entrada proximaEntrada() throws InterruptedException {
        while (eventos.isEmpty()) {
            wait();
        }
        return eventos.peekFirst();
    }

    private synchronized void concluir() {
        eventos.pollFirst();
        latchAtual = null;
        destinatarios.clear();
        confirmados.clear();
    }
}
