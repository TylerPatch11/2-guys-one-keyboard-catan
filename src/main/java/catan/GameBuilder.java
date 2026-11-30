package catan;

import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import catan.board.Board;
import catan.board.HexTileFactory;
import catan.cards.DevelopmentCard;
import catan.cards.DevelopmentCardFactory;
import catan.resources.ResourceBank;

public class GameBuilder {
    private final List<String> playerNames = new ArrayList<>();
    public GameBuilder addPlayer(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Player names must not be blank");
        }
        playerNames.add(name);
        return this;
    }

    public Game build() {
        if (playerNames.size() < 3 || playerNames.size() > 4) {
            throw new IllegalStateException("A game requires 3 or 4 players");
        }
        List<Player> players = playerNames.stream().map(Player::new).toList();
        Board board = Board.getNewBuilder(new HexTileFactory()).build();
        Deque<DevelopmentCard> deck = new DevelopmentCardFactory().createShuffledDeck();
        return new Game(players, new ResourceBank(), board, deck);
    }
}
