package timer;

import javax.swing.Timer;
import java.awt.event.ActionListener;
import java.awt.event.ActionEvent;

public class TimerController {

    private Timer timer;

    private int tiempoRestante;
    private int tiempoTotal;

    private boolean enDescanso = false;

    //Tiempo real acumulado de la sesion (Gitflow: TimeTrackingService::finish)
    private int estudioSegundos = 0;
    private int descansoSegundos = 0;
    private boolean sesionActiva = false;

    private final int BLOQUE_ESTUDIO = 30 * 60; // esta es la parte de el tiempo de estudio, toma un break cada 30 minutos  
    private final int DESCANSO = 5 * 60; // lo mismo de arriba pero aplicado a decanso.

    private ActionListener callback; // callback esta hecha para poder comunicar esto con lo que se encuentra en el gui

    public TimerController(ActionListener callback) {
        this.callback = callback;

        timer = new Timer(1000, e -> tick());
    }

    public void iniciar(int horas) {

        if (timer.isRunning()) {
            timer.stop(); // evita multiples timers
        }

        tiempoTotal = horas * 3600; 
        tiempoRestante = Math.min(BLOQUE_ESTUDIO, tiempoTotal);
        enDescanso = false;
        estudioSegundos = 0;
        descansoSegundos = 0;
        sesionActiva = true;

        timer.start();
    }

    private void tick() {
        if (enDescanso) descansoSegundos++; else estudioSegundos++;

        tiempoRestante--; 
        tiempoTotal--;

        if (tiempoTotal <= 0) {
            tiempoTotal = 0;
            tiempoRestante = 0;
            enDescanso = false;
            timer.stop();
            guardarSesion();
        } else if (tiempoRestante <= 0) {

            if (!enDescanso) {
                enDescanso = true;
                tiempoRestante = DESCANSO;

            } else {
                enDescanso = false;

                if (tiempoTotal < BLOQUE_ESTUDIO) {
                    tiempoRestante = tiempoTotal;
                } else {
                    tiempoRestante = BLOQUE_ESTUDIO;
                }
            }
        }

        // Notificar a la GUI con el estado ya actualizado
        callback.actionPerformed(new ActionEvent(this, ActionEvent.ACTION_PERFORMED, "tick"));
    }

    //Detiene el timer y guarda el tiempo estudiado hasta ahora
    public void detener() {
        timer.stop();
        guardarSesion();
    }

    //Guarda la sesion en time_entries (una sola vez por sesion)
    private void guardarSesion() {
        if (!sesionActiva) return;
        sesionActiva = false;

        if (estudioSegundos + descansoSegundos > 0) {
            new database.DatabaseManager().recordTimeEntry(estudioSegundos, descansoSegundos);
        }
    }

    public int getTiempoRestante() {
        return tiempoRestante;
    }

    public int getTiempoTotal() {
        return tiempoTotal;
    }

    public boolean isEnDescanso() {
        return enDescanso;
    }

    public boolean isTerminado() {
        return tiempoTotal <= 0;
    }
}