package catan.cards;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class DevelopmentCardTest {

    @Test
    void getTypeReturnsTheTypeGivenAtCreation() {
        DevelopmentCard card = new DevelopmentCard(DevelopmentCardType.MONOPOLY);

        assertEquals(DevelopmentCardType.MONOPOLY, card.getType());
    }

    @Test
    void cannotBePlayedOnTheTurnItWasBought() {
        DevelopmentCard card = new DevelopmentCard(DevelopmentCardType.KNIGHT);
        card.markBought(3);

        assertFalse(card.canBePlayed(3));
    }

    @Test
    void canBePlayedOnALaterTurn() {
        DevelopmentCard card = new DevelopmentCard(DevelopmentCardType.KNIGHT);
        card.markBought(3);

        assertTrue(card.canBePlayed(4));
    }

    @Test
    void cannotBePlayedAgainOnceItHasBeenPlayed() {
        DevelopmentCard card = new DevelopmentCard(DevelopmentCardType.KNIGHT);
        card.markBought(1);
        card.markPlayed();

        assertFalse(card.canBePlayed(5));
    }
}
