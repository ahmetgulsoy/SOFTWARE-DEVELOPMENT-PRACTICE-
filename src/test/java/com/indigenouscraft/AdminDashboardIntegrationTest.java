package com.indigenouscraft;

import com.indigenouscraft.enums.DashboardPeriod;
import com.indigenouscraft.enums.ReviewStatus;
import com.indigenouscraft.enums.UserRole;
import com.indigenouscraft.entity.User;
import com.indigenouscraft.repository.LoginEventRepository;
import com.indigenouscraft.repository.ReportRepository;
import com.indigenouscraft.repository.UserRepository;
import com.indigenouscraft.service.AdminDashboardService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AdminDashboardIntegrationTest {
    @Autowired private MockMvc mvc;
    @Autowired private UserRepository users;
    @Autowired private LoginEventRepository events;
    @Autowired private ReportRepository reports;
    @Autowired private AdminDashboardService dashboard;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private PasswordEncoder passwords;

    @Test
    void recordsOnlySuccessfulLoginsAndCountsDistinctUsersAndWindowedCrafts() throws Exception {
        var baseline = dashboard.getMetrics(DashboardPeriod.DAY);
        long initialEvents = events.count();
        var account = saveUser(UserRole.USER);
        var admin = saveUser(UserRole.ADMIN);
        mvc.perform(formLogin().user("email", account.getEmail()).password("wrong"))
                .andExpect(redirectedUrl("/login?error"));
        assertThat(events.count()).isEqualTo(initialEvents);
        for (int index = 0; index < 2; index++) {
            mvc.perform(formLogin().user("email", account.getEmail()).password("dashboard-password"))
                    .andExpect(redirectedUrl("/discovery"));
        }
        assertThat(events.count()).isEqualTo(initialEvents + 2);

        var window = DashboardPeriod.DAY.window(Instant.now(), ZoneId.of("Europe/Istanbul"));
        var start = LocalDateTime.ofInstant(window.start(), ZoneId.systemDefault());
        var end = LocalDateTime.ofInstant(window.end(), ZoneId.systemDefault());
        for (var timestamp : new LocalDateTime[]{start.minusSeconds(1), start, end}) {
            jdbc.update("INSERT INTO craft (title, description, user_id, created_at) VALUES (?, ?, ?, ?)",
                    "Dashboard Craft", "Timestamp test", account.getId(), timestamp);
        }
        for (var status : ReviewStatus.values()) {
            boolean resolved = status != ReviewStatus.PENDING;
            jdbc.update("""
                    INSERT INTO report (reporter_id, target_type, target_id, reason, status, decided_by, decided_at)
                    VALUES (?, 'USER', ?, 'SPAM', ?, ?, ?)
                    """, account.getId(), admin.getId(), status.name(), resolved ? admin.getId() : null,
                    resolved ? LocalDateTime.now() : null);
        }

        var metrics = dashboard.getMetrics(DashboardPeriod.DAY);
        assertThat(metrics.registeredUsers()).isEqualTo(baseline.registeredUsers() + 2);
        assertThat(metrics.activeUsers()).isEqualTo(baseline.activeUsers() + 1);
        assertThat(metrics.newCrafts()).isEqualTo(baseline.newCrafts() + 1);
        assertThat(metrics.pendingReports()).isEqualTo(baseline.pendingReports() + 1);
        assertThat(metrics.acceptedReports()).isEqualTo(baseline.acceptedReports() + 1);
        assertThat(metrics.rejectedReports()).isEqualTo(baseline.rejectedReports() + 1);
        assertThat(reports.countByStatus(ReviewStatus.PENDING)).isEqualTo(metrics.pendingReports());
        mvc.perform(get("/admin/dashboard").with(user(account.getEmail()))).andExpect(status().isForbidden());
        mvc.perform(get("/admin/dashboard").with(user(admin.getEmail()).roles("ADMIN")).param("period", "week"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Europe/Istanbul")));
    }

    @Test
    void reportingWindowsAreCalendarBasedAndUseIstanbulMidnight() {
        var instant = Instant.parse("2026-12-06T21:15:00Z");
        var zone = ZoneId.of("Europe/Istanbul");
        assertThat(DashboardPeriod.DAY.window(instant, zone).start()).isEqualTo("2026-12-06T21:00:00Z");
        assertThat(DashboardPeriod.WEEK.window(instant, zone).end()).isEqualTo("2026-12-13T21:00:00Z");
        assertThat(DashboardPeriod.MONTH.window(instant, zone).start()).isEqualTo("2026-11-30T21:00:00Z");
        assertThat(DashboardPeriod.MONTH.window(instant, zone).end()).isEqualTo("2026-12-31T21:00:00Z");
    }

    private User saveUser(UserRole role) {
        var account = new User();
        account.setName("Dashboard");
        account.setSurname("Tester");
        account.setEmail(UUID.randomUUID() + "@example.invalid");
        account.setRole(role);
        account.setPassword(passwords.encode("dashboard-password"));
        return users.saveAndFlush(account);
    }
}
