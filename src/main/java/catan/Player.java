package catan;

import catan.resources.ResourceInventory;

public class Player {
    private final String name;
    private final ResourceInventory hand = new ResourceInventory();

    public Player(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }

    public ResourceInventory getHand() {
        return hand;
    }
}
