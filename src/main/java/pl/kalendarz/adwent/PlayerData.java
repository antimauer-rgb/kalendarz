package pl.kalendarz.adwent;

import java.util.HashMap;
import java.util.Map;

public final class PlayerData {

    /** Moment ostatniego odebrania prezentu (ms), 0 = nigdy. */
    public long lastClaim;
    /** Ile drzwiczek otwarto w bieżącym cyklu. */
    public int progress;
    /** Łączna liczba odebranych prezentów. */
    public int total;
    /** Historia cyklu: numer drzwiczek (0-based) -> "RZADKOSC:nagroda". */
    public final Map<Integer, String> doors = new HashMap<>();

    public void resetCycle() {
        progress = 0;
        doors.clear();
    }

    public boolean isEmpty() {
        return lastClaim == 0 && progress == 0 && total == 0;
    }
}
