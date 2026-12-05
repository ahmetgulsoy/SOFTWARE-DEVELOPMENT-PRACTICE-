package com.indigenouscraft;

import com.indigenouscraft.entity.Backstory;
import com.indigenouscraft.entity.Craft;
import com.indigenouscraft.entity.CraftImage;
import com.indigenouscraft.entity.User;
import com.indigenouscraft.enums.CraftStatus;
import com.indigenouscraft.enums.UserRole;
import com.indigenouscraft.repository.BackstoryRepository;
import com.indigenouscraft.repository.CraftImageRepository;
import com.indigenouscraft.repository.CraftRepository;
import com.indigenouscraft.repository.UserRepository;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import javax.sql.DataSource;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "craft.origin.reverse-url=http://127.0.0.1:1/reverse")
@AutoConfigureMockMvc
class CraftModerationIntegrationTest {
    @Autowired private MockMvc mvc;
    @Autowired private UserRepository users;
    @Autowired private CraftRepository crafts;
    @Autowired private CraftImageRepository images;
    @Autowired private BackstoryRepository backstories;
    @Autowired private DataSource dataSource;

    @Test
    @Transactional
    void suspensionIsReadOnlyForOwnerAndRetainsRelatedContent() throws Exception {
        var ownerAccount = saveUser(UserRole.USER);
        var owner = user(ownerAccount.getEmail());
        var admin = user(saveUser(UserRole.ADMIN).getEmail()).roles("ADMIN");
        var craft = new Craft();
        craft.setUser(ownerAccount);
        craft.setTitle("Suspension test basket");
        craft.setDescription("Description");
        craft.setLatitude(41.0);
        craft.setLongitude(29.0);
        Long id = crafts.saveAndFlush(craft).getId();
        var image = new CraftImage();
        image.setCraft(craft);
        image.setImageUrl("/images/retained.jpg");
        image.setStorageKey("retained-test");
        image.setPosition(1);
        image.setSizeBytes(1);
        image.setContentType("image/jpeg");
        images.saveAndFlush(image);
        backstories.saveAndFlush(new Backstory(craft, ownerAccount, "Retained narrative"));

        String url = "/crafts/" + id;
        String review = "/admin" + url;
        mvc.perform(post(url + "/deactivate").with(owner).with(csrf())).andExpect(status().is3xxRedirection());
        assertThat(craft.getStatus()).isEqualTo(CraftStatus.DEACTIVATED);
        mvc.perform(get(url + "/edit").with(owner)).andExpect(status().isOk());
        mvc.perform(post(url + "/reactivate").with(owner).with(csrf())).andExpect(status().is3xxRedirection());
        mvc.perform(post(url + "/deactivate").with(owner).with(csrf())).andExpect(status().is3xxRedirection());
        mvc.perform(post(review + "/suspend").with(owner).with(csrf())).andExpect(status().isForbidden());
        mvc.perform(post(review + "/suspend").with(admin).with(csrf())).andExpect(redirectedUrl(review));
        assertThat(craft.getStatus()).isEqualTo(CraftStatus.SUSPENDED);

        mvc.perform(get(url)).andExpect(status().isNotFound());
        mvc.perform(get(url + "/origin")).andExpect(status().isNotFound());
        mvc.perform(get(url).with(owner)).andExpect(status().isOk())
                .andExpect(content().string(containsString("read-only mode")))
                .andExpect(content().string(containsString("Retained narrative")))
                .andExpect(content().string(containsString("data-craft-origin=\"" + url + "/origin\"")))
                .andExpect(content().string(not(containsString("Latitude:"))));
        mvc.perform(get(url + "/origin").with(owner)).andExpect(status().isNoContent());
        mvc.perform(get(review + "/origin").with(owner)).andExpect(status().isForbidden());
        mvc.perform(get(review + "/origin").with(admin)).andExpect(status().isNoContent());
        mvc.perform(get("/crafts/my").with(owner)).andExpect(status().isOk())
                .andExpect(content().string(containsString("SUSPENDED")))
                .andExpect(content().string(not(containsString(url + "/reactivate"))));
        mvc.perform(get(url + "/edit").with(owner)).andExpect(status().isForbidden());
        mvc.perform(post(url).with(owner).with(csrf()).param("title", "Changed")).andExpect(status().isForbidden());
        mvc.perform(post(url + "/reactivate").with(owner).with(csrf())).andExpect(status().isForbidden());
        mvc.perform(post(url + "/images/" + image.getId() + "/delete").with(owner).with(csrf()))
                .andExpect(status().isForbidden());
        mvc.perform(multipart(url + "/images").file(new MockMultipartFile("files", new byte[]{1}))
                        .with(owner).with(csrf())).andExpect(status().isForbidden());
        mvc.perform(post(url + "/parts/1/images/1/delete").with(owner).with(csrf()))
                .andExpect(status().isForbidden());
        mvc.perform(get("/discovery").param("q", craft.getTitle()))
                .andExpect(content().string(not(containsString("href=\"" + url + "\""))));
        mvc.perform(get("/discovery/map/crafts").param("q", craft.getTitle()).param("south", "40")
                        .param("north", "42").param("west", "28").param("east", "30"))
                .andExpect(jsonPath("$.totalCount").value(0));
        mvc.perform(get("/users/{id}", ownerAccount.getId()))
                .andExpect(content().string(not(containsString(craft.getTitle()))));
        mvc.perform(get(review).with(admin)).andExpect(status().isOk());
        mvc.perform(post(review + "/reactivate").with(admin).with(csrf())).andExpect(redirectedUrl(review));
        assertThat(craft.getStatus()).isEqualTo(CraftStatus.ACTIVE);
        mvc.perform(get(url)).andExpect(status().isOk());
        assertThat(images.findById(image.getId())).isPresent();
        assertThat(backstories.findAllByCraftIdOrderByCreatedAtDescIdDesc(id)).hasSize(1);

        String account = "/admin/users/" + ownerAccount.getId();
        mvc.perform(post(account + "/deactivate").with(admin).with(csrf()).param("returnToProfile", "true"))
                .andExpect(redirectedUrl(account));
        mvc.perform(get(account).with(admin)).andExpect(status().isOk())
                .andExpect(content().string(containsString("DEACTIVATED")))
                .andExpect(content().string(containsString(craft.getTitle())));
    }

    @Test
    void migratesBothLegacyCraftStatesAndDropsTheBoolean() throws Exception {
        String schema = "craft_state_test_" + UUID.randomUUID().toString().replace("-", "");
        try {
            Flyway.configure().dataSource(dataSource).defaultSchema(schema).target("10").load().migrate();
            try (var connection = dataSource.getConnection(); var sql = connection.createStatement()) {
                sql.executeUpdate("INSERT INTO " + schema + ".users (id, name, surname, email, password, created_at)"
                        + " VALUES (201, 'Legacy', 'Owner', 'legacy@example.invalid', 'unused', CURRENT_TIMESTAMP)");
                sql.executeUpdate("INSERT INTO " + schema + ".craft (title, description, user_id, created_at, is_active)"
                        + " VALUES ('Open craft', 'Original content', 201, CURRENT_TIMESTAMP, TRUE),"
                        + " ('Hidden craft', 'Original content', 201, CURRENT_TIMESTAMP, FALSE)");
            }
            Flyway.configure().dataSource(dataSource).defaultSchema(schema).target("11").load().migrate();
            try (var connection = dataSource.getConnection(); var sql = connection.createStatement();
                 var crafts = sql.executeQuery("SELECT * FROM " + schema + ".craft ORDER BY id")) {
                assertThat(crafts.next()).isTrue();
                assertThat(crafts.getString("status")).isEqualTo("ACTIVE");
                assertThat(crafts.getString("description")).isEqualTo("Original content");
                assertThat(crafts.next()).isTrue();
                assertThat(crafts.getString("status")).isEqualTo("DEACTIVATED");
                assertThat(crafts.next()).isFalse();
                try (var columns = connection.getMetaData().getColumns(null, schema, "craft", "is_active")) {
                    assertThat(columns.next()).isFalse();
                }
            }
        } finally {
            try (var connection = dataSource.getConnection(); var sql = connection.createStatement()) {
                sql.execute("DROP SCHEMA IF EXISTS " + schema + " CASCADE");
            }
        }
    }

    private User saveUser(UserRole role) {
        var account = new User();
        account.setName("Craft");
        account.setSurname("Moderator");
        account.setEmail(UUID.randomUUID() + "@example.invalid");
        account.setRole(role);
        account.setPassword("unused");
        return users.saveAndFlush(account);
    }
}
