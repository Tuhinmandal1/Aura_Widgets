package com.aura.widgets;

import java.util.Calendar;
import java.util.TimeZone;

/** Calendar-day arithmetic. No Android imports, so it runs in a plain JVM test. */
public final class Days {
    /** Days since 1970 for a calendar date; month is 0-based. Uses UTC so daylight saving cannot skew it. */
    public static long of(int year, int month, int day) {
        Calendar c = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
        c.clear();
        c.set(year, month, day);
        return c.getTimeInMillis() / 86400000L;
    }

    public static long today() {
        Calendar c = Calendar.getInstance();
        return of(c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH));
    }

    /** A daily counter starts from zero when the stored day is not today. */
    public static int countFor(int stored, long storedDay, long today) {
        return storedDay == today ? stored : 0;
    }
}
