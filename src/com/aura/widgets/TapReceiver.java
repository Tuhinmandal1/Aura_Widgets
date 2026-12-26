package com.aura.widgets;

import android.content.*;

/** Adds one to a daily counter widget. Not exported, so only our own widgets can trigger it. */
public class TapReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) {
        int id = Integer.parseInt(i.getData().getLastPathSegment());
        SharedPreferences p = AuraWidget.prefs(c);
        int n = Days.countFor(p.getInt(id + ".count", 0), p.getLong(id + ".day", 0), Days.today());
        p.edit().putInt(id + ".count", n + 1).putLong(id + ".day", Days.today()).apply();
        AuraWidget.update(c, id);
    }
}
