package com.indigenouscraft;

import com.indigenouscraft.entity.Backstory;
import com.indigenouscraft.entity.Craft;
import com.indigenouscraft.entity.CraftImage;
import com.indigenouscraft.entity.User;
import com.indigenouscraft.enums.UserStatus;
import com.indigenouscraft.repository.BackstoryRepository;
import com.indigenouscraft.repository.CraftImageRepository;
import com.indigenouscraft.repository.CraftRepository;
import com.indigenouscraft.repository.UserRepository;
import com.indigenouscraft.service.CraftDiscoveryService;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.matchesPattern;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class BackstoryIntegrationTest {

    @Autowired private MockMvc mvc;
    @Autowired private UserRepository users;
    @Autowired private CraftRepository crafts;
    @Autowired private CraftImageRepository images;
    @Autowired private BackstoryRepository backstories;
    @Autowired private CraftDiscoveryService discovery;
    @Autowired private EntityManager entityManager;

    @Test
    void createsCraftWithAnInitialBackstoryThatTheOwnerCanManage() throws Exception {
        User owner = saveUser("Owner");
        mvc.perform(get("/crafts/new").with(user(owner.getEmail())))
                .andExpect(status().isOk())
                .andExpect(content().string(matchesPattern(
                        "(?s).*<form[^>]*id=\"craft-create-form\"[^>]*>.*?"
                                + "<textarea(?![^>]*\\brequired\\b)[^>]*name=\"backstory\"[^>]*>.*")));

        String initialStory = "Woven using reeds from the river.\nThe pattern was taught by my grandmother.";
        mvc.perform(multipart("/crafts").with(user(owner.getEmail())).with(csrf())
                        .param("title", "Basket").param("description", "A description")
                        .param("backstory", initialStory))
                .andExpect(status().is3xxRedirection());

        Long id = crafts.findAllByUser_Id(owner.getId()).getFirst().getId();
        entityManager.flush();
        entityManager.clear();
        List<Backstory> saved = backstories.findAllByCraftIdOrderByCreatedAtDescIdDesc(id);
        assertThat(saved).singleElement().satisfies(story -> {
            assertThat(story.getAuthor().getId()).isEqualTo(owner.getId());
            assertThat(story.getContent()).isEqualTo(initialStory);
        });
        mvc.perform(get("/crafts/{id}", id))
                .andExpect(content().string(containsString(initialStory)));
        mvc.perform(get("/crafts/{id}/edit", id).with(user(owner.getEmail())))
                .andExpect(content().string(containsString(initialStory)));

        String path = "/crafts/" + id + "/backstories/" + saved.getFirst().getId();
        mvc.perform(post(path).with(user(owner.getEmail())).with(csrf())
                        .param("returnToEdit", "true").param("content", "Updated story"))
                .andExpect(redirectedUrl("/crafts/" + id + "/edit#backstories"));
        assertThat(saved.getFirst().getContent()).isEqualTo("Updated story");
        mvc.perform(post(path + "/delete").with(user(owner.getEmail())).with(csrf())
                        .param("returnToEdit", "true"))
                .andExpect(redirectedUrl("/crafts/" + id + "/edit#backstories"));
        assertThat(backstories.findAllByCraftIdOrderByCreatedAtDescIdDesc(id)).isEmpty();
    }

    @Test
    void createsCraftWithoutSavingBlankBackstoryText() throws Exception {
        User owner = saveUser("Owner");
        for (String blank : List.of("", " \t\n ")) {
            mvc.perform(post("/crafts").with(user(owner.getEmail())).with(csrf())
                            .param("title", "Basket").param("description", "A description")
                            .param("backstory", blank))
                    .andExpect(status().is3xxRedirection());
        }
        assertThat(crafts.findAllByUser_Id(owner.getId())).hasSize(2).allSatisfy(craft ->
                assertThat(backstories.findAllByCraftIdOrderByCreatedAtDescIdDesc(craft.getId())).isEmpty());
    }

    @Test
    void createsCraftWithoutBackstoryAndPreservesContributionsAndImagesWhenEditing() throws Exception {
        User owner = saveUser("Owner");
        User contributor = saveUser("Contributor");
        mvc.perform(post("/crafts").with(user(owner.getEmail())).with(csrf())
                        .param("title", "Basket").param("description", "A description"))
                .andExpect(status().is3xxRedirection());
        Craft craft = crafts.findAllByUser_Id(owner.getId()).getFirst();
        Long id = craft.getId();
        assertThat(backstories.findAllByCraftIdOrderByCreatedAtDescIdDesc(id)).isEmpty();
        mvc.perform(get("/crafts/{id}", id))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("No backstories yet.")));

        addBackstory(id, owner, "Owner story");
        addBackstory(id, contributor, "First community story");
        addBackstory(id, contributor, "Second community story");
        CraftImage image = new CraftImage();
        image.setCraft(craft);
        image.setPosition(1);
        image.setImageUrl("/images/basket.jpg");
        image.setStorageKey("basket-key");
        image.setSizeBytes(1);
        image.setContentType("image/jpeg");
        images.saveAndFlush(image);

        mvc.perform(get("/crafts/{id}/edit", id).with(user(owner.getEmail())))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("First community story")))
                .andExpect(content().string(containsString("+ Add Backstory")))
                .andExpect(content().string(containsString("name=\"returnToEdit\" value=\"true\"")))
                .andExpect(content().string(not(containsString("name=\"backstory\""))));
        mvc.perform(post("/crafts/{id}/backstories", id).with(user(owner.getEmail())).with(csrf())
                        .param("returnToEdit", "true").param("content", "Added while editing"))
                .andExpect(redirectedUrl("/crafts/" + id + "/edit#backstories"));
        mvc.perform(get("/crafts/{id}/edit", id).with(user(owner.getEmail())))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Added while editing")));
        mvc.perform(post("/crafts/{id}", id).with(user(owner.getEmail())).with(csrf())
                        .param("title", "Edited basket").param("description", "Edited description")
                        .param("backstory", "Legacy field cannot replace the stories"))
                .andExpect(redirectedUrl("/crafts/my"));
        entityManager.flush();
        entityManager.clear();

        assertThat(backstories.findAllByCraftIdOrderByCreatedAtDescIdDesc(id))
                .extracting(Backstory::getContent)
                .containsExactlyInAnyOrder("Owner story", "First community story", "Second community story",
                        "Added while editing");
        mvc.perform(get("/crafts/{id}", id))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Edited basket")))
                .andExpect(content().string(containsString("/images/basket.jpg")))
                .andExpect(content().string(containsString("Contributor Test")))
                .andExpect(content().string(containsString("Second community story")))
                .andExpect(content().string(containsString("Backstories (4)")))
                .andExpect(content().string(containsString("Craft Owner")))
                .andExpect(content().string(containsString(">CT</span>")))
                .andExpect(content().string(not(containsString("+ Add Backstory"))))
                .andExpect(content().string(not(containsString("Edit backstory"))));
    }

    @Test
    void requiresAuthenticationAndCsrfAndRejectsMissingCraftAndBlankContent() throws Exception {
        User owner = saveUser("Owner");
        Long id = saveCraft(owner, true).getId();
        mvc.perform(post("/crafts/{id}/backstories", id).with(csrf()).param("content", "Guest text"))
                .andExpect(redirectedUrl("/login"));
        mvc.perform(post("/crafts/{id}/backstories", id).with(user(owner.getEmail()))
                        .param("content", "Missing token"))
                .andExpect(status().isForbidden());
        for (String blank : List.of("", " \t\n ")) {
            mvc.perform(post("/crafts/{id}/backstories", id).with(user(owner.getEmail())).with(csrf())
                            .param("content", blank))
                    .andExpect(flash().attribute("backstoryError", "Enter a backstory."))
                    .andExpect(flash().attribute("backstoryDraft", blank));
        }
        assertThat(backstories.findAllByCraftIdOrderByCreatedAtDescIdDesc(id)).isEmpty();
        mvc.perform(post("/crafts/{id}/backstories", Long.MAX_VALUE).with(user(owner.getEmail())).with(csrf())
                        .param("content", "Story"))
                .andExpect(status().isNotFound());
    }

    @Test
    void allowsOnlyTheAuthorToEditAndDeleteWithinTheAssociatedCraft() throws Exception {
        User owner = saveUser("Owner");
        User author = saveUser("Contributor");
        Craft craft = saveCraft(owner, true);
        Craft otherCraft = saveCraft(owner, true);
        Backstory story = backstories.saveAndFlush(new Backstory(craft, author, "Original"));
        String path = "/crafts/" + craft.getId() + "/backstories/" + story.getId();
        mvc.perform(post(path).with(user(owner.getEmail())).with(csrf()).param("content", "Overwrite"))
                .andExpect(status().isForbidden());
        mvc.perform(post(path + "/delete").with(user(owner.getEmail())).with(csrf()))
                .andExpect(status().isForbidden());
        mvc.perform(post("/crafts/{craftId}/backstories/{id}/delete", otherCraft.getId(), story.getId())
                        .with(user(author.getEmail())).with(csrf()))
                .andExpect(status().isNotFound());
        mvc.perform(post(path).with(user(author.getEmail())).with(csrf()).param("content", " \t"))
                .andExpect(flash().attribute("backstoryError", "Enter a backstory."));
        assertThat(story.getContent()).isEqualTo("Original");
        mvc.perform(post(path).with(user(author.getEmail())).with(csrf()).param("content", "Updated"))
                .andExpect(redirectedUrl("/crafts/" + craft.getId() + "#backstories"));
        entityManager.flush();
        assertThat(backstories.findById(story.getId()).orElseThrow().getContent()).isEqualTo("Updated");
        mvc.perform(post(path + "/delete").with(user(author.getEmail())).with(csrf()))
                .andExpect(redirectedUrl("/crafts/" + craft.getId() + "#backstories"));
        entityManager.flush();
        assertThat(backstories.findById(story.getId())).isEmpty();
    }

    @Test
    void searchesAllBackstoriesWithoutDuplicatesInGridOrMapIncludingDeactivatedAuthors() throws Exception {
        User owner = saveUser("Owner");
        User author = saveUser("Contributor");
        Craft craft = saveCraft(owner, true);
        Craft inactive = saveCraft(owner, false);
        String keyword = "woven_" + UUID.randomUUID();
        addBackstory(craft.getId(), author, keyword + " first");
        addBackstory(craft.getId(), author, keyword + " second");
        backstories.saveAndFlush(new Backstory(inactive, author, keyword + " hidden"));
        author.setStatus(UserStatus.DEACTIVATED);
        users.saveAndFlush(author);
        entityManager.clear();

        String search = keyword.toUpperCase(java.util.Locale.ROOT);
        var page = discovery.search(search, List.of(), Map.of(), Map.of(), 0);
        assertThat(page.getTotalElements()).isEqualTo(1);
        assertThat(page.getContent()).hasSize(1);
        mvc.perform(get("/discovery/map/crafts").param("q", search)
                        .param("south", "36").param("north", "43")
                        .param("west", "26").param("east", "46"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalCount").value(1))
                .andExpect(jsonPath("$.markers.length()").value(1))
                .andExpect(jsonPath("$.markers[0].craftId").value(craft.getId()));
        mvc.perform(get("/crafts/{id}", craft.getId()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(keyword + " second")));
        mvc.perform(get("/crafts/{id}", inactive.getId())).andExpect(status().isNotFound());
    }

    private void addBackstory(Long craftId, User author, String text) throws Exception {
        mvc.perform(post("/crafts/{id}/backstories", craftId).with(user(author.getEmail())).with(csrf())
                        .param("content", text))
                .andExpect(redirectedUrl("/crafts/" + craftId + "#backstories"));
    }

    private User saveUser(String name) {
        User user = new User();
        user.setName(name);
        user.setSurname("Test");
        user.setEmail(UUID.randomUUID() + "@example.invalid");
        user.setPassword("unused");
        return users.saveAndFlush(user);
    }

    private Craft saveCraft(User owner, boolean active) {
        Craft craft = new Craft();
        craft.setTitle("Basket");
        craft.setDescription("A description");
        craft.setLatitude(39.0);
        craft.setLongitude(35.0);
        craft.setUser(owner);
        craft.setStatus(active ? com.indigenouscraft.enums.CraftStatus.ACTIVE
                : com.indigenouscraft.enums.CraftStatus.DEACTIVATED);
        return crafts.saveAndFlush(craft);
    }
}
