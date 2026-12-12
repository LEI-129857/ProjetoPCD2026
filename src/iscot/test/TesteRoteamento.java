package iscot.test;

import iscot.client.ServerConnection;
import iscot.enums.AirConditioningMode;
import iscot.enums.Areas;
import iscot.enums.Type;
import iscot.events.AreaLightingOrderEvent;
import iscot.events.AreaTemperatureOrderEvent;
import iscot.events.Event;
import iscot.events.TemperatureSensorEvent;
import iscot.server.IscoTServer;

import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

public class TesteRoteamento {

    private static final int PORTO = 18099;
    private static int falhas = 0;

    private static class Ligacao implements AutoCloseable {
        final ServerConnection conn;
        final BlockingQueue<Event> recebidos = new LinkedBlockingQueue<>();

        Ligacao(String nome, Areas area, Type tipo) throws Exception {
            conn = new ServerConnection("127.0.0.1", PORTO, area, tipo);
            conn.connect();
            conn.startReceiving(recebidos::add, ex -> {});
            System.out.println("ligado: " + nome + " -> " + conn.getDeviceId());
        }

        String id() { return conn.getDeviceId(); }
        void enviar(Event e) throws Exception { conn.send(e); }
        Event esperar() throws InterruptedException { return recebidos.poll(2, TimeUnit.SECONDS); }
        boolean nada() throws InterruptedException { return recebidos.poll(400, TimeUnit.MILLISECONDS) == null; }
        public void close() { conn.close(); }
    }

    private static void check(String descricao, boolean ok) {
        System.out.println((ok ? "[OK]    " : "[FALHA] ") + descricao);
        if (!ok) falhas++;
    }

    public static void main(String[] args) throws Exception {
        IscoTServer servidor = new IscoTServer(PORTO);
        Thread t = new Thread(servidor::start, "servidor-teste");
        t.setDaemon(true);
        t.start();
        Thread.sleep(300);

        try (Ligacao sensorK = new Ligacao("SENSOR Kitchen", Areas.Kitchen, Type.SENSOR);
             Ligacao decK    = new Ligacao("DECIDER Kitchen", Areas.Kitchen, Type.DECIDER);
             Ligacao decL    = new Ligacao("DECIDER LivingRoom", Areas.LivingRoom, Type.DECIDER);
             Ligacao actK    = new Ligacao("ACTUATOR Kitchen", Areas.Kitchen, Type.ACTUATOR);
             Ligacao actL    = new Ligacao("ACTUATOR LivingRoom", Areas.LivingRoom, Type.ACTUATOR)) {

            // 1) 传感器事件只到同区决策器
            sensorK.enviar(new TemperatureSensorEvent(sensorK.id(), Areas.Kitchen, 35f));
            check("decK recebeu SensorEvent", decK.esperar() instanceof TemperatureSensorEvent);
            check("actK nao recebe SensorEvent", actK.nada());
            check("decL nao recebe (outra area)", decL.nada());

            // 2) 订单只到同区执行器
            decK.enviar(new AreaTemperatureOrderEvent(decK.id(), Areas.Kitchen, AirConditioningMode.Frio));
            check("actK recebeu OrderEvent", actK.esperar() instanceof AreaTemperatureOrderEvent);
            check("sensorK nao recebe OrderEvent", sensorK.nada());
            check("actL nao recebe (outra area)", actL.nada());

            // 3) 回归：连续 20 条事件不能在第 11 条阻塞
            for (int i = 0; i < 20; i++) {
                sensorK.enviar(new TemperatureSensorEvent(sensorK.id(), Areas.Kitchen, 20f + i));
            }
            int recebidos = 0;
            while (decK.esperar() instanceof TemperatureSensorEvent) recebidos++;
            check("20 eventos chegaram ao decK (recebidos=" + recebidos + ")", recebidos == 20);

            // 4) 不回声：发送者不收自己的事件
            actK.enviar(new AreaLightingOrderEvent(actK.id(), Areas.Kitchen, true));
            check("actK nao recebe o proprio evento", actK.nada());
        }

        System.out.println(falhas == 0 ? "\nRESULTADO: TODOS OS TESTES PASSARAM" : "\nRESULTADO: " + falhas + " FALHA(S)");
        System.exit(falhas == 0 ? 0 : 1);
    }
}