package com.knowledgehub.repository;

import com.knowledgehub.domain.ChecklistItem;
import com.knowledgehub.domain.UserProgress;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Persistence operations for onboarding checklist items and user completion progress.
 */
public interface ChecklistRepository {

    ChecklistItem saveItem(ChecklistItem item);

    Optional<ChecklistItem> findItemById(UUID projectId, UUID itemId);

    List<ChecklistItem> findItemsByProjectId(UUID projectId);

    void updateItem(ChecklistItem item);

    void deleteItem(UUID projectId, UUID itemId);

    void markComplete(UserProgress progress);

    void unmarkComplete(UUID itemId, UUID userId);

    Set<UUID> findCompletedItemIds(UUID projectId, UUID userId);
}
