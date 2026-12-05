package com.indigenouscraft.service;

import com.indigenouscraft.entity.CraftComment;
import com.indigenouscraft.repository.CommentRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

@Service
public class CommentService {
    private final CommentRepository comments;
    private final CraftService crafts;
    private final UserService users;

    public CommentService(CommentRepository comments, CraftService crafts, UserService users) {
        this.comments = comments;
        this.crafts = crafts;
        this.users = users;
    }

    @Transactional(readOnly = true)
    public List<CraftComment> visibleComments(Long craftId) {
        return comments.findByCraftIdAndDeletedAtIsNullOrderByCreatedAtDescIdDesc(craftId);
    }

    @Transactional(readOnly = true)
    public List<CraftComment> reviewComments(Long craftId) {
        return comments.findByCraftIdOrderByCreatedAtDescIdDesc(craftId);
    }

    public Optional<CraftComment> findForReview(Long id) {
        return comments.findById(id);
    }

    public CraftComment getReportableComment(Long craftId, Long id) {
        crafts.getActiveCraftById(craftId);
        return comments.findByIdAndCraftIdAndDeletedAtIsNull(id, craftId).orElseThrow(this::notFound);
    }

    @Transactional
    public void create(Long craftId, String email, String content) {
        var author = users.requireActiveAccount(email);
        comments.save(new CraftComment(crafts.getActiveCraftById(craftId), author, content));
    }

    @Transactional
    public void edit(Long craftId, Long id, String email, String content) {
        var author = users.requireActiveAccount(email);
        crafts.getActiveCraftById(craftId);
        var comment = findForUpdate(craftId, id);
        if (comment.getDeletedAt() != null) throw notFound();
        if (!author.getId().equals(comment.getAuthor().getId())) {
            throw new AccessDeniedException("Only the author may edit this comment");
        }
        comment.edit(content);
    }

    @Transactional
    public void delete(Long craftId, Long id, String email) {
        users.requireAdminAccount(email);
        findForUpdate(craftId, id).softDelete();
    }

    private CraftComment findForUpdate(Long craftId, Long id) {
        return comments.findForUpdate(craftId, id).orElseThrow(this::notFound);
    }

    private ResponseStatusException notFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Comment not found");
    }
}
