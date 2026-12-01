package com.indigenouscraft;

import com.indigenouscraft.entity.FollowId;
import com.indigenouscraft.entity.User;
import com.indigenouscraft.enums.UserStatus;
import com.indigenouscraft.repository.FollowRepository;
import com.indigenouscraft.repository.UserRepository;
import com.indigenouscraft.service.FollowService.FollowCounts;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class FollowIntegrationTest {

    @Autowired private MockMvc mvc;
    @Autowired private UserRepository users;
    @Autowired private FollowRepository follows;

    @Test
    void followsAndUnfollowsDirectionallyAndIdempotently() throws Exception {
        User actor = saveUser(UserStatus.ACTIVE);
        User target = saveUser(UserStatus.ACTIVE);

        mvc.perform(get("/users/{id}", target.getId()).with(user(actor.getEmail())))
                .andExpect(content().string(containsString(">Follow</button>")));
        mvc.perform(get("/users/{id}", target.getId()))
                .andExpect(content().string(not(containsString("data-follow-url="))));
        mvc.perform(get("/users/{id}", actor.getId()).with(user(actor.getEmail())))
                .andExpect(content().string(not(containsString("data-follow-url="))));
        for (int attempt = 0; attempt < 2; attempt++) {
            mvc.perform(post("/users/{id}/follow", target.getId()).with(user(actor.getEmail())).with(csrf())
                            .param("followerId", target.getId().toString()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.following").value(true))
                    .andExpect(jsonPath("$.followerCount").value(1));
        }
        mvc.perform(get("/users/{id}", target.getId()).with(user(actor.getEmail())))
                .andExpect(content().string(containsString(">Unfollow</button>")));
        assertTrue(follows.existsById(new FollowId(actor.getId(), target.getId())));
        assertFalse(follows.existsById(new FollowId(target.getId(), actor.getId())));

        for (int attempt = 0; attempt < 2; attempt++) {
            mvc.perform(delete("/users/{id}/follow", target.getId()).with(user(actor.getEmail())).with(csrf()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.following").value(false))
                    .andExpect(jsonPath("$.followerCount").value(0));
        }
        assertFalse(follows.existsById(new FollowId(actor.getId(), target.getId())));
    }

    @Test
    void rejectsSelfFollowAndInactiveTargets() throws Exception {
        User actor = saveUser(UserStatus.ACTIVE);
        mvc.perform(post("/users/{id}/follow", actor.getId()).with(user(actor.getEmail())).with(csrf()))
                .andExpect(status().isBadRequest());
        for (UserStatus inactive : new UserStatus[]{UserStatus.PENDING, UserStatus.DEACTIVATED}) {
            User target = saveUser(inactive);
            mvc.perform(post("/users/{id}/follow", target.getId()).with(user(actor.getEmail())).with(csrf()))
                    .andExpect(status().isConflict());
        }
    }

    @Test
    void requiresAnActiveAuthenticatedAccountAndCsrf() throws Exception {
        User target = saveUser(UserStatus.ACTIVE);
        mvc.perform(post("/users/{id}/follow", target.getId()).with(csrf()))
                .andExpect(redirectedUrl("/register"));
        mvc.perform(delete("/users/{id}/follow", target.getId()).with(csrf()))
                .andExpect(status().is3xxRedirection());
        User active = saveUser(UserStatus.ACTIVE);
        mvc.perform(post("/users/{id}/follow", target.getId()).with(user(active.getEmail())))
                .andExpect(status().isForbidden());
        for (UserStatus inactive : new UserStatus[]{UserStatus.PENDING, UserStatus.DEACTIVATED}) {
            User actor = saveUser(inactive);
            mvc.perform(post("/users/{id}/follow", target.getId()).with(user(actor.getEmail())).with(csrf()))
                    .andExpect(status().is3xxRedirection());
        }
    }

    @Test
    void countsAndListsExcludeInactiveAccountsUntilReactivation() throws Exception {
        User owner = saveUser(UserStatus.ACTIVE);
        User inbound = saveUser(UserStatus.ACTIVE);
        User outbound = saveUser(UserStatus.ACTIVE);
        User inactive = saveUser(UserStatus.ACTIVE);
        User pending = saveUser(UserStatus.PENDING);
        follows.insertIfAbsent(inbound.getId(), owner.getId());
        follows.insertIfAbsent(owner.getId(), outbound.getId());
        follows.insertIfAbsent(inactive.getId(), owner.getId());
        follows.insertIfAbsent(owner.getId(), inactive.getId());
        follows.insertIfAbsent(pending.getId(), owner.getId());
        follows.insertIfAbsent(owner.getId(), pending.getId());
        inactive.setStatus(UserStatus.DEACTIVATED);
        users.saveAndFlush(inactive);

        mvc.perform(get("/users/{id}", owner.getId()))
                .andExpect(status().isOk())
                .andExpect(model().attribute("followCounts", new FollowCounts(1, 1)))
                .andExpect(content().string(containsString("<strong>0</strong> Crafts")))
                .andExpect(content().string(containsString("href=\"/register\">Follow</a>")))
                .andExpect(content().string(not(containsString("/followers\""))));
        mvc.perform(get("/users/{id}", owner.getId()).with(user(inbound.getEmail())))
                .andExpect(content().string(containsString("href=\"/users/" + owner.getId() + "/followers\"")))
                .andExpect(content().string(containsString("href=\"/users/" + owner.getId() + "/following\"")));

        mvc.perform(get("/users/{id}/followers", owner.getId()))
                .andExpect(status().is3xxRedirection());
        mvc.perform(get("/users/{id}/following", owner.getId()))
                .andExpect(status().is3xxRedirection());
        mvc.perform(get("/users/{id}/followers", inactive.getId()).with(user(inbound.getEmail())))
                .andExpect(status().isNotFound());
        mvc.perform(get("/users/{id}/followers", owner.getId()).with(user(inbound.getEmail())))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(inbound.getSurname())))
                .andExpect(content().string(not(containsString(outbound.getSurname()))))
                .andExpect(content().string(not(containsString(inactive.getSurname()))))
                .andExpect(content().string(not(containsString(pending.getSurname()))));
        mvc.perform(get("/users/{id}/following", owner.getId()).with(user(inbound.getEmail())))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(outbound.getSurname())))
                .andExpect(content().string(not(containsString(inbound.getSurname()))))
                .andExpect(content().string(not(containsString(inactive.getSurname()))))
                .andExpect(content().string(not(containsString(pending.getSurname()))));

        inactive.setStatus(UserStatus.ACTIVE);
        users.saveAndFlush(inactive);
        mvc.perform(get("/users/{id}", owner.getId()))
                .andExpect(model().attribute("followCounts", new FollowCounts(2, 2)));
        mvc.perform(get("/users/{id}/following", owner.getId()).with(user(inbound.getEmail())))
                .andExpect(content().string(containsString(inactive.getSurname())));
    }

    private User saveUser(UserStatus status) {
        User user = new User();
        user.setName("Follow");
        user.setSurname(UUID.randomUUID().toString());
        user.setEmail(UUID.randomUUID() + "@example.invalid");
        user.setPassword("account-test-password");
        user.setStatus(status);
        return users.saveAndFlush(user);
    }
}
