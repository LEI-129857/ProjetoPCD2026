package iscot.server;

import iscot.enums.Areas;
import iscot.events.Event;
import iscot.events.ReceptionConfirmationMessage;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Queue of events for one topic in one area.
 *
 * Only the head of the queue is delivered to the clients subscribed to the
 * topic. The next event is only delivered after every subscribed client has
 * confirmed the consumption, or after the confirmation timeout.
 *
 * Confirmations carry the id of the event they refer to, so a late confirmation
 * from a previous event is never counted against the event currently in flight.
 */
public class TopicQueue implements Runnable {

    public static final int ESPERA_CONFIRMACAO_MS = 3000;

    private static final String SAIDA = "SAIDA";

    private record Entrada(Event evento, String origemId) {
    }

    private record Resultado(List<String> pendentes, List<String> nok, List<String> saidas) {
        boolean plenoSucesso() {
            return pendentes.isEmpty() && nok.isEmpty() && saidas.isEmpty();
        }
    }

    private final String topico;
    private final Areas area;
    private final IscoTServer servidor;
    private final Deque<Entrada> eventos = new ArrayDeque<>();
    private final Thread thread;

    private long idEventoAtual = -1;
    private ModifiedCountdownLatch latchAtual;
    private final Set<String> destinatarios = new HashSet<>();
    private final Map<String, String> respostas = new HashMap<>();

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
                + evento.getClass().getSimpleName() + " id=" + evento.getEventId()
                + " (posicao " + eventos.size() + ")");
        notifyAll();
    }

    public synchronized void confirmar(long idEvento, String deviceId, String status) {
        if (latchAtual == null || idEvento != idEventoAtual) {
            System.out.println("[Fila " + topico + "/" + area + "] Confirmacao ignorada: evento "
                    + idEvento + " de " + deviceId
                    + (latchAtual == null
                            ? " (sem evento em curso)"
                            : " (evento atual " + idEventoAtual + ")"));
            return;
        }
        if (!ReceptionConfirmationMessage.OK.equals(status)
                && !ReceptionConfirmationMessage.NOK.equals(status)) {
            System.out.println("[Fila " + topico + "/" + area + "] Confirmacao com estado invalido: "
                    + status + " de " + deviceId);
            return;
        }
        if (!destinatarios.contains(deviceId) || respostas.containsKey(deviceId)) {
            return;
        }
        respostas.put(deviceId, status);
        System.out.println("[Fila " + topico + "/" + area + "] Confirmacao " + status
                + " de " + deviceId + " para evento " + idEvento);
        latchAtual.countdown();
    }

    /**
     * A client that leaves the system is considered to have consumed the event
     * it was holding, otherwise the queue would wait for it forever.
     */
    public synchronized void sinalizarSaida(String deviceId) {
        if (latchAtual == null || !destinatarios.contains(deviceId)
                || respostas.containsKey(deviceId)) {
            return;
        }
        respostas.put(deviceId, SAIDA);
        System.out.println("[Fila " + topico + "/" + area + "] Cliente " + deviceId
                + " saiu; consumo assumido para o evento " + idEventoAtual);
        latchAtual.countdown();
    }

    @Override
    public void run() {
        try {
            while (true) {
                Entrada entrada = proximaEntrada();

                List<ClientHandler> destinos = servidor.assinantes(topico, area);
                destinos.removeIf(destino -> destino.getDeviceId() == null
                        || (entrada.origemId() != null
                                && entrada.origemId().equals(destino.getDeviceId())));

                if (destinos.isEmpty()) {
                    System.out.println("[Fila " + topico + "/" + area
                            + "] Sem assinantes; evento removido: "
                            + entrada.evento().getClass().getSimpleName()
                            + " id=" + entrada.evento().getEventId());
                    concluir();
                    continue;
                }

                long idEvento = entrada.evento().getEventId();
                ModifiedCountdownLatch espera = new ModifiedCountdownLatch(destinos.size());
                synchronized (this) {
                    this.idEventoAtual = idEvento;
                    this.latchAtual = espera;
                    destinatarios.clear();
                    respostas.clear();
                    for (ClientHandler destino : destinos) {
                        destinatarios.add(destino.getDeviceId());
                    }
                }

                for (ClientHandler destino : destinos) {
                    destino.sendEvent(entrada.evento());
                }

                espera.await(ESPERA_CONFIRMACAO_MS);

                Resultado resultado = concluir();
                if (resultado.plenoSucesso()) {
                    System.out.println("[Fila " + topico + "/" + area
                            + "] Pleno sucesso: evento " + idEvento
                            + " consumido e confirmado por todos os assinantes: "
                            + entrada.evento().getClass().getSimpleName());
                } else {
                    System.out.println("[Fila " + topico + "/" + area
                            + "] Evento " + idEvento + " removido sem pleno sucesso: "
                            + entrada.evento().getClass().getSimpleName()
                            + " | pendentes=" + resultado.pendentes()
                            + " | NOK=" + resultado.nok()
                            + " | saidas=" + resultado.saidas());
                }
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

    private synchronized Resultado concluir() {
        List<String> pendentes = new ArrayList<>();
        List<String> nok = new ArrayList<>();
        List<String> saidas = new ArrayList<>();

        for (String destino : destinatarios) {
            String resposta = respostas.get(destino);
            if (resposta == null) {
                pendentes.add(destino);
            } else if (ReceptionConfirmationMessage.NOK.equals(resposta)) {
                nok.add(destino);
            } else if (SAIDA.equals(resposta)) {
                saidas.add(destino);
            }
        }

        eventos.pollFirst();
        idEventoAtual = -1;
        latchAtual = null;
        destinatarios.clear();
        respostas.clear();
        return new Resultado(pendentes, nok, saidas);
    }
}
