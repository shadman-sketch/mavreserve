package edu.uta.mavreserve;

import edu.uta.mavreserve.model.Reservation;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Date and time formats used on every screen, so they read the same everywhere. */
public final class Fmt {
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("h:mm a", Locale.US);
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("EEE, MMM d, yyyy", Locale.US);
    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("MMM d, yyyy h:mm a", Locale.US);

    private Fmt() { }

    public static String time(LocalTime t) { return t.format(TIME); }
    public static String day(LocalDate d) { return d.format(DAY); }
    public static String stamp(LocalDateTime t) { return t == null ? "" : t.format(STAMP); }

    /** "7:00 AM \u2013 2:00 PM" */
    public static String range(LocalDateTime start, LocalDateTime end) {
        return time(start.toLocalTime()) + " \u2013 " + time(end.toLocalTime());
    }

    /** Two lines for table cells: "Thu, Dec 10, 2026" then "7:00 AM \u2013 2:00 PM" */
    public static String whenTwoLines(Reservation r) {
        return day(r.getStart().toLocalDate()) + "\n" + range(r.getStart(), r.getEnd());
    }

    /** "Thu, Dec 10, 2026 \u00b7 7:00 AM \u2013 2:00 PM" */
    public static String when(Reservation r) {
        return day(r.getStart().toLocalDate()) + " \u00b7 " + range(r.getStart(), r.getEnd());
    }
}
