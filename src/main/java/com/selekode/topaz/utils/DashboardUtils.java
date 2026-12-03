package com.selekode.topaz.utils;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

import com.selekode.topaz.model.DashboardData.WeekDay;

public final class DashboardUtils {

    private static final int[] MILESTONES = {3, 7, 14, 30, 60, 100, 180, 365};
    private static final String[] DAY_LABELS = {"L", "M", "X", "J", "V", "S", "D"};
    private static final String[] DAY_NAMES =
            {"Lunes", "Martes", "Miércoles", "Jueves", "Viernes", "Sábado", "Domingo"};

    private DashboardUtils() {}

    /** Epoch seconds -> distinct, ascending local dates (no dependence on repository ordering). */
    public static List<LocalDate> toLocalDateList(List<Long> epochSecondsList, ZoneId zone) {
        if (epochSecondsList == null) return List.of();

        return epochSecondsList.stream()
                .filter(Objects::nonNull)
                .map(epoch -> Instant.ofEpochSecond(epoch).atZone(zone).toLocalDate())
                .distinct()
                .sorted()
                .collect(Collectors.toList());
    }

    /**
     * Consecutive days ending today, or ending yesterday if today has no entry yet.
     * A streak is therefore never shown as 0 just because the day isn't over.
     */
    public static int calculateCurrentStreak(List<LocalDate> dates, LocalDate today) {
        if (dates == null || dates.isEmpty()) return 0;

        Set<LocalDate> set = new HashSet<>(dates);
        LocalDate cursor = set.contains(today) ? today : today.minusDays(1);

        int streak = 0;
        while (set.contains(cursor)) {
            streak++;
            cursor = cursor.minusDays(1);
        }
        return streak;
    }

    public static int calculateLongestStreak(List<LocalDate> dates) {
        if (dates == null || dates.isEmpty()) return 0;

        int longest = 0;
        int current = 0;
        LocalDate prev = null;

        for (LocalDate date : new TreeSet<>(dates)) {
            current = (prev != null && date.equals(prev.plusDays(1))) ? current + 1 : 1;
            longest = Math.max(longest, current);
            prev = date;
        }
        return longest;
    }

    /** Next goal above the current streak: 3, 7, 14, 30, 60, 100, 180, 365, then every 365. */
    public static int nextMilestone(int streak) {
        for (int milestone : MILESTONES) {
            if (streak < milestone) return milestone;
        }
        return (streak / 365 + 1) * 365;
    }

    public static int milestonePercent(int streak, int milestone) {
        if (milestone <= 0) return 0;
        return Math.min(100, (int) Math.round(streak * 100.0 / milestone));
    }

    /** Monday-to-Sunday strip for the week containing {@code today}. */
    public static List<WeekDay> buildWeek(Collection<LocalDate> dates, LocalDate today) {
        Set<LocalDate> set = new HashSet<>(dates == null ? List.<LocalDate>of() : dates);
        LocalDate monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));

        List<WeekDay> week = new ArrayList<>(7);
        for (int i = 0; i < 7; i++) {
            LocalDate day = monday.plusDays(i);
            week.add(new WeekDay(DAY_LABELS[i], DAY_NAMES[i],
                    set.contains(day), day.equals(today), day.isAfter(today)));
        }
        return week;
    }
}
