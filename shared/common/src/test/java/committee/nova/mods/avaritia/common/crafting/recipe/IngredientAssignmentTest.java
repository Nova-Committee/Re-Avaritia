package committee.nova.mods.avaritia.common.crafting.recipe;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class IngredientAssignmentTest {
    @Test
    void acceptsExactlySixPermutationsOfThreeDistinctMaterials() {
        var abc = List.of("A", "B", "C");
        for (String x : abc) for (String y : abc) for (String z : abc) {
            var slots = List.of(x, y, z);
            assertEquals(slots.containsAll(abc), IngredientAssignment.matches(abc, slots, String::equals), slots::toString);
        }
    }

    @Test
    void matchesDeclaredCountsAndReassignsOverlappingAlternatives() {
        var required = List.of("AB", "A", "C");
        assertTrue(IngredientAssignment.matches(required, List.of("A", "B", "C"), String::contains));
        assertTrue(IngredientAssignment.matches(required, List.of("C", "A", "A"), String::contains));
        assertFalse(IngredientAssignment.matches(required, List.of("B", "B", "C"), String::contains));
        assertFalse(IngredientAssignment.matches(required, List.of("A", "C"), String::contains));
        assertFalse(IngredientAssignment.matches(required, List.of("A", "B", "C", "A"), String::contains));
        assertTrue(IngredientAssignment.matches(List.of("A", "A", "A"), List.of("A", "A", "A"), String::equals));
    }
}
