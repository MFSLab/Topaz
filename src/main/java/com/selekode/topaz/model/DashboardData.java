package com.selekode.topaz.model;

import java.util.List;

/**
 * Progress data for one habit (journal or revision).
 * Numbers and flags only: all wording lives in the template.
 */
public class DashboardData {

    private final int currentStreak;
    private final int longestStreak;
    private final boolean writtenToday;
    private final int nextMilestone;
    private final int milestonePercent;
    private final List<WeekDay> week;

    public DashboardData(int currentStreak, int longestStreak, boolean writtenToday,
                         int nextMilestone, int milestonePercent, List<WeekDay> week) {
        this.currentStreak = currentStreak;
        this.longestStreak = longestStreak;
        this.writtenToday = writtenToday;
        this.nextMilestone = nextMilestone;
        this.milestonePercent = milestonePercent;
        this.week = week;
    }

    public int getCurrentStreak() { return currentStreak; }
    public int getLongestStreak() { return longestStreak; }
    public boolean isWrittenToday() { return writtenToday; }
    public int getNextMilestone() { return nextMilestone; }
    public int getMilestonePercent() { return milestonePercent; }
    public List<WeekDay> getWeek() { return week; }
    public int getDaysToMilestone() { return Math.max(0, nextMilestone - currentStreak); }

    /** One day (Monday to Sunday) of the current week. */
    public static class WeekDay {
        private final String label;   // "L", "M", "X"...
        private final String name;    // "Lunes"... (tooltip / screen readers)
        private final boolean done;
        private final boolean today;
        private final boolean future;

        public WeekDay(String label, String name, boolean done, boolean today, boolean future) {
            this.label = label;
            this.name = name;
            this.done = done;
            this.today = today;
            this.future = future;
        }

        public String getLabel() { return label; }
        public String getName() { return name; }
        public boolean isDone() { return done; }
        public boolean isToday() { return today; }
        public boolean isFuture() { return future; }
    }
}
