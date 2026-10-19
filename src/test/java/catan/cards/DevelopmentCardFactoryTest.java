package catan.cards;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Collections;
import java.util.Deque;
import java.util.EnumMap;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class DevelopmentCardFactoryTest {

    private DevelopmentCardFactory factory;

    @BeforeEach
    void setUp() {
        factory = new DevelopmentCardFactory();
    }

    @Test
    void createReturnsACardOfTheRequestedType() {
        for (DevelopmentCardType type : DevelopmentCardType.values()) {
            assertEquals(type, factory.create(type).getType());
        }
    }

    @Test
    void shuffledDeckHas25Cards() {
        assertEquals(25, factory.createShuffledDeck().size());
    }

    @Test
    void shuffledDeckHasTheRightCopiesOfEachType() {
        Map<DevelopmentCardType, Integer> counts = new EnumMap<>(DevelopmentCardType.class);
        for (DevelopmentCard card : factory.createShuffledDeck()) {
            counts.merge(card.getType(), 1, Integer::sum);
        }

        for (DevelopmentCardType type : DevelopmentCardType.values()) {
            assertEquals(type.getCopiesInDeck(), counts.getOrDefault(type, 0), "copies of " + type);
        }
    }

    @Test
    void everyCardInTheDeckIsASeparateObject() {
        Deque<DevelopmentCard> deck = factory.createShuffledDeck();
        Set<DevelopmentCard> distinct = Collections.newSetFromMap(new IdentityHashMap<>());
        distinct.addAll(deck);

        assertEquals(25, distinct.size(), "each card tracks its own bought/played state, so none can be shared");
    }
}
