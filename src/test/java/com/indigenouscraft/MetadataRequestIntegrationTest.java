package com.indigenouscraft;

import com.indigenouscraft.entity.User;
import com.indigenouscraft.enums.ReviewStatus;
import com.indigenouscraft.enums.UserRole;
import com.indigenouscraft.repository.AttributeDefinitionRepository;
import com.indigenouscraft.repository.MetadataRequestRepository;
import com.indigenouscraft.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class MetadataRequestIntegrationTest {
    @Autowired private MockMvc mvc;
    @Autowired private UserRepository users;
    @Autowired private MetadataRequestRepository requests;
    @Autowired private AttributeDefinitionRepository definitions;

    @Test
    void modalRequestUsesStandaloneRouteWithValidationAndCsrf() throws Exception {
        var member = user(saveUser(UserRole.USER).getEmail());
        var admin = user(saveUser(UserRole.ADMIN).getEmail()).roles("ADMIN");
        String path = "/metadata-requests/new";

        mvc.perform(get("/crafts/new").with(member))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Request a new property")))
                .andExpect(content().string(containsString("id=\"property-request-modal\"")))
                .andExpect(content().string(containsString("id=\"part-property-request-trigger\"")))
                .andExpect(content().string(not(containsString("Request a Property"))));
        mvc.perform(post(path).with(member).header("X-Modal-Submission", "true"))
                .andExpect(status().isForbidden());
        mvc.perform(post(path).with(csrf()).header("X-Modal-Submission", "true"))
                .andExpect(redirectedUrl("/login"));
        mvc.perform(post(path).with(member).with(csrf()).header("X-Modal-Submission", "true")
                        .param("proposedName", "Fiber finish").param("description", " "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Enter a description."));
        mvc.perform(post(path).with(member).with(csrf()).header("X-Modal-Submission", "true")
                        .param("proposedName", "Fiber finish").param("description", "Finish applied to the fiber"))
                .andExpect(status().isNoContent());
        mvc.perform(get("/admin/metadata-requests").with(admin).param("status", "PENDING"))
                .andExpect(status().isOk()).andExpect(content().string(containsString("Fiber finish")));
    }

    @Test
    void onlyAdminsResolvePendingRequestsWithoutChangingMetadata() throws Exception {
        var member = user(saveUser(UserRole.USER).getEmail());
        var administrator = saveUser(UserRole.ADMIN);
        var admin = user(administrator.getEmail()).roles("ADMIN");
        long originalDefinitions = definitions.count();
        mvc.perform(get("/metadata-requests/new").with(member)).andExpect(status().isOk());
        mvc.perform(post("/metadata-requests/new").with(csrf()).param("proposedName", "Fiber"))
                .andExpect(redirectedUrl("/login"));
        for (String name : new String[]{"Fiber origin", "Fiber age"}) {
            mvc.perform(post("/metadata-requests/new").with(member).with(csrf())
                            .param("proposedName", name).param("description", "Both Crafts and Parts"))
                    .andExpect(redirectedUrl("/metadata-requests/new"));
        }
        var pending = requests.findByStatusOrderByCreatedAtDescIdDesc(ReviewStatus.PENDING);
        assertThat(pending).hasSize(2);
        var first = pending.getFirst();
        var last = pending.getLast();
        mvc.perform(get("/admin/metadata-requests").with(admin).param("status", "PENDING"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Fiber origin")));
        mvc.perform(post("/admin/metadata-requests/{id}/accept", first.getId()).with(member).with(csrf()))
                .andExpect(status().isForbidden());
        mvc.perform(post("/admin/metadata-requests/{id}/accept", first.getId()).with(admin).with(csrf()))
                .andExpect(redirectedUrl("/admin/metadata-requests"));
        mvc.perform(post("/admin/metadata-requests/{id}/reject", last.getId()).with(admin).with(csrf()))
                .andExpect(redirectedUrl("/admin/metadata-requests"));
        assertThat(first.getStatus()).isEqualTo(ReviewStatus.ACCEPTED);
        assertThat(last.getStatus()).isEqualTo(ReviewStatus.REJECTED);
        assertThat(first.getDecidedBy().getId()).isEqualTo(administrator.getId());
        assertThat(last.getDecidedAt()).isNotNull();
        mvc.perform(post("/admin/metadata-requests/{id}/reject", first.getId()).with(admin).with(csrf()))
                .andExpect(status().isConflict());
        assertThat(definitions.count()).isEqualTo(originalDefinitions);
    }

    private User saveUser(UserRole role) {
        var account = new User();
        account.setName("Request");
        account.setSurname("Tester");
        account.setEmail(UUID.randomUUID() + "@example.invalid");
        account.setRole(role);
        account.setPassword("unused");
        return users.saveAndFlush(account);
    }
}
