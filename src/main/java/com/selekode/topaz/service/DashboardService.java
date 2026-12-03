package com.selekode.topaz.service;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import org.springframework.stereotype.Service;

import com.selekode.topaz.model.DashboardData;
import com.selekode.topaz.model.DashboardView;
import com.selekode.topaz.repository.InnerWorkRepository;
import com.selekode.topaz.repository.JournalRepository;
import com.selekode.topaz.repository.RevisionRepository;
import com.selekode.topaz.utils.DashboardUtils;

@Service
public class DashboardService {

    private final JournalRepository journalRepository;
    private final RevisionRepository revisionRepository;
    private final InnerWorkRepository innerWorkRepository;

    public DashboardService(JournalRepository journalRepository,
                            RevisionRepository revisionRepository,
                            InnerWorkRepository innerWorkRepository) {
        this.journalRepository = journalRepository;
        this.revisionRepository = revisionRepository;
        this.innerWorkRepository = innerWorkRepository;
    }

    public DashboardView getDashboard() {
        ZoneId zone = ZoneId.systemDefault();
        LocalDate today = LocalDate.now(zone);

        DashboardData journal = buildHabit(
                journalRepository.findAllDatesAsUnix(),
                journalRepository.existsByDate(today), zone, today);

        DashboardData revision = buildHabit(
                revisionRepository.findAllDatesAsUnix(),
                revisionRepository.existsByDate(today), zone, today);

        boolean innerWorkToday = innerWorkRepository.existsByDate(today);

        return new DashboardView(journal, revision, innerWorkToday);
    }

    private DashboardData buildHabit(List<Long> unixDates, boolean writtenToday,
                                     ZoneId zone, LocalDate today) {
        List<LocalDate> dates = DashboardUtils.toLocalDateList(unixDates, zone);

        int current = DashboardUtils.calculateCurrentStreak(dates, today);
        int longest = Math.max(DashboardUtils.calculateLongestStreak(dates), current);
        int next = DashboardUtils.nextMilestone(current);

        return new DashboardData(
                current, longest, writtenToday,
                next, DashboardUtils.milestonePercent(current, next),
                DashboardUtils.buildWeek(dates, today));
    }
}
