package catan.resources;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import catan.Player;

class ResourceBankTest {

    private ResourceBank bank;
    private Player player;

    @BeforeEach
    void setUp() {
        bank = new ResourceBank();
        player = new Player("Alice");
    }

    @Test
    void newBankHolds19OfEachResource() {
        for (ResourceType type : ResourceType.values()) {
            assertTrue(bank.canPay(type, 19), "bank should start with 19 " + type);
            assertFalse(bank.canPay(type, 20), "bank should start with only 19 " + type);
        }
    }

    @Test
    void payOutMovesCardsFromTheBankToThePlayer() {
        bank.payOut(player, ResourceType.ORE, 2);

        assertEquals(2, player.getHand().amountOfCards(ResourceType.ORE));
        assertTrue(bank.canPay(ResourceType.ORE, 17));
        assertFalse(bank.canPay(ResourceType.ORE, 18));
    }

    @Test
    void payOutOnlyAffectsTheRequestedType() {
        bank.payOut(player, ResourceType.ORE, 2);

        assertTrue(bank.canPay(ResourceType.BRICK, 19));
        assertEquals(2, player.getHand().totalAmountOfCards());
    }

    @Test
    void payingOutMoreThanTheSupplyThrowsAndPaysNothing() {
        assertThrows(IllegalArgumentException.class, () -> bank.payOut(player, ResourceType.ORE, 20));

        assertEquals(0, player.getHand().amountOfCards(ResourceType.ORE));
        assertTrue(bank.canPay(ResourceType.ORE, 19));
    }

    @Test
    void collectReturnsCardsToTheSupply() {
        bank.payOut(player, ResourceType.BRICK, 3);

        bank.collect(Map.of(ResourceType.BRICK, 3));

        assertTrue(bank.canPay(ResourceType.BRICK, 19));
    }
}
