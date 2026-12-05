package com.indigenouscraft;

import com.indigenouscraft.entity.CraftImage;
import com.indigenouscraft.entity.PartImage;
import com.indigenouscraft.entity.User;
import com.indigenouscraft.repository.CraftImageRepository;
import com.indigenouscraft.repository.CraftPartRepository;
import com.indigenouscraft.repository.CraftRepository;
import com.indigenouscraft.repository.PartImageRepository;
import com.indigenouscraft.repository.UserRepository;
import com.indigenouscraft.service.ImageStorageService;
import com.indigenouscraft.service.StoredImage;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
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

    @Autowired private MockMvc mvc;
    @Autowired private UserRepository users;
    @Autowired private CraftRepository crafts;
    @Autowired private CraftPartRepository parts;
    @Autowired private CraftImageRepository craftImages;
    @Autowired private PartImageRepository partImages;
    @MockitoBean private ImageStorageService storage;

    @Test
    void createsAndEditsCraftAndPartImagesUsingThePrimaryForms() throws Exception {
        User owner = new User();
        owner.setName("Image");
        owner.setSurname("Owner");
        owner.setEmail(UUID.randomUUID() + "@example.invalid");
        owner.setPassword("unused");
        users.saveAndFlush(owner);
        when(storage.upload(any())).thenAnswer(invocation -> {
            MultipartFile file = invocation.getArgument(0);
            return new StoredImage(file.getOriginalFilename(), "/images/" + file.getOriginalFilename(),
                    file.getContentType(), file.getSize());
        });

        mvc.perform(get("/crafts/new").with(user(owner.getEmail())))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("0 / 10 images")));
        mvc.perform(multipart("/crafts")
                        .file(jpeg("files", "front.jpg")).file(jpeg("files", "back.jpg"))
                        .file(jpeg("parts[0].imageFiles", "handle.jpg"))
                        .param("title", "Basket").param("description", "Woven basket")
                        .param("parts[0].name", "Handle").param("parts[1].name", "Base")
                        .with(user(owner.getEmail())).with(csrf()))
                .andExpect(status().is3xxRedirection());

        Long craftId = crafts.findAllByUser_Id(owner.getId()).getFirst().getId();
        var craftParts = parts.findByCraft_IdOrderBySortOrderAsc(craftId);
        Long handleId = craftParts.getFirst().getId();
        Long baseId = craftParts.getLast().getId();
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
                        .param("parts[1].id", baseId.toString()).param("parts[1].name", "Base")
                        .with(user(owner.getEmail())).with(csrf()))
                .andExpect(redirectedUrl("/crafts/my"));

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

    private MockMultipartFile jpeg(String field, String name) {
        return new MockMultipartFile(field, name, "image/jpeg", new byte[]{(byte) 0xff, (byte) 0xd8, (byte) 0xff});
    }
}
