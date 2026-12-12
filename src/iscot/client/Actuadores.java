package iscot.client;

import iscot.client.gui.ACIcon;
import iscot.client.gui.IrrigationIcon;
import iscot.client.gui.LightIcon;
import iscot.client.gui.VentilatorIcon;
import iscot.enums.Areas;
import iscot.enums.AirConditioningMode;
import iscot.events.AreaIrrigationOrderEvent;
import iscot.events.AreaLightingOrderEvent;
import iscot.events.AreaTemperatureOrderEvent;
import iscot.events.AreaVentilationOrderEvent;
import iscot.events.Event;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingConstants;

/**
 * One window per actuator of an area. Orders received from the server update
 * the matching icon, the state label and a timestamped action history.
 */
public final class Actuadores {

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("HH:mm:ss");

    private Actuadores() {
    }

    private static final class Historico {
        private final DefaultListModel<String> modelo = new DefaultListModel<>();
        private final JList<String> lista = new JList<>(modelo);
        private final JScrollPane scroll = new JScrollPane(lista);

        Historico() {
            lista.setVisibleRowCount(6);
            scroll.setPreferredSize(new Dimension(210, 120));
            scroll.setBorder(BorderFactory.createTitledBorder("Histórico"));
        }

        void limpar() {
            modelo.clear();
        }

        void registar(String acao) {
            modelo.addElement(acao + " - " + LocalTime.now().format(FORMATTER));
            lista.ensureIndexIsVisible(modelo.size() - 1);
        }

        JScrollPane componente() {
            return scroll;
        }
    }

    public static void abrir(Areas area, ServerConnection connection) {
        criarJanelas(area, connection);
    }

    private static void criarJanelas(Areas area, ServerConnection connection) {
        String deviceId = connection.getDeviceId();

        VentilatorIcon ventilador = new VentilatorIcon();
        LightIcon luz = new LightIcon();
        ACIcon arCondicionado = new ACIcon();
        IrrigationIcon rega = new IrrigationIcon();

        JLabel estadoVentilador = new JLabel("Desligado", SwingConstants.CENTER);
        JLabel estadoLuz = new JLabel("Desligada", SwingConstants.CENTER);
        JLabel estadoAr = new JLabel("Desligado", SwingConstants.CENTER);
        JLabel estadoRega = new JLabel("Desligada", SwingConstants.CENTER);

        Historico historicoVentilador = new Historico();
        Historico historicoLuz = new Historico();
        Historico historicoAr = new Historico();
        Historico historicoRega = new Historico();

        JanelaDispositivo.abrir("Ventilador - " + area + " [" + deviceId + "]",
                painel("Ventilador", ventilador, estadoVentilador, historicoVentilador), 620, 200);
        JanelaDispositivo.abrir("Luz - " + area + " [" + deviceId + "]",
                painel("Luz", luz, estadoLuz, historicoLuz), 850, 200);
        JanelaDispositivo.abrir("Ar condicionado - " + area + " [" + deviceId + "]",
                painel("Ar condicionado", arCondicionado, estadoAr, historicoAr), 620, 420);
        JanelaDispositivo.abrir("Rega - " + area + " [" + deviceId + "]",
                painel("Rega", rega, estadoRega, historicoRega), 850, 420);

        connection.startReceiving(evento -> atualizar(area, evento, ventilador, luz,
                arCondicionado, rega, estadoVentilador, estadoLuz, estadoAr, estadoRega,
                historicoVentilador, historicoLuz, historicoAr, historicoRega));
    }

    private static JPanel painel(String titulo, JComponent icone, JLabel estado, Historico historico) {
        JLabel etiqueta = new JLabel(titulo, SwingConstants.CENTER);
        JPanel painel = new JPanel(new BorderLayout(4, 4));
        painel.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));
        painel.add(etiqueta, BorderLayout.NORTH);
        painel.add(icone, BorderLayout.CENTER);
        painel.add(estado, BorderLayout.SOUTH);
        painel.add(historico.componente(), BorderLayout.EAST);
        return painel;
    }

    private static void atualizar(Areas area, Event evento, VentilatorIcon ventilador,
                                  LightIcon luz, ACIcon arCondicionado, IrrigationIcon rega,
                                  JLabel estadoVentilador, JLabel estadoLuz,
                                  JLabel estadoAr, JLabel estadoRega,
                                  Historico historicoVentilador, Historico historicoLuz,
                                  Historico historicoAr, Historico historicoRega) {
        if (evento.getArea() != area) {
            return;
        }

        switch (evento) {
            case AreaVentilationOrderEvent ordem -> {
                boolean ligada = ordem.isActionOn();
                ventilador.setLigado(ligada);
                estadoVentilador.setText(ligada ? "Ligado" : "Desligado");
                if (ligada) {
                    historicoVentilador.limpar();
                }
                historicoVentilador.registar("Ventilador " + (ligada ? "ligado" : "desligado"));
            }
            case AreaLightingOrderEvent ordem -> {
                boolean ligada = ordem.isActionOn();
                luz.setLigada(ligada);
                estadoLuz.setText(ligada ? "Ligada" : "Desligada");
                if (ligada) {
                    historicoLuz.limpar();
                }
                historicoLuz.registar("Luz " + (ligada ? "ligada" : "desligada"));
            }
            case AreaIrrigationOrderEvent ordem -> {
                boolean ativa = ordem.isActionOn();
                rega.setAtiva(ativa);
                estadoRega.setText(ativa ? "Ligada" : "Desligada");
                if (ativa) {
                    historicoRega.limpar();
                }
                historicoRega.registar("Rega " + (ativa ? "ligada" : "desligada"));
            }
            case AreaTemperatureOrderEvent ordem -> {
                AirConditioningMode novoModo = ordem.getMode();
                boolean estavaDesligado = "Desligado".equals(estadoAr.getText());
                arCondicionado.setModo(novoModo);
                estadoAr.setText(novoModo.name());
                if (estavaDesligado && novoModo != AirConditioningMode.Desligado) {
                    historicoAr.limpar();
                }
                String acao = switch (novoModo) {
                    case Desligado -> "Ar condicionado desligado";
                    case Frio -> "Ar condicionado frio";
                    case Aquecimento -> "Ar condicionado aquecimento";
                    case Ventilação -> "Ar condicionado ventilação";
                };
                historicoAr.registar(acao);
            }
            default -> {
                return;
            }
        }

        System.out.println("[Atuadores] Ordem aplicada em " + area + ": "
                + evento.getClass().getSimpleName());
    }
}