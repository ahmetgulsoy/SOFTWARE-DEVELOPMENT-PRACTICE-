
package com.indigenouscraft.service;

import com.indigenouscraft.dto.CraftPartRequest;
import com.indigenouscraft.dto.CraftRequest;
import com.indigenouscraft.entity.Craft;
import com.indigenouscraft.entity.CraftPart;
import com.indigenouscraft.entity.User;
import com.indigenouscraft.repository.CategoryRepository;
import com.indigenouscraft.repository.CraftRepository;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CraftServiceTest {

    @Mock
    private CraftRepository craftRepository;

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private CraftAttributeValueService craftAttributeValueService;

    @Mock
    private CraftPartService craftPartService;

    @InjectMocks
    private CraftService craftService;

    private User user;
    private Craft craft;

    @BeforeEach
    void setUp() {
        user = new User();
        user.setId(1L);

        craft = new Craft();
        craft.setId(100L);
        craft.setUser(user);
        craft.setTitle("Wooden Sculpture");
    }

    @Test
    void createCraft_shouldSaveCraftAndParts() {

        // Arrange
        CraftRequest request = new CraftRequest();
        request.setTitle("Wooden Sculpture");
        request.setDescription("A handmade sculpture");
        request.setParts(List.of(createPartRequest(null, "Base")));

        when(craftRepository.save(any(Craft.class)))
                .thenAnswer(invocation -> {
                    Craft savedCraft = invocation.getArgument(0);
                    savedCraft.setId(100L);
                    return savedCraft;
                });

        // Act
        Craft savedCraft = craftService.createCraft(request, user);

        // Assert
        assertNotNull(savedCraft);
        assertEquals("Wooden Sculpture", savedCraft.getTitle());

        verify(craftRepository).save(any(Craft.class));
        verify(craftAttributeValueService).syncValues(savedCraft, null);
        verify(craftPartService).createPart(100L, "Base", null);
    }

    @Test
    void updateCraft_shouldUpdateCraftAndSynchronizeParts() {

        // Arrange
        CraftPart existingPart = new CraftPart();
        existingPart.setId(10L);
        existingPart.setCraft(craft);
        existingPart.setName("Old Base");

        CraftPart removedPart = new CraftPart();
        removedPart.setId(20L);
        removedPart.setCraft(craft);
        removedPart.setName("Removed Part");

        CraftRequest request = new CraftRequest();
        request.setTitle("Updated Sculpture");
        request.setParts(List.of(
                createPartRequest(10L, "Updated Base"),
                createPartRequest(null, "New Part")
        ));

        when(craftRepository.findByIdAndUser_Id(100L, 1L))
                .thenReturn(Optional.of(craft));

        when(craftPartService.getPartsByCraftId(100L))
                .thenReturn(List.of(existingPart, removedPart));

        when(craftRepository.save(craft)).thenReturn(craft);

        // Act
        Craft updatedCraft = craftService.updateCraft(100L, request, user);

        // Assert
        assertEquals("Updated Sculpture", updatedCraft.getTitle());

        verify(craftPartService).updatePart(
                100L, 10L, "Updated Base", null
        );

        verify(craftPartService).createPart(
                100L, "New Part", null
        );

        verify(craftPartService).deletePart(100L, 20L);

        verify(craftRepository).save(craft);
    }

    @Test
    void getCraftById_shouldThrowException_whenCraftDoesNotExist() {

        // Arrange
        when(craftRepository.findById(100L))
                .thenReturn(Optional.empty());

        // Act & Assert
        assertThrows(EntityNotFoundException.class,
                () -> craftService.getCraftById(100L));
    }

    private CraftPartRequest createPartRequest(Long id, String name) {
        CraftPartRequest request = new CraftPartRequest();
        request.setId(id);
        request.setName(name);
        return request;
    }
}
