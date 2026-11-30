package com.fixtrack.util;

import com.fixtrack.entity.BaseEntity;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Generic utility methods with bounded type parameters.
 */
public final class GenericUtil {

    private GenericUtil() {}

    /**
     * Returns the maximum element in a non-empty list using a bounded Comparable type.
     */
    public static <T extends Comparable<T>> T max(List<T> items) {
        if (items == null || items.isEmpty()) {
            throw new IllegalArgumentException("List must not be empty");
        }
        T best = items.get(0);
        for (int i = 1; i < items.size(); i++) {
            T candidate = items.get(i);
            if (candidate != null && (best == null || candidate.compareTo(best) > 0)) {
                best = candidate;
            }
        }
        return best;
    }

    /**
     * Finds an entity by id inside an in-memory list using a bounded BaseEntity type.
     */
    public static <T extends BaseEntity> Optional<T> findById(List<T> entities, Long id) {
        if (entities == null || id == null) {
            return Optional.empty();
        }
        return entities.stream()
                .filter(e -> Objects.equals(e.getId(), id))
                .findFirst();
    }
}
