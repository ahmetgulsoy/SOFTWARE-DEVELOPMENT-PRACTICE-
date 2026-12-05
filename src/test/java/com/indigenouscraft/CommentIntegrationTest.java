package com.indigenouscraft;

import com.indigenouscraft.entity.Craft;
import com.indigenouscraft.entity.User;
import com.indigenouscraft.enums.UserRole;
import com.indigenouscraft.repository.CommentRepository;
import com.indigenouscraft.repository.CraftRepository;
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
class CommentIntegrationTest {
    @Autowired private MockMvc mvc;
    @Autowired private UserRepository users;
    @Autowired private CraftRepository crafts;
    @Autowired private CommentRepository comments;

    @Test
    void commentsAreEditableOnlyByAuthorAndSoftDeletedOnlyByAdmin() throws Exception {
        var owner = saveUser(UserRole.USER);
        var author = user(saveUser(UserRole.USER).getEmail());
        var other = user(owner.getEmail());
        var admin = user(saveUser(UserRole.ADMIN).getEmail()).roles("ADMIN");
        var craft = new Craft();
        craft.setUser(owner);
        craft.setTitle("Comment test basket");
        craft.setDescription("Basket description");
        Long id = crafts.saveAndFlush(craft).getId();
        String craftUrl = "/crafts/" + id;
        mvc.perform(post(craftUrl + "/comments").with(csrf()).param("content", "Guest post"))
                .andExpect(redirectedUrl("/login"));
        mvc.perform(post(craftUrl + "/comments").with(author).with(csrf()).param("content", "Original comment"))
                .andExpect(redirectedUrl(craftUrl + "#comments"));
        var comment = comments.findByCraftIdAndDeletedAtIsNullOrderByCreatedAtDescIdDesc(id).getFirst();
        String commentUrl = craftUrl + "/comments/" + comment.getId();
        mvc.perform(post(commentUrl).with(other).with(csrf()).param("content", "Changed by someone else"))
                .andExpect(status().isForbidden());
        mvc.perform(post(commentUrl).with(author).with(csrf()).param("content", "Edited comment"))
                .andExpect(redirectedUrl(craftUrl + "#comments"));
        assertThat(comment.getEditedAt()).isNotNull();
        mvc.perform(get(craftUrl)).andExpect(status().isOk())
                .andExpect(content().string(containsString("Edited comment")));
        String delete = "/admin" + commentUrl + "/delete";
        mvc.perform(post(delete).with(author).with(csrf())).andExpect(status().isForbidden());
        mvc.perform(post(delete).with(admin)).andExpect(status().isForbidden());
        mvc.perform(post(delete).with(admin).with(csrf())).andExpect(redirectedUrl(craftUrl + "#comments"));
        mvc.perform(get(craftUrl)).andExpect(status().isOk())
                .andExpect(content().string(not(containsString("Edited comment"))));
        assertThat(comments.findById(comment.getId()).orElseThrow().getDeletedAt()).isNotNull();
        mvc.perform(post(commentUrl).with(author).with(csrf()).param("content", "Restoration attempt"))
                .andExpect(status().isNotFound());
    }

    private User saveUser(UserRole role) {
        var account = new User();
        account.setName("Comment");
        account.setSurname("Tester");
        account.setEmail(UUID.randomUUID() + "@example.invalid");
        account.setRole(role);
        account.setPassword("unused");
        return users.saveAndFlush(account);
    }
}
