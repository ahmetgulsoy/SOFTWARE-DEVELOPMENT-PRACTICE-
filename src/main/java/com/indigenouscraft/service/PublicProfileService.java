package com.indigenouscraft.service;

import com.indigenouscraft.dto.CraftCardResponse;
import com.indigenouscraft.dto.PublicUserReference;
import com.indigenouscraft.enums.UserStatus;
import com.indigenouscraft.repository.CraftSearchRepository;
import com.indigenouscraft.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class PublicProfileService {

    private static final int PAGE_SIZE = 12;
    private final UserRepository userRepository;
    private final CraftSearchRepository craftSearchRepository;

    public PublicProfileService(UserRepository userRepository, CraftSearchRepository craftSearchRepository) {
        this.userRepository = userRepository;
        this.craftSearchRepository = craftSearchRepository;
    }

    @Transactional(readOnly = true)
    public Profile getProfile(Long id, int page) {
        UserRepository.PublicAccount account = userRepository.findProjectedById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Profile not found"));
        if (account.getStatus() != UserStatus.ACTIVE) {
            return new Profile(null, Page.empty(), account.getStatus() == UserStatus.DEACTIVATED);
        }

        PublicUserReference user = PublicUserReference.from(
                account.getId(), account.getName(), account.getSurname(), account.getStatus());
        int pageNumber = Math.clamp(page, 0, Integer.MAX_VALUE / PAGE_SIZE);
        Page<CraftCardResponse> crafts = craftSearchRepository.findPublishedBy(
                id, PageRequest.of(pageNumber, PAGE_SIZE));
        return new Profile(user, crafts, false);
    }

    public record Profile(PublicUserReference user, Page<CraftCardResponse> crafts, boolean deactivated) {
    }
}
