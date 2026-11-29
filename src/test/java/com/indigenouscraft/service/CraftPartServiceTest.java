
package com.indigenouscraft.service;

import com.indigenouscraft.entity.Craft;
import com.indigenouscraft.entity.CraftPart;
import com.indigenouscraft.repository.CraftPartRepository;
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
class CraftPartServiceTest {

    @Mock
    private CraftPartRepository craftPartRepository;

    @Mock
    private CraftRepository craftRepository;

    @InjectMocks
    private CraftPartService craftPartService;

    private Craft craft;
    private CraftPart part;

    @BeforeEach
    void setUp() {
        craft = new Craft();
        craft.setId(1L);

        part = new CraftPart();
        part.setId(10L);
        part.setCraft(craft);
        part.setName("Wooden Handle");
        part.setDescription("Handcrafted wooden handle");
    }

    @Test
    void createPart_shouldSavePart_whenCraftExists() {

        // Arrange
        when(craftRepository.findById(1L))
                .thenReturn(Optional.of(craft));

        when(craftPartRepository.save(any(CraftPart.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        // Act
        CraftPart savedPart = craftPartService.createPart(
                1L, "Wooden Handle", "Handcrafted wooden handle"
        );

        // Assert
        assertNotNull(savedPart);
        assertEquals("Wooden Handle", savedPart.getName());
        assertEquals("Handcrafted wooden handle", savedPart.getDescription());
        assertEquals(craft, savedPart.getCraft());

        verify(craftRepository).findById(1L);
        verify(craftPartRepository).save(any(CraftPart.class));
    }

    @Test
    void createPart_shouldThrowException_whenCraftDoesNotExist() {

        // Arrange
        when(craftRepository.findById(1L))
                .thenReturn(Optional.empty());

        // Act & Assert
        assertThrows(EntityNotFoundException.class,
                () -> craftPartService.createPart(1L, "Handle", "Description"));

        verify(craftPartRepository, never()).save(any(CraftPart.class));
    }

    @Test
    void getPartsByCraftId_shouldReturnParts_whenCraftExists() {

        // Arrange
        when(craftRepository.existsById(1L)).thenReturn(true);
        when(craftPartRepository.findByCraft_IdOrderBySortOrderAsc(1L))
                .thenReturn(List.of(part));

        // Act
        List<CraftPart> result = craftPartService.getPartsByCraftId(1L);

        // Assert
        assertEquals(1, result.size());
        assertEquals("Wooden Handle", result.get(0).getName());

        verify(craftRepository).existsById(1L);
        verify(craftPartRepository).findByCraft_IdOrderBySortOrderAsc(1L);
    }

    @Test
    void getPartsByCraftId_shouldThrowException_whenCraftDoesNotExist() {

        // Arrange
        when(craftRepository.existsById(1L)).thenReturn(false);

        // Act & Assert
        assertThrows(EntityNotFoundException.class,
                () -> craftPartService.getPartsByCraftId(1L));

        verify(craftPartRepository, never())
                .findByCraft_IdOrderBySortOrderAsc(anyLong());
    }

    @Test
    void updatePart_shouldUpdatePart_whenPartBelongsToCraft() {

        // Arrange
        when(craftPartRepository.findById(10L))
                .thenReturn(Optional.of(part));

        when(craftPartRepository.save(part)).thenReturn(part);

        // Act
        CraftPart updatedPart = craftPartService.updatePart(
                1L, 10L, "Updated Handle", "Updated description"
        );

        // Assert
        assertEquals("Updated Handle", updatedPart.getName());
        assertEquals("Updated description", updatedPart.getDescription());

        verify(craftPartRepository).save(part);
    }

    @Test
    void updatePart_shouldThrowException_whenPartBelongsToAnotherCraft() {

        // Arrange
        Craft anotherCraft = new Craft();
        anotherCraft.setId(2L);
        part.setCraft(anotherCraft);

        when(craftPartRepository.findById(10L))
                .thenReturn(Optional.of(part));

        // Act & Assert
        assertThrows(EntityNotFoundException.class,
                () -> craftPartService.updatePart(
                        1L, 10L, "Updated Handle", "Description"
                ));

        verify(craftPartRepository, never()).save(any(CraftPart.class));
    }

    @Test
    void deletePart_shouldDeletePart_whenPartBelongsToCraft() {

        // Arrange
        when(craftPartRepository.findById(10L))
                .thenReturn(Optional.of(part));

        // Act
        craftPartService.deletePart(1L, 10L);

        // Assert
        verify(craftPartRepository).delete(part);
    }
}
