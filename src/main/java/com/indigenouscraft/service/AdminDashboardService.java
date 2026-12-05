package com.indigenouscraft.service;

import com.indigenouscraft.enums.DashboardPeriod;
import com.indigenouscraft.enums.ReviewStatus;
import com.indigenouscraft.repository.CraftRepository;
import com.indigenouscraft.repository.LoginEventRepository;
import com.indigenouscraft.repository.ReportRepository;
import com.indigenouscraft.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;

@Service
public class AdminDashboardService {
    private final UserRepository users;
    private final CraftRepository crafts;
    private final ReportRepository reports;
    private final LoginEventRepository logins;
    private final ZoneId zone;

    public AdminDashboardService(UserRepository users, CraftRepository crafts, ReportRepository reports,
                                 LoginEventRepository logins, @Value("${admin.reporting.timezone}") String timezone) {
        this.users = users;
        this.crafts = crafts;
        this.reports = reports;
        this.logins = logins;
        this.zone = ZoneId.of(timezone);
    }

    @Transactional(readOnly = true)
    public Dashboard getMetrics(DashboardPeriod period) {
        var window = period.window(Instant.now(), zone);
        // Existing Crafts store wall-clock creation times in the application's JVM timezone.
        ZoneId craftTimestampZone = ZoneId.systemDefault();
        long newCrafts = crafts.countByCreatedAtGreaterThanEqualAndCreatedAtLessThan(
                LocalDateTime.ofInstant(window.start(), craftTimestampZone),
                LocalDateTime.ofInstant(window.end(), craftTimestampZone));

        return new Dashboard(users.count(), logins.countDistinctUsers(window.start(), window.end()), newCrafts,
                reports.countByStatus(ReviewStatus.PENDING), reports.countByStatus(ReviewStatus.ACCEPTED),
                reports.countByStatus(ReviewStatus.REJECTED), zone.getId(),
                window.start().atZone(zone).toLocalDate(), window.end().atZone(zone).toLocalDate().minusDays(1));
    }

    public record Dashboard(long registeredUsers, long activeUsers, long newCrafts, long pendingReports,
                            long acceptedReports, long rejectedReports, String timezone,
                            java.time.LocalDate firstDay, java.time.LocalDate lastDay) {
    }
}
