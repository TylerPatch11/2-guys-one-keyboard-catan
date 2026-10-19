package catan.cards;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class DevelopmentCardTypeTest {

    @Test
    void eachTypeHasTheStandardNumberOfCopies() {
        assertEquals(14, DevelopmentCardType.KNIGHT.getCopiesInDeck());
        assertEquals(5, DevelopmentCardType.VICTORY_POINT.getCopiesInDeck());
        assertEquals(2, DevelopmentCardType.ROAD_BUILDING.getCopiesInDeck());
        assertEquals(2, DevelopmentCardType.YEAR_OF_PLENTY.getCopiesInDeck());
        assertEquals(2, DevelopmentCardType.MONOPOLY.getCopiesInDeck());
    }

    @Test
    void copiesAddUpToA25CardDeck() {
        int total = 0;
        for (DevelopmentCardType type : DevelopmentCardType.values()) {
            total += type.getCopiesInDeck();
        }
        assertEquals(25, total);
    }
}
