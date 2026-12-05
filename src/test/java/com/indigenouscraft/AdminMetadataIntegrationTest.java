package com.indigenouscraft;

import com.indigenouscraft.entity.User;
import com.indigenouscraft.enums.ApplicableLevel;
import com.indigenouscraft.enums.UserRole;
import com.indigenouscraft.repository.AttributeDefinitionRepository;
import com.indigenouscraft.repository.AttributeOptionRepository;
import com.indigenouscraft.repository.CategoryRepository;
import com.indigenouscraft.repository.UserRepository;
import com.indigenouscraft.service.AttributeDefinitionService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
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
class AdminMetadataIntegrationTest {
    @Autowired private MockMvc mvc;
    @Autowired private UserRepository users;
    @Autowired private CategoryRepository categories;
    @Autowired private AttributeDefinitionRepository definitions;
    @Autowired private AttributeOptionRepository options;
    @Autowired private AttributeDefinitionService attributes;
    @Autowired private JdbcTemplate jdbc;

    @Test
    void propertyChangesAreAvailableThroughDynamicMetadata() throws Exception {
        var admin = new User();
        admin.setName("Metadata");
        admin.setSurname("Admin");
        admin.setEmail(UUID.randomUUID() + "@example.invalid");
        admin.setPassword("unused");
        admin.setRole(UserRole.ADMIN);
        users.saveAndFlush(admin);
        var principal = user(admin.getEmail()).roles("ADMIN");
        var selectedCategories = categories.findAll();
        Long first = selectedCategories.get(0).getId();
        Long second = selectedCategories.get(1).getId();

        mvc.perform(get("/admin/metadata").with(principal)).andExpect(status().isOk());
        var created = mvc.perform(post("/admin/metadata/properties").with(principal).with(csrf())
                        .param("name", "Fiber origin test").param("type", "CHOICE")
                        .param("applicableLevel", "BOTH").param("categoryIds", first.toString())
                        .param("options[0].value", "Forest").param("options[0].description", "Original description"))
                .andExpect(flash().attribute("success", "Property created.")).andReturn();
        String propertyUrl = created.getResponse().getRedirectedUrl();
        Long id = Long.valueOf(propertyUrl.substring(propertyUrl.lastIndexOf('/') + 1));
        assertThat(attributes.getAttributes(List.of(), ApplicableLevel.CRAFT))
                .noneMatch(property -> property.getId().equals(id));
        assertThat(attributes.getAttributes(List.of(first), ApplicableLevel.CRAFT))
                .anyMatch(property -> property.getId().equals(id));
        mvc.perform(get(propertyUrl).with(principal)).andExpect(status().isOk());

        for (int index = 0; index < 2; index++) {
            mvc.perform(post(propertyUrl + "/categories").with(principal).with(csrf())
                            .param("categoryId", second.toString()))
                    .andExpect(redirectedUrl(propertyUrl));
        }
        assertThat(attributes.getAttributes(List.of(second), ApplicableLevel.PART))
                .filteredOn(property -> property.getId().equals(id)).hasSize(1);
        var initial = options.findByAttribute_IdAndActiveTrue(id).getFirst();
        Long craftId = jdbc.queryForObject("""
                INSERT INTO craft (title, description, user_id, created_at)
                VALUES ('Metadata fixture', 'Description', ?, CURRENT_TIMESTAMP) RETURNING id
                """, Long.class, admin.getId());
        Long partId = jdbc.queryForObject("""
                INSERT INTO craft_part (craft_id, name, created_at)
                VALUES (?, 'Handle', CURRENT_TIMESTAMP) RETURNING id
                """, Long.class, craftId);
        jdbc.update("INSERT INTO craft_category (craft_id, category_id) VALUES (?, ?)", craftId, first);
        jdbc.update("""
                INSERT INTO craft_attribute_value (craft_id, attribute_id, option_id, created_at)
                VALUES (?, ?, ?, CURRENT_TIMESTAMP)
                """, craftId, id, initial.getId());
        jdbc.update("""
                INSERT INTO part_property (craft_part_id, attribute_id, option_id, created_at)
                VALUES (?, ?, ?, CURRENT_TIMESTAMP)
                """, partId, id, initial.getId());

        mvc.perform(post(propertyUrl + "/name").with(principal).with(csrf()).param("name", "Fiber origin renamed"))
                .andExpect(redirectedUrl(propertyUrl));
        assertThat(definitions.findById(id).orElseThrow().getName()).isEqualTo("Fiber origin renamed");

        mvc.perform(post(propertyUrl + "/options/" + initial.getId() + "/description").with(principal).with(csrf())
                        .param("description", "Revised description"))
                .andExpect(redirectedUrl(propertyUrl));
        assertThat(initial.getValue()).isEqualTo("Forest");
        assertThat(initial.getDescription()).isEqualTo("Revised description");
        var detail = mvc.perform(get("/crafts/{id}", craftId)).andExpect(status().isOk())
                .andExpect(content().string(containsString("Fiber origin renamed")))
                .andExpect(content().string(not(containsString("data-craft-origin"))))
                .andReturn().getResponse().getContentAsString();
        assertThat(detail.split("data-property-description=\"Revised description\"", -1)).hasSize(3);
        assertThat(jdbc.queryForObject("SELECT option_id FROM craft_attribute_value WHERE craft_id = ?", Long.class, craftId))
                .isEqualTo(initial.getId());
        assertThat(jdbc.queryForObject("SELECT option_id FROM part_property WHERE craft_part_id = ?", Long.class, partId))
                .isEqualTo(initial.getId());
        mvc.perform(post(propertyUrl + "/options").with(principal).with(csrf()).param("value", "Farm"))
                .andExpect(flash().attribute("success", "Option added."));
        assertThat(options.findByAttribute_IdAndActiveTrue(id)).hasSize(2);
        mvc.perform(post(propertyUrl + "/delete").with(principal).with(csrf())).andExpect(status().isNotFound());
    }
}
