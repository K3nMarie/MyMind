package timemanagement;

import java.time.LocalDate;

/* FORMATOS LEGIBLES (portado de fmt_date / fmt_duration de Gitflow) */
public final class Formatters {

    private static final String[] MONTHS = { "enero", "febrero", "marzo", "abril", "mayo", "junio",
        "julio", "agosto", "septiembre", "octubre", "noviembre", "diciembre" };

    private static final String[] DAYS = { "Lunes", "Martes", "Miércoles", "Jueves", "Viernes", "Sábado", "Domingo" };

    private Formatters() { }

    //Ej: "2 dic 2026"
    public static String fmtDate(LocalDate d) {
        return fmtDate(d, false);
    }

    //Ej (long): "Miércoles 2 de diciembre de 2026"
    public static String fmtDate(LocalDate d, boolean longForm) {
        String month = MONTHS[d.getMonthValue() - 1];
        if (longForm) {
            return DAYS[d.getDayOfWeek().getValue() - 1] + " " + d.getDayOfMonth() + " de " + month + " de " + d.getYear();
        }
        return d.getDayOfMonth() + " " + month.substring(0, 3) + " " + d.getYear();
    }

    //Ej: "1 h 05 min" / "12 min" / "30 s"
    public static String fmtDuration(long seconds) {
        long h = seconds / 3600;
        long m = (seconds % 3600) / 60;
        if (h > 0) return String.format("%d h %02d min", h, m);
        if (m > 0) return m + " min";
        return seconds + " s";
    }
}
