package iscot.server;

/**
 * Countdown latch built with the wait/notify mechanism only (the standard
 * java.util.concurrent implementations are not allowed by the project rules).
 */
public class ModifiedCountdownLatch {

    private int count;

    public ModifiedCountdownLatch(int count) {
        if (count < 0) {
            throw new IllegalArgumentException("O numero de confirmacoes nao pode ser negativo.");
        }
        this.count = count;
    }

    public synchronized void countdown() {
        if (count > 0) {
            count--;
            if (count == 0) {
                notifyAll();
            }
        }
    }

    public synchronized void await(int waitPeriod) throws InterruptedException {
        long limite = System.currentTimeMillis() + waitPeriod;
        long restante = waitPeriod;
        while (count > 0 && restante > 0) {
            wait(restante);
            restante = limite - System.currentTimeMillis();
        }
    }

    public synchronized int getCount() {
        return count;
    }
}
