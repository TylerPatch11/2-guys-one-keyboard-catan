package catan;

import java.util.List;
import catan.resources.ResourceBank;

public class Game {
    private final List<Player> players;
    private final ResourceBank bank;
    private int currentPlayerIndex = 0;

    Game(List<Player> players, ResourceBank bank) {
        this.players = List.copyOf(players);
        this.bank = bank;
    }

    public Player getCurrentPlayer() {
        return players.get(currentPlayerIndex);
    }

    public void advanceTurn() {
        currentPlayerIndex = (currentPlayerIndex + 1) % players.size();
    }

    public List<Player> getPlayers() {
        return players;
    }

    public ResourceBank getBank() {
        return bank;
    }
}
