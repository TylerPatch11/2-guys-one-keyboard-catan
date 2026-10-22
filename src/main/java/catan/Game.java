package catan;

import java.util.List;
import catan.resources.ResourceBank;

/** Foundational game state; board setup and turn progression are not implemented yet. */
public class Game {
    private final List<Player> players;
    private final ResourceBank bank;

    Game(List<Player> players, ResourceBank bank) {
        this.players = List.copyOf(players);
        this.bank = bank;
    }

    public List<Player> getPlayers() {
        return players;
    }

    public ResourceBank getBank() {
        return bank;
    }
}
