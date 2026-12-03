package com.selekode.topaz.model;

/** Everything the dashboard page needs, in one typed object (replaces the String-keyed Map). */
public class DashboardView {

    private static final int TASKS_TOTAL = 3;

    private final DashboardData journal;
    private final DashboardData revision;
    private final boolean innerWorkToday;

    public DashboardView(DashboardData journal, DashboardData revision, boolean innerWorkToday) {
        this.journal = journal;
        this.revision = revision;
        this.innerWorkToday = innerWorkToday;
    }

    public DashboardData getJournal() { return journal; }
    public DashboardData getRevision() { return revision; }
    public boolean isInnerWorkToday() { return innerWorkToday; }

    public int getTasksTotal() { return TASKS_TOTAL; }

    public int getTasksDone() {
        return (journal.isWrittenToday() ? 1 : 0)
             + (revision.isWrittenToday() ? 1 : 0)
             + (innerWorkToday ? 1 : 0);
    }

    public boolean isAllDone() { return getTasksDone() == TASKS_TOTAL; }
}
