package com.indigenouscraft;

import com.indigenouscraft.entity.Craft;
import com.indigenouscraft.entity.CraftImage;
import com.indigenouscraft.entity.User;
import com.indigenouscraft.enums.UserRole;
import com.indigenouscraft.enums.UserStatus;
import com.indigenouscraft.repository.CraftImageRepository;
import com.indigenouscraft.repository.CraftRepository;
import com.indigenouscraft.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class PublicProfileIntegrationTest {

    @Autowired private MockMvc mvc;
    @Autowired private UserRepository users;
    @Autowired private CraftRepository crafts;
    @Autowired private CraftImageRepository images;
    @Autowired private PasswordEncoder passwordEncoder;

    @Test
    void invalidatesExistingSessionAndRestoresProfileAfterReactivation() throws Exception {
        User publisher = saveUser(UserStatus.ACTIVE);
        User admin = saveUser(UserStatus.ACTIVE);
        admin.setRole(UserRole.ADMIN);
        admin.setPassword(passwordEncoder.encode("test-account-password"));
        users.saveAndFlush(admin);
        publisher.setPassword(passwordEncoder.encode("test-account-password"));
        users.saveAndFlush(publisher);
        Craft craft = saveCraft(publisher, "Persistent craft", true);

        MockHttpSession session = (MockHttpSession) mvc.perform(formLogin().user("email", publisher.getEmail())
                        .password("test-account-password"))
                .andExpect(redirectedUrl("/discovery"))
                .andReturn().getRequest().getSession(false);
        MockHttpSession adminSession = (MockHttpSession) mvc.perform(formLogin().user("email", admin.getEmail())
                        .password("test-account-password"))
                .andExpect(redirectedUrl("/discovery"))
                .andReturn().getRequest().getSession(false);

        mvc.perform(post("/admin/users/{id}/deactivate", publisher.getId())
                        .session(session).with(csrf()))
                .andExpect(status().isForbidden());
        mvc.perform(post("/admin/users/{id}/deactivate", publisher.getId())
                        .session(adminSession).with(csrf()))
                .andExpect(status().isNoContent());
        mvc.perform(get("/crafts/my").session(session))
                .andExpect(redirectedUrl("/login"));
        assertTrue(session.isInvalid());
        mvc.perform(formLogin().user("email", publisher.getEmail()).password("test-account-password"))
                .andExpect(redirectedUrl("/login?error"));

        mvc.perform(post("/admin/users/{id}/reactivate", publisher.getId())
                        .session(adminSession).with(csrf()))
                .andExpect(status().isNoContent());
        mvc.perform(get("/users/{id}", publisher.getId()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Persistent craft")));
        mvc.perform(get("/crafts/{id}", craft.getId()))
                .andExpect(content().string(containsString("Test Publisher")));
        assertEquals(UserRole.USER, users.findById(publisher.getId()).orElseThrow().getRole());

        admin.setRole(UserRole.USER);
        users.saveAndFlush(admin);
        mvc.perform(post("/admin/users/{id}/deactivate", publisher.getId())
                        .session(adminSession).with(csrf()))
                .andExpect(redirectedUrl("/login"));
        assertTrue(adminSession.isInvalid());
    }

    @Test
    void registrationRedirectsToLoginWithOneTimeFeedbackAndCannotAssignPrivilegedRole() throws Exception {
        String email = UUID.randomUUID() + "@example.com";
        String message = "Your account has been created successfully. Please sign in to continue.";

        MockHttpSession session = (MockHttpSession) mvc.perform(post("/register").with(csrf())
                        .param("name", "Test")
                        .param("surname", "Member")
                        .param("email", email)
                        .param("password", "test-account-password")
                        .param("role", "ADMIN"))
                .andExpect(redirectedUrl("/login"))
                .andReturn().getRequest().getSession(false);
        mvc.perform(get("/login").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(message)));
        mvc.perform(get("/login").session(session))
                .andExpect(content().string(not(containsString(message))));

        User registered = users.findByEmail(email).orElseThrow();
        assertEquals(UserRole.USER, registered.getRole());
        assertEquals(UserStatus.ACTIVE, registered.getStatus());
    }

    @Test
    void invalidRegistrationRendersRegisterWithValidationFeedback() throws Exception {
        mvc.perform(post("/register").with(csrf())
                        .param("name", "")
                        .param("surname", "Member")
                        .param("email", "invalid-email")
                        .param("password", "test-account-password"))
                .andExpect(status().isOk())
                .andExpect(view().name("register"))
                .andExpect(content().string(containsString("Name is required.")))
                .andExpect(content().string(containsString("Please enter a valid email address.")));
    }

    @Test
    void pendingAccountCannotSignInOrDisplayItsProfile() throws Exception {
        User publisher = saveUser(UserStatus.PENDING);
        publisher.setPassword(passwordEncoder.encode("test-account-password"));
        users.saveAndFlush(publisher);

        mvc.perform(formLogin().user("email", publisher.getEmail()).password("test-account-password"))
                .andExpect(redirectedUrl("/login?error"));
        mvc.perform(get("/users/{id}", publisher.getId()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Profile unavailable")))
                .andExpect(content().string(not(containsString("Test Publisher"))));
    }

    @Test
    void linksPublicCraftsAndProfilesForGuestsAndRegisteredUsers() throws Exception {
        User publisher = saveUser(UserStatus.ACTIVE);
        Craft publicCraft = saveCraft(publisher, "Public basket", true);
        Craft hiddenCraft = saveCraft(publisher, "Hidden basket", false);
        saveCraft(saveUser(UserStatus.ACTIVE), "Other publisher basket", true);

        mvc.perform(get("/crafts/{id}", publicCraft.getId()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Published by")))
                .andExpect(content().string(containsString("href=\"/users/" + publisher.getId() + "\"")));

        mvc.perform(get("/users/{id}", publisher.getId()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Test Publisher")))
                .andExpect(content().string(containsString("<strong>1</strong> Crafts")))
                .andExpect(content().string(containsString("Public basket")))
                .andExpect(content().string(containsString("href=\"/crafts/" + publicCraft.getId() + "\"")))
                .andExpect(content().string(not(containsString("Hidden basket"))))
                .andExpect(content().string(not(containsString("Other publisher basket"))))
                .andExpect(content().string(not(containsString(publisher.getEmail()))))
                .andExpect(content().string(not(containsString(publisher.getPassword()))));

        mvc.perform(get("/users/{id}", publisher.getId()).with(user(publisher.getEmail())))
                .andExpect(status().isOk());
        mvc.perform(get("/crafts/{id}", hiddenCraft.getId()))
                .andExpect(status().isNotFound());
    }

    @Test
    void showsUnavailableProfileAndKeepsPublicCraftAttribution() throws Exception {
        User publisher = saveUser(UserStatus.DEACTIVATED);
        Craft craft = saveCraft(publisher, "Retained basket", true);

        mvc.perform(get("/users/{id}", publisher.getId()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Profile unavailable")))
                .andExpect(content().string(containsString("This account is currently deactivated.")))
                .andExpect(content().string(containsString("Back to Discovery")))
                .andExpect(content().string(not(containsString("Retained basket"))))
                .andExpect(content().string(not(containsString("Test Publisher"))));

        mvc.perform(get("/crafts/{id}", craft.getId()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Deactivated user")))
                .andExpect(content().string(not(containsString("href=\"/users/" + publisher.getId() + "\""))));

        mvc.perform(get("/crafts/my").with(user(publisher.getEmail())))
                .andExpect(status().is3xxRedirection());
    }

    @Test
    void distinguishesAnEmptyProfileFromAMissingAccount() throws Exception {
        mvc.perform(get("/users/{id}", saveUser(UserStatus.ACTIVE).getId()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("No published crafts yet.")));
        mvc.perform(get("/users/{id}", Long.MAX_VALUE))
                .andExpect(status().isNotFound());
    }

    @Test
    void paginatesPublishedCraftsAndDisplaysOnlyTheFirstImageOnEachCard() throws Exception {
        User publisher = saveUser(UserStatus.ACTIVE);
        Craft oldest = saveCraft(publisher, "Oldest profile craft", true);
        for (int index = 1; index <= 12; index++) {
            saveCraft(publisher, "Newer profile craft " + index, true);
        }
        saveImage(oldest, 2, "/images/second.jpg");
        saveImage(oldest, 1, "/images/first.jpg");

        mvc.perform(get("/users/{id}", publisher.getId()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("?page=1")))
                .andExpect(content().string(not(containsString("Oldest profile craft"))));
        mvc.perform(get("/users/{id}", publisher.getId()).param("page", "1"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Oldest profile craft")))
                .andExpect(content().string(containsString("/images/first.jpg")))
                .andExpect(content().string(not(containsString("/images/second.jpg"))));
    }

    private User saveUser(UserStatus accountStatus) {
        User user = new User();
        user.setName("Test");
        user.setSurname("Publisher");
        user.setEmail(UUID.randomUUID() + "@example.invalid");
        user.setPassword("private-test-password-marker");
        user.setStatus(accountStatus);
        return users.saveAndFlush(user);
    }

    private Craft saveCraft(User publisher, String title, boolean active) {
        Craft craft = new Craft();
        craft.setUser(publisher);
        craft.setTitle(title);
        craft.setDescription("Test description");
        craft.setStatus(active ? com.indigenouscraft.enums.CraftStatus.ACTIVE
                : com.indigenouscraft.enums.CraftStatus.DEACTIVATED);
        return crafts.saveAndFlush(craft);
    }

    private void saveImage(Craft craft, int position, String url) {
        CraftImage image = new CraftImage();
        image.setCraft(craft);
        image.setPosition(position);
        image.setImageUrl(url);
        image.setStorageKey(UUID.randomUUID().toString());
        image.setSizeBytes(1);
        image.setContentType("image/jpeg");
        images.saveAndFlush(image);
    }
}
