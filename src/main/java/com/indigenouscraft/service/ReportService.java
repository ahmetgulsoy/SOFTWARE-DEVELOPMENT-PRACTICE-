package com.indigenouscraft.service;

import com.indigenouscraft.dto.ReportForm;
import com.indigenouscraft.entity.Report;
import com.indigenouscraft.enums.ReportReason;
import com.indigenouscraft.enums.ReportTargetType;
import com.indigenouscraft.enums.ReviewStatus;
import com.indigenouscraft.repository.ReportRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class ReportService {
    private final ReportRepository reports;
    private final CraftService crafts;
    private final CommentService comments;
    private final UserService users;

    public ReportService(ReportRepository reports, CraftService crafts, CommentService comments, UserService users) {
        this.reports = reports;
        this.crafts = crafts;
        this.comments = comments;
        this.users = users;
    }

    @Transactional
    public void submit(String email, ReportTargetType type, Long targetId, Long craftId, ReportForm form) {
        var reporter = users.requireActiveAccount(email);
        Long ownerId = switch (type) {
            case CRAFT -> crafts.getActiveCraftById(targetId).getUser().getId();
            case USER -> users.getActiveAccountById(targetId).getId();
            case COMMENT -> comments.getReportableComment(craftId, targetId).getAuthor().getId();
        };
        if (ownerId.equals(reporter.getId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "You cannot report yourself or your own content.");
        }
        if (form.reason() == null || (form.reason() == ReportReason.OTHER
                && (form.description() == null || form.description().isBlank()))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose a reason and explain reports marked Other.");
        }
        String description = form.description() == null || form.description().isBlank() ? null : form.description();
        if (reports.insertPending(reporter.getId(), type.name(), targetId, form.reason().name(), description) == 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "You already have a pending report for this target.");
        }
    }

    @Transactional(readOnly = true)
    public List<ReviewRow> list(ReportTargetType target, ReviewStatus status) {
        return reports.findForReview(target, status).stream().map(report -> new ReviewRow(report, reviewPath(report)))
                .toList();
    }

    @Transactional
    public void decide(Long id, String email, ReviewStatus decision) {
        var admin = users.requireAdminAccount(email);
        var report = reports.findForDecision(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Report not found"));
        if (report.getStatus() != ReviewStatus.PENDING || decision == ReviewStatus.PENDING) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Only pending reports can be resolved");
        }
        report.decide(decision, admin);
    }

    private String reviewPath(Report report) {
        Long id = report.getTargetId();
        return switch (report.getTargetType()) {
            case CRAFT -> "/admin/crafts/" + id;
            case USER -> "/admin/users/" + id;
            case COMMENT -> comments.findForReview(id)
                    .map(comment -> "/admin/crafts/" + comment.getCraft().getId() + "#comment-" + id)
                    .orElse(null);
        };
    }

    public record ReviewRow(Report report, String reviewPath) {
    }
}
