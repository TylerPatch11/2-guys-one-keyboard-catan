package catan.resources;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import java.util.Random;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ResourceInventoryTest {

    private ResourceInventory inventory;

    @BeforeEach
    void setUp() {
        inventory = new ResourceInventory();
    }

    // --- add / count / total ---

    @Test
    void newInventoryIsEmpty() {
        for (ResourceType type : ResourceType.values()) {
            assertEquals(0, inventory.amountOfCards(type), type + " should start at 0");
        }
        assertEquals(0, inventory.totalAmountOfCards());
    }

    @Test
    void addIncreasesOnlyThatType() {
        inventory.add(ResourceType.BRICK, 2);

        assertEquals(2, inventory.amountOfCards(ResourceType.BRICK));
        assertEquals(0, inventory.amountOfCards(ResourceType.WOOD));
    }

    @Test
    void addingTheSameTypeTwiceAccumulates() {
        inventory.add(ResourceType.ORE, 1);
        inventory.add(ResourceType.ORE, 2);

        assertEquals(3, inventory.amountOfCards(ResourceType.ORE));
    }

    @Test
    void totalCountsEveryType() {
        inventory.add(ResourceType.BRICK, 2);
        inventory.add(ResourceType.ORE, 3);

        assertEquals(5, inventory.totalAmountOfCards());
    }

    @Test
    void addingANegativeAmountThrows() {
        assertThrows(IllegalArgumentException.class, () -> inventory.add(ResourceType.SHEEP, -1));
    }

    // --- remove ---

    @Test
    void removeDecreasesCount() {
        inventory.add(ResourceType.WHEAT, 3);

        inventory.remove(ResourceType.WHEAT, 2);

        assertEquals(1, inventory.amountOfCards(ResourceType.WHEAT));
    }

    @Test
    void removingMoreThanHeldThrowsAndLeavesCountUnchanged() {
        inventory.add(ResourceType.WHEAT, 1);

        assertThrows(IllegalArgumentException.class, () -> inventory.remove(ResourceType.WHEAT, 2));
        assertEquals(1, inventory.amountOfCards(ResourceType.WHEAT));
    }

    // --- containsAll / removeAll (paying a build cost) ---

    @Test
    void containsAllIsTrueWhenEveryCostIsCovered() {
        inventory.add(ResourceType.BRICK, 1);
        inventory.add(ResourceType.WOOD, 2);
        Map<ResourceType, Integer> roadCost = Map.of(ResourceType.BRICK, 1, ResourceType.WOOD, 1);

        assertTrue(inventory.canAfford(roadCost));
    }

    @Test
    void containsAllIsFalseWhenAnyResourceIsShort() {
        inventory.add(ResourceType.BRICK, 1);
        Map<ResourceType, Integer> roadCost = Map.of(ResourceType.BRICK, 1, ResourceType.WOOD, 1);

        assertFalse(inventory.canAfford(roadCost));
    }

    @Test
    void containsAllIsTrueForAnEmptyCost() {
        assertTrue(inventory.canAfford(Map.of()));
    }

    @Test
    void removeAllSubtractsEveryCost() {
        inventory.add(ResourceType.WHEAT, 3);
        inventory.add(ResourceType.ORE, 3);
        Map<ResourceType, Integer> cityCost = Map.of(ResourceType.WHEAT, 2, ResourceType.ORE, 3);

        inventory.removeAll(cityCost);

        assertEquals(1, inventory.amountOfCards(ResourceType.WHEAT));
        assertEquals(0, inventory.amountOfCards(ResourceType.ORE));
    }

    @Test
    void removeAllThrowsAndRemovesNothingWhenShort() {
        inventory.add(ResourceType.WHEAT, 2);
        inventory.add(ResourceType.ORE, 2);
        Map<ResourceType, Integer> cityCost = Map.of(ResourceType.WHEAT, 2, ResourceType.ORE, 3);

        assertThrows(IllegalArgumentException.class, () -> inventory.removeAll(cityCost));
        assertEquals(2, inventory.amountOfCards(ResourceType.WHEAT), "a failed payment must not spend anything");
        assertEquals(2, inventory.amountOfCards(ResourceType.ORE));
    }

    // --- removeRandom (robber steal) ---

    @Test
    void removeRandomTakesTheOnlyCardHeld() {
        inventory.add(ResourceType.ORE, 1);

        ResourceType stolen = inventory.removeRandom(new Random(42));

        assertEquals(ResourceType.ORE, stolen);
        assertEquals(0, inventory.totalAmountOfCards());
    }

    @Test
    void removeRandomRemovesExactlyOneCardOfTheReturnedType() {
        inventory.add(ResourceType.BRICK, 2);
        inventory.add(ResourceType.SHEEP, 1);

        ResourceType stolen = inventory.removeRandom(new Random(42));

        assertTrue(stolen == ResourceType.BRICK || stolen == ResourceType.SHEEP,
                "can only steal a type the inventory holds");
        assertEquals(2, inventory.totalAmountOfCards());
        int heldBefore = (stolen == ResourceType.BRICK) ? 2 : 1;
        assertEquals(heldBefore - 1, inventory.amountOfCards(stolen));
    }

    @Test
    void removeRandomFromAnEmptyInventoryThrows() {
        assertThrows(IllegalStateException.class, () -> inventory.removeRandom(new Random(42)));
    }
}
