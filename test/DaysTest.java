import com.aura.widgets.Days;

public class DaysTest {
    static void check(boolean ok, String what) { if (!ok) throw new AssertionError(what); }
    public static void main(String[] args) {
        check(Days.of(1970, 0, 1) == 0, "epoch");
        check(Days.of(2027, 0, 1) - Days.of(2026, 11, 25) == 7, "across new year");
        check(Days.of(2028, 2, 1) - Days.of(2028, 1, 28) == 2, "leap year");
        check(Days.countFor(5, 10, 10) == 5, "same day keeps count");
        check(Days.countFor(5, 9, 10) == 0, "new day resets");
        System.out.println("DaysTest passed");
    }
}
