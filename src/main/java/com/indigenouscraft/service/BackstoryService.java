package com.indigenouscraft.service;

import com.indigenouscraft.entity.Backstory;
import com.indigenouscraft.entity.Craft;
import com.indigenouscraft.entity.User;
import com.indigenouscraft.enums.UserStatus;
import com.indigenouscraft.repository.BackstoryRepository;
import com.indigenouscraft.repository.CraftRepository;
import com.indigenouscraft.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class BackstoryService {

    private final BackstoryRepository backstories;
    private final CraftRepository crafts;
    private final UserRepository users;

    public BackstoryService(BackstoryRepository backstories, CraftRepository crafts, UserRepository users) {
        this.backstories = backstories;
        this.crafts = crafts;
        this.users = users;
    }

    @Transactional(readOnly = true)
    public List<Backstory> getForCraft(Long craftId) {
        return backstories.findAllByCraftIdOrderByCreatedAtDescIdDesc(craftId);
    }

    @Transactional
    public void create(Long craftId, String email, String content) {
        User author = requireActiveUser(email);
        create(requireActiveCraft(craftId), author, content);
    }

    void create(Craft craft, User author, String content) {
        backstories.save(new Backstory(craft, author, content));
    }

    @Transactional
    public void update(Long craftId, Long backstoryId, String email, String content) {
        requireOwnBackstory(craftId, backstoryId, email).setContent(content);
    }

    @Transactional
    public void delete(Long craftId, Long backstoryId, String email) {
        backstories.delete(requireOwnBackstory(craftId, backstoryId, email));
    }

    private Backstory requireOwnBackstory(Long craftId, Long backstoryId, String email) {
        User author = requireActiveUser(email);
        requireActiveCraft(craftId);
        Backstory backstory = backstories.findByIdAndCraftId(backstoryId, craftId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Backstory not found"));
        if (!author.getId().equals(backstory.getAuthor().getId())) {
            throw new AccessDeniedException("Only the author can manage this backstory");
        }
        return backstory;
    }

    private Craft requireActiveCraft(Long craftId) {
        return crafts.findActiveById(craftId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Craft not found"));
    }

    private User requireActiveUser(String email) {
        return users.findByEmail(email)
                .filter(user -> user.getStatus() == UserStatus.ACTIVE)
                .orElseThrow(() -> new AccessDeniedException("Active account required"));
    }
}
