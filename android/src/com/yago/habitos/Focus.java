package com.yago.habitos;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

/**
 * Timer de foco: 50 minutos de estudo e 10 de pausa. Fica guardado nas preferências, então
 * continua contando com o app fechado; um alarme avisa no fim de cada fase.
 */
public final class Focus {

    static final String ACTION = "com.yago.habitos.FOCUS";
    public static final int FOCUS_MIN = 50, BREAK_MIN = 10;
    static final int NOTIF = 7;

    static SharedPreferences p(Context c) { return Model.prefs(c); }

    public static boolean active(Context c) { return p(c).getLong("focus_end", 0) > 0; }
    public static boolean onBreak(Context c) { return "pausa".equals(p(c).getString("focus_phase", "")); }
    public static String title(Context c) { return p(c).getString("focus_title", "Foco"); }
    public static long end(Context c) { return p(c).getLong("focus_end", 0); }
    public static long total(Context c) { return (onBreak(c) ? BREAK_MIN : FOCUS_MIN) * 60000L; }

    public static void start(Context c, String title) {
        p(c).edit().putString("focus_phase", "foco").putString("focus_title", title)
                .putLong("focus_end", System.currentTimeMillis() + FOCUS_MIN * 60000L).apply();
        cancelNotif(c);
        schedule(c);
    }

    public static void startBreak(Context c) {
        p(c).edit().putString("focus_phase", "pausa")
                .putLong("focus_end", System.currentTimeMillis() + BREAK_MIN * 60000L).apply();
        schedule(c);
    }

    public static void addMinutes(Context c, int min) {
        if (!active(c)) return;
        p(c).edit().putLong("focus_end", end(c) + min * 60000L).apply();
        schedule(c);
    }

    public static void stop(Context c) {
        p(c).edit().remove("focus_end").remove("focus_phase").apply();
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        am.cancel(pending(c));
        cancelNotif(c);
    }

    static PendingIntent pending(Context c) {
        Intent it = new Intent(c, AlarmReceiver.class).setAction(ACTION);
        return PendingIntent.getBroadcast(c, 3, it, PendingIntent.FLAG_UPDATE_CURRENT);
    }

    static void schedule(Context c) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, end(c), pending(c));
    }

    static void cancelNotif(Context c) {
        ((NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE)).cancel(NOTIF);
    }

    /** Chamado quando a fase acaba (pelo alarme ou pela tela, o que vier primeiro). */
    public static synchronized boolean phaseEnded(Context c) {
        if (!active(c) || System.currentTimeMillis() < end(c) - 2000) return false;
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        String t, txt;
        if (onBreak(c)) {
            stop(c);
            t = "A pausa acabou";
            txt = "Bora pro próximo bloco de " + FOCUS_MIN + " min. Abra o app e toque em Começar foco.";
        } else {
            Model.addFocus(c, Model.today());
            int n = Model.focusCount(c, Model.today());
            startBreak(c);
            t = "Bloco de foco concluído ✓";
            txt = "Pausa de " + BREAK_MIN + " min: levanta, bebe água, longe do celular. Hoje: " + n + (n == 1 ? " bloco." : " blocos.");
        }
        Notification.Builder b = Reminders.builder(c).setContentTitle(t).setContentText(txt)
                .setStyle(new Notification.BigTextStyle().bigText(txt));
        nm.notify(NOTIF, b.build());
        return true;
    }

    private Focus() {}
}
