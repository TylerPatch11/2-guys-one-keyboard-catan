package catan;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import catan.cards.DevelopmentCard;

import catan.resources.ResourceInventory;

public class Player {
    private final String name;
    private final ResourceInventory hand = new ResourceInventory();
    private final List<DevelopmentCard> developmentCards = new ArrayList<>();

    public Player(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }

    public ResourceInventory getHand() {
        return hand;
    }

    public List<DevelopmentCard> getDevelopmentCards() {
        return List.copyOf(developmentCards);
    }

    public void addDevelopmentCard(DevelopmentCard card) {
        Objects.requireNonNull(card);
        if (developmentCards.contains(card)) {
            throw new IllegalArgumentException("Card already belongs to this player");
        }
        developmentCards.add(card);
    }
}
