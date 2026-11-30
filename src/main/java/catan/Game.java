package catan;

import java.util.Deque;
import java.util.List;
import catan.board.Board;
import catan.resources.ResourceBank;
import catan.cards.DevelopmentCard;
import catan.cards.DevelopmentCardFactory;


public class Game {
    private final List<Player> players;
    private final ResourceBank bank;
    private final Board board;
    private int currentPlayerIndex = 0;
    private int turnNumber = 1;
    private final Deque<DevelopmentCard> developmentDeck;

    Game(List<Player> players, ResourceBank bank, Board board, Deque<DevelopmentCard> developmentDeck) {
        this.players = List.copyOf(players);
        this.bank = bank;
        this.board = board;
        this.developmentDeck = developmentDeck;
    }

    public Player getCurrentPlayer() {
        return players.get(currentPlayerIndex);
    }

    public void advanceTurn() {
        currentPlayerIndex = (currentPlayerIndex + 1) % players.size();
        turnNumber++;
    }

    public List<Player> getPlayers() {
        return players;
    }

    public ResourceBank getBank() {
        return bank;
    }

    public Board getBoard() {
        return board;
    }

    public int getTurnNumber() {
        return turnNumber;
    }

    public DevelopmentCard drawDevelopmentCard() {
        return developmentDeck.poll();
    }

    public Deque<DevelopmentCard> getDevelopmentCardDeck(){
        return developmentDeck;
    }
}
