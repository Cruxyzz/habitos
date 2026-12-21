package com.yago.habitos;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(final Context c, Intent it) {
        if (Intent.ACTION_USER_PRESENT.equals(it.getAction())) {
            // Celular desbloqueado: busca mudanças para o widget já aparecer atualizado.
            final PendingResult pr = goAsync();
            new Thread(new Runnable() {
                public void run() {
                    try { Sync.blocking(c); WidgetProvider.refreshAll(c); Reminders.scheduleNext(c); } finally { pr.finish(); }
                }
            }).start();
            return;
        }
        Reminders.scheduleNext(c);
        Sync.schedulePeriodic(c);
        WidgetProvider.refreshAll(c);
    }
}
