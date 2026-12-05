package com.indigenouscraft;

import com.indigenouscraft.entity.Craft;
import com.indigenouscraft.entity.CraftComment;
import com.indigenouscraft.entity.User;
import com.indigenouscraft.enums.CraftStatus;
import com.indigenouscraft.enums.ReportTargetType;
import com.indigenouscraft.enums.ReviewStatus;
import com.indigenouscraft.enums.UserRole;
import com.indigenouscraft.repository.CommentRepository;
import com.indigenouscraft.repository.CraftRepository;
import com.indigenouscraft.repository.ReportRepository;
import com.indigenouscraft.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class ReportIntegrationTest {
    @Autowired private MockMvc mvc;
    @Autowired private UserRepository users;
    @Autowired private CraftRepository crafts;
    @Autowired private CommentRepository comments;
    @Autowired private ReportRepository reports;
    @Autowired private TransactionTemplate transactions;
    @Autowired private JdbcTemplate jdbc;

    @Test
    @Transactional
    void craftReportModalUsesExistingEligibilityValidationAndPendingRules() throws Exception {
        var owner = saveUser(UserRole.USER);
        var reporter = user(saveUser(UserRole.USER).getEmail());
        var admin = user(saveUser(UserRole.ADMIN).getEmail()).roles("ADMIN");
        var craft = new Craft();
        craft.setUser(owner);
        craft.setTitle("Contextual report test");
        craft.setDescription("Description");
        String craftUrl = "/crafts/" + crafts.saveAndFlush(craft).getId();
        String reportUrl = craftUrl + "/reports";

        mvc.perform(get(craftUrl).with(reporter))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("data-bs-target=\"#craft-report-modal\"")))
                .andExpect(content().string(containsString("Please tell us why you are reporting this Craft.")));
        mvc.perform(get(craftUrl).with(user(owner.getEmail())))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("craft-report-modal"))));
        mvc.perform(get(craftUrl))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("craft-report-modal"))));
        mvc.perform(post(reportUrl).with(reporter).header("X-Modal-Submission", "true"))
                .andExpect(status().isForbidden());
        mvc.perform(post(reportUrl).with(user(owner.getEmail())).with(csrf())
                        .header("X-Modal-Submission", "true").param("reason", "SPAM"))
                .andExpect(status().isBadRequest());
        mvc.perform(post(reportUrl).with(reporter).with(csrf()).header("X-Modal-Submission", "true")
                        .param("reason", "OTHER"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("explain reports marked Other")));
        mvc.perform(post(reportUrl).with(reporter).with(csrf()).header("X-Modal-Submission", "true")
                        .param("reason", "OTHER").param("description", "Contextual report details"))
                .andExpect(status().isNoContent());
        mvc.perform(post(reportUrl).with(reporter).with(csrf()).header("X-Modal-Submission", "true")
                        .param("reason", "SPAM"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(containsString("already have a pending report")));
        mvc.perform(get("/admin/reports").with(admin).param("targetType", "CRAFT").param("status", "PENDING"))
                .andExpect(status().isOk()).andExpect(content().string(containsString("Contextual report details")));
        assertThat(craft.getStatus()).isEqualTo(CraftStatus.ACTIVE);
    }

    @Test
    @Transactional
    void acceptedAndRejectedReportsRemainIndependentOfModeration() throws Exception {
        var owner = saveUser(UserRole.USER);
        var reporter = user(saveUser(UserRole.USER).getEmail());
        var admin = user(saveUser(UserRole.ADMIN).getEmail()).roles("ADMIN");
        var craft = new Craft();
        craft.setUser(owner);
        craft.setTitle("Report test Craft");
        craft.setDescription("Description");
        Long craftId = crafts.saveAndFlush(craft).getId();
        var comment = comments.saveAndFlush(new CraftComment(craft, owner, "Reported note"));
        String craftUrl = "/crafts/" + craftId;
        String userUrl = "/users/" + owner.getId();
        String commentUrl = craftUrl + "/comments/" + comment.getId();

        mvc.perform(post(userUrl + "/reports").with(csrf()).param("reason", "SPAM"))
                .andExpect(redirectedUrl("/login"));
        mvc.perform(post(craftUrl + "/reports").with(user(owner.getEmail())).with(csrf()).param("reason", "SPAM"))
                .andExpect(flash().attributeExists("reportError"));
        mvc.perform(post(userUrl + "/reports").with(reporter).with(csrf()).param("reason", "OTHER"))
                .andExpect(flash().attributeExists("reportError"));

        for (String route : new String[]{craftUrl, userUrl, commentUrl}) {
            mvc.perform(post(route + "/reports").with(reporter).with(csrf()).param("reason", "SPAM"))
                    .andExpect(flash().attribute("reportSuccess", "Report submitted."));
        }
        mvc.perform(post(craftUrl + "/reports").with(reporter).with(csrf()).param("reason", "SPAM"))
                .andExpect(flash().attributeExists("reportError"));
        assertThat(reports.findForReview(null, ReviewStatus.PENDING)).hasSize(3);

        var craftReport = reports.findForReview(ReportTargetType.CRAFT, ReviewStatus.PENDING).getFirst();
        var commentReport = reports.findForReview(ReportTargetType.COMMENT, ReviewStatus.PENDING).getFirst();
        mvc.perform(post("/admin/reports/{id}/accept", craftReport.getId()).with(admin).with(csrf()))
                .andExpect(redirectedUrl("/admin/reports"));
        mvc.perform(post("/admin/reports/{id}/reject", commentReport.getId()).with(admin).with(csrf()))
                .andExpect(redirectedUrl("/admin/reports"));
        assertThat(craftReport.getStatus()).isEqualTo(ReviewStatus.ACCEPTED);
        assertThat(commentReport.getStatus()).isEqualTo(ReviewStatus.REJECTED);
        assertThat(craftReport.getDecidedAt()).isNotNull();
        assertThat(craft.getStatus()).isEqualTo(CraftStatus.ACTIVE);
        assertThat(comment.getDeletedAt()).isNull();
        mvc.perform(post("/admin/reports/{id}/reject", craftReport.getId()).with(admin).with(csrf()))
                .andExpect(status().isConflict());
        mvc.perform(post(craftUrl + "/reports").with(reporter).with(csrf()).param("reason", "SPAM"))
                .andExpect(flash().attributeExists("reportSuccess"));

        mvc.perform(post("/admin" + commentUrl + "/delete").with(admin).with(csrf()))
                .andExpect(status().is3xxRedirection());
        mvc.perform(post("/admin" + craftUrl + "/suspend").with(admin).with(csrf()))
                .andExpect(status().is3xxRedirection());
        mvc.perform(post("/admin" + userUrl + "/deactivate").with(admin).with(csrf()))
                .andExpect(status().isNoContent());

        mvc.perform(get("/admin/reports").with(admin))
                .andExpect(status().isOk()).andExpect(content().string(containsString("ACCEPTED")));
        mvc.perform(get("/admin/reports").with(admin).param("targetType", "COMMENT").param("status", "REJECTED"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("/admin" + craftUrl + "#comment-" + comment.getId())));
        mvc.perform(get("/admin" + craftUrl).with(admin))
                .andExpect(status().isOk()).andExpect(content().string(containsString("Reported note")))
                .andExpect(content().string(containsString("Removed from public view")));
        mvc.perform(get("/admin" + userUrl).with(admin)).andExpect(status().isOk());
    }

    @Test
    void onlyOneConcurrentPendingInsertWins() throws Exception {
        Long reporter = saveUser(UserRole.USER).getId();
        try (var executor = Executors.newFixedThreadPool(2)) {
            var start = new CountDownLatch(1);
            var first = executor.submit(() -> insertAfter(start, reporter));
            var second = executor.submit(() -> insertAfter(start, reporter));
            start.countDown();
            assertThat(new int[]{first.get(10, TimeUnit.SECONDS), second.get(10, TimeUnit.SECONDS)})
                    .containsExactlyInAnyOrder(0, 1);
        } finally {
            jdbc.update("DELETE FROM report WHERE reporter_id = ?", reporter);
            users.deleteById(reporter);
        }
    }

    private Integer insertAfter(CountDownLatch start, Long reporter) throws InterruptedException {
        start.await();
        return transactions.execute(ignored -> reports.insertPending(reporter, "USER", reporter + 1000, "SPAM", null));
    }

    private User saveUser(UserRole role) {
        var account = new User();
        account.setName("Report");
        account.setSurname("Tester");
        account.setEmail(UUID.randomUUID() + "@example.invalid");
        account.setRole(role);
        account.setPassword("unused");
        return users.saveAndFlush(account);
    }
}
