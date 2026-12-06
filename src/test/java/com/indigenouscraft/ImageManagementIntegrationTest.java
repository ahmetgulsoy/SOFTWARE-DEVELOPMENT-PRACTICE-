package com.indigenouscraft;

import com.indigenouscraft.entity.AttributeDefinition;
import com.indigenouscraft.entity.AttributeOption;
import com.indigenouscraft.entity.CraftImage;
import com.indigenouscraft.entity.PartImage;
import com.indigenouscraft.entity.User;
import com.indigenouscraft.enums.ApplicableLevel;
import com.indigenouscraft.enums.AttributeType;
import com.indigenouscraft.repository.AttributeDefinitionRepository;
import com.indigenouscraft.repository.AttributeOptionRepository;
import com.indigenouscraft.repository.CraftImageRepository;
import com.indigenouscraft.repository.CraftPartRepository;
import com.indigenouscraft.repository.CraftRepository;
import com.indigenouscraft.repository.PartImageRepository;
import com.indigenouscraft.repository.PartPropertyRepository;
import com.indigenouscraft.repository.UserRepository;
import com.indigenouscraft.service.ImageStorageService;
import com.indigenouscraft.service.StoredImage;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ImageManagementIntegrationTest {

    private static final String PART_PROPERTY = "parts[0].attributeValues[0]";

    @Autowired private MockMvc mvc;
    @Autowired private UserRepository users;
    @Autowired private CraftRepository crafts;
    @Autowired private CraftPartRepository parts;
    @Autowired private CraftImageRepository craftImages;
    @Autowired private PartImageRepository partImages;
    @Autowired private AttributeDefinitionRepository attributes;
    @Autowired private AttributeOptionRepository options;
    @Autowired private PartPropertyRepository properties;
    @MockitoBean private ImageStorageService storage;

    @Test
    void createsAndEditsCraftAndPartImagesUsingThePrimaryForms() throws Exception {
        User owner = saveOwner();
        when(storage.upload(any())).thenAnswer(invocation -> {
            MultipartFile file = invocation.getArgument(0);
            return new StoredImage(file.getOriginalFilename(), "/images/" + file.getOriginalFilename(),
                    file.getContentType(), file.getSize());
        });
        AttributeDefinition material = savePartMaterial();
        Long optionId = saveOption(material, "Reed").getId();

        mvc.perform(get("/crafts/new").with(user(owner.getEmail())))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("0 / 10 images")));
        mvc.perform(multipart("/crafts")
                        .file(jpeg("files", "front.jpg")).file(jpeg("files", "back.jpg"))
                        .file(jpeg("parts[0].imageFiles", "handle.jpg"))
                        .param("title", "Basket").param("description", "Woven basket")
                        .param("parts[0].name", "Handle").param("parts[1].name", "Base")
                        .param(PART_PROPERTY + ".attributeId", material.getId().toString())
                        .param(PART_PROPERTY + ".optionIds", optionId.toString())
                        .with(user(owner.getEmail())).with(csrf()))
                .andExpect(status().is3xxRedirection());

        Long craftId = crafts.findAllByUser_Id(owner.getId()).getFirst().getId();
        var craftParts = parts.findByCraft_IdOrderBySortOrderAsc(craftId);
        Long handleId = craftParts.getFirst().getId();
        Long baseId = craftParts.getLast().getId();
        assertSingleOption(handleId, optionId);
        assertThat(craftImages.findByCraftIdOrderByPositionAsc(craftId)).extracting(CraftImage::getStorageKey)
                .containsExactly("front.jpg", "back.jpg");
        mvc.perform(get("/crafts/{id}/edit", craftId).with(user(owner.getEmail())))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("2 / 10 images")))
                .andExpect(content().string(containsString("1 / 5 images")))
                .andExpect(content().string(containsString("/images/handle.jpg")));
        mvc.perform(get("/crafts/{id}", craftId))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("1 / 2")))
                .andExpect(content().string(containsString("data-gallery-open")))
                .andExpect(content().string(containsString("No images available")));

        mvc.perform(multipart("/crafts/{id}", craftId)
                        .file(jpeg("files", "side.jpg")).file(jpeg("parts[1].imageFiles", "base.jpg"))
                        .param("title", "Edited basket").param("description", "New description")
                        .param("parts[0].id", handleId.toString()).param("parts[0].name", "Edited handle")
                        .param("parts[0].propertiesSubmitted", "true")
                        .param(PART_PROPERTY + ".attributeId", material.getId().toString())
                        .param(PART_PROPERTY + ".optionIds", optionId.toString())
                        .param("parts[1].id", baseId.toString()).param("parts[1].name", "Base")
                        .with(user(owner.getEmail())).with(csrf()))
                .andExpect(redirectedUrl("/crafts/my"));
        assertSingleOption(handleId, optionId);

        for (int update = 0; update < 2; update++) {
            mvc.perform(post("/crafts/{id}", craftId)
                            .param("title", "Edited basket").param("description", "New description")
                            .param("parts[0].id", handleId.toString()).param("parts[0].name", "Edited handle")
                            .param("parts[0].propertiesSubmitted", "true")
                            .param(PART_PROPERTY + ".attributeId", material.getId().toString())
                            .param(PART_PROPERTY + ".optionIds", optionId.toString())
                            .param("parts[1].id", baseId.toString()).param("parts[1].name", "Base")
                            .with(user(owner.getEmail())).with(csrf()))
                    .andExpect(redirectedUrl("/crafts/my"));
            assertSingleOption(handleId, optionId);
        }

        CraftImage first = craftImages.findByCraftIdOrderByPositionAsc(craftId).getFirst();
        PartImage handle = partImages.findByCraftPart_IdOrderByPositionAsc(handleId).getFirst();
        mvc.perform(post("/crafts/{id}/images/{imageId}/delete", craftId, first.getId())
                        .with(user(owner.getEmail())).with(csrf()))
                .andExpect(redirectedUrl("/crafts/" + craftId + "/edit"));
        mvc.perform(post("/crafts/{id}/parts/{partId}/images/{imageId}/delete", craftId, handleId, handle.getId())
                        .with(user(owner.getEmail())).with(csrf()))
                .andExpect(redirectedUrl("/crafts/" + craftId + "/edit"));

        verify(storage).delete("front.jpg");
        verify(storage).delete("handle.jpg");
        assertThat(craftImages.findByCraftIdOrderByPositionAsc(craftId)).extracting(CraftImage::getStorageKey)
                .containsExactly("back.jpg", "side.jpg");
        assertThat(partImages.findByCraftPart_IdOrderByPositionAsc(baseId)).extracting(PartImage::getStorageKey)
                .containsExactly("base.jpg");
        assertThat(crafts.findById(craftId).orElseThrow().getTitle()).isEqualTo("Edited basket");
        assertThat(parts.findById(handleId).orElseThrow().getName()).isEqualTo("Edited handle");
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void rollsBackTheEntireCraftUpdateAndCleansUpUploadsWhenPartImagePersistenceFails() throws Exception {
        User owner = saveOwner();
        AttributeDefinition material = savePartMaterial();
        AttributeOption original = saveOption(material, "Reed");
        AttributeOption replacement = saveOption(material, "Willow");
        when(storage.upload(any())).thenAnswer(invocation -> {
            MultipartFile file = invocation.getArgument(0);
            String name = file.getOriginalFilename();
            long size = "invalid-part.jpg".equals(name) ? 0 : file.getSize();
            return new StoredImage(name, "/images/" + name, file.getContentType(), size);
        });

        try {
            mvc.perform(multipart("/crafts")
                            .file(jpeg("files", "original-craft.jpg"))
                            .file(jpeg("parts[0].imageFiles", "original-part.jpg"))
                            .param("title", "Basket").param("description", "Woven basket")
                            .param("parts[0].name", "Handle")
                            .param(PART_PROPERTY + ".attributeId", material.getId().toString())
                            .param(PART_PROPERTY + ".optionIds", original.getId().toString())
                            .with(user(owner.getEmail())).with(csrf()))
                    .andExpect(status().is3xxRedirection());
            Long craftId = crafts.findAllByUser_Id(owner.getId()).getFirst().getId();
            Long partId = parts.findByCraft_IdOrderBySortOrderAsc(craftId).getFirst().getId();

            assertThatThrownBy(() -> mvc.perform(multipart("/crafts/{id}", craftId)
                            .file(jpeg("files", "new-craft.jpg"))
                            .file(jpeg("parts[0].imageFiles", "new-part.jpg"))
                            .file(jpeg("parts[0].imageFiles", "invalid-part.jpg"))
                            .param("title", "Edited basket").param("description", "New description")
                            .param("parts[0].id", partId.toString()).param("parts[0].name", "Edited handle")
                            .param("parts[0].propertiesSubmitted", "true")
                            .param(PART_PROPERTY + ".attributeId", material.getId().toString())
                            .param(PART_PROPERTY + ".optionIds", replacement.getId().toString())
                            .with(user(owner.getEmail())).with(csrf())))
                    .hasCauseInstanceOf(DataIntegrityViolationException.class)
                    .hasStackTraceContaining("chk_part_image_size");

            assertThat(crafts.findById(craftId).orElseThrow().getTitle()).isEqualTo("Basket");
            assertThat(parts.findById(partId).orElseThrow().getName()).isEqualTo("Handle");
            assertSingleOption(partId, original.getId());
            assertThat(craftImages.findByCraftIdOrderByPositionAsc(craftId))
                    .extracting(CraftImage::getStorageKey).containsExactly("original-craft.jpg");
            assertThat(partImages.findByCraftPart_IdOrderByPositionAsc(partId))
                    .extracting(PartImage::getStorageKey).containsExactly("original-part.jpg");
            verify(storage).delete("new-craft.jpg");
            verify(storage).delete("new-part.jpg");
            verify(storage).delete("invalid-part.jpg");
            verify(storage, never()).delete("original-craft.jpg");
            verify(storage, never()).delete("original-part.jpg");
        } finally {
            crafts.deleteAll(crafts.findAllByUser_Id(owner.getId()));
            options.deleteById(original.getId());
            options.deleteById(replacement.getId());
            attributes.deleteById(material.getId());
            users.deleteById(owner.getId());
        }
    }

    private User saveOwner() {
        User owner = new User();
        owner.setName("Image");
        owner.setSurname("Owner");
        owner.setEmail(UUID.randomUUID() + "@example.invalid");
        owner.setPassword("unused");
        return users.saveAndFlush(owner);
    }

    private AttributeDefinition savePartMaterial() {
        AttributeDefinition material = new AttributeDefinition();
        material.setName("Part material " + UUID.randomUUID());
        material.setType(AttributeType.CHOICE);
        material.setApplicableLevel(ApplicableLevel.PART);
        material.setCommon(true);
        return attributes.saveAndFlush(material);
    }

    private AttributeOption saveOption(AttributeDefinition attribute, String value) {
        AttributeOption option = new AttributeOption();
        option.setAttribute(attribute);
        option.setValue(value);
        return options.saveAndFlush(option);
    }

    private void assertSingleOption(Long partId, Long optionId) {
        assertThat(properties.findAllByPartIdWithDetails(partId))
                .extracting(property -> property.getOption().getId()).containsExactly(optionId);
    }

    private MockMultipartFile jpeg(String field, String name) {
        return new MockMultipartFile(field, name, "image/jpeg", new byte[]{(byte) 0xff, (byte) 0xd8, (byte) 0xff});
    }
}
