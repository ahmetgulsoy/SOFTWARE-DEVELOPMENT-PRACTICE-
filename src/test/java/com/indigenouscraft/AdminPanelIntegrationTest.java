package com.indigenouscraft;

import com.indigenouscraft.entity.User;
import com.indigenouscraft.enums.UserRole;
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
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AdminPanelIntegrationTest {

    @Autowired private MockMvc mvc;
    @Autowired private UserRepository users;
    @Autowired private PasswordEncoder passwordEncoder;

    @Test
    void adminCanOpenPanelFromDiscoveryAndUseStandardMemberPages() throws Exception {
        MockHttpSession admin = login(UserRole.ADMIN);

        mvc.perform(get("/discovery").session(admin))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("href=\"/admin\"")));
        mvc.perform(get("/crafts/my").session(admin))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("href=\"/admin\"")));
        mvc.perform(get("/admin").session(admin))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Dashboard")))
                .andExpect(content().string(containsString("Reports")))
                .andExpect(content().string(containsString("Metadata Requests")))
                .andExpect(content().string(containsString("Metadata Management")))
                .andExpect(content().string(containsString("href=\"/admin/dashboard\"")))
                .andExpect(content().string(containsString("href=\"/admin/reports\"")))
                .andExpect(content().string(containsString("href=\"/admin/metadata-requests\"")))
                .andExpect(content().string(containsString("href=\"/admin/metadata\"")));
    }

    @Test
    void guestsAndStandardUsersCannotAccessPanelOrSeeItsLink() throws Exception {
        MockHttpSession member = login(UserRole.USER);

        mvc.perform(get("/admin")).andExpect(redirectedUrl("/login"));
        mvc.perform(get("/admin").session(member)).andExpect(status().isForbidden());
        mvc.perform(get("/discovery"))
                .andExpect(content().string(not(containsString("href=\"/admin\""))));
        mvc.perform(get("/discovery").session(member))
                .andExpect(content().string(not(containsString("href=\"/admin\""))));
        mvc.perform(get("/crafts/my").session(member))
                .andExpect(content().string(not(containsString("href=\"/admin\""))));
    }

    private MockHttpSession login(UserRole role) throws Exception {
        String password = "panel-test-password";
        User account = new User();
        account.setName("Panel");
        account.setSurname("Tester");
        account.setEmail(UUID.randomUUID() + "@example.invalid");
        account.setRole(role);
        account.setPassword(passwordEncoder.encode(password));
        users.saveAndFlush(account);

        return (MockHttpSession) mvc.perform(formLogin().user("email", account.getEmail()).password(password))
                .andExpect(redirectedUrl("/discovery"))
                .andReturn().getRequest().getSession(false);
    }
}
