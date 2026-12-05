package com.indigenouscraft.service;

import com.indigenouscraft.dto.MetadataRequestForm;
import com.indigenouscraft.entity.MetadataRequest;
import com.indigenouscraft.enums.ReviewStatus;
import com.indigenouscraft.repository.MetadataRequestRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class MetadataRequestService {
    private final MetadataRequestRepository requests;
    private final UserService users;

    public MetadataRequestService(MetadataRequestRepository requests, UserService users) {
        this.requests = requests;
        this.users = users;
    }

    @Transactional
    public void submit(String email, MetadataRequestForm form) {
        requests.save(new MetadataRequest(users.requireActiveAccount(email), form.proposedName().strip(),
                form.description()));
    }

    @Transactional(readOnly = true)
    public List<MetadataRequest> list(ReviewStatus status) {
        return status == null ? requests.findAllByOrderByCreatedAtDescIdDesc()
                : requests.findByStatusOrderByCreatedAtDescIdDesc(status);
    }

    @Transactional
    public void decide(Long id, String email, ReviewStatus decision) {
        var admin = users.requireAdminAccount(email);
        var request = requests.findForDecision(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Request not found"));
        if (request.getStatus() != ReviewStatus.PENDING || decision == ReviewStatus.PENDING) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Only pending requests can be resolved");
        }
        request.decide(decision, admin);
    }
}
