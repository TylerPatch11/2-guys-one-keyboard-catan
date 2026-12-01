/*
 * Runs a game in the terminal: player setup, initial placement, the turn loop and the action menu.
 *
 * UI code in this file: written by Claude Fable 5.2, for UI purposes only.
 * This header comment: written by Claude Sonnet 5.5.
 */
package catan.written_by_claude;

import java.io.InputStream;
import java.io.PrintStream;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import catan.Dice;
import catan.Game;
import catan.GameBuilder;
import catan.Player;
import catan.board.Board;
import catan.board.Edge;
import catan.board.HexTile;
import catan.board.Intersection;
import catan.cards.DevelopmentCard;
import catan.cards.DevelopmentCardType;
import catan.resources.ResourceType;
import catan.turns.GameSetupService;
import catan.turns.TurnService;

public class ConsoleController {
    private static final int BUILD_ROAD = 1;
    private static final int BUILD_SETTLEMENT = 2;
    private static final int BUILD_CITY = 3;
    private static final int BUY_CARD = 4;
    private static final int PLAY_CARD = 5;
    private static final int SHOW_BOARD = 6;
    private static final int SHOW_SCORES = 7;
    private static final int END_TURN = 8;
    private static final int QUIT = 9;
    private static final int ROBBER_ROLL = 7;

    private final ConsoleInputReader input;
    private final ConsoleRenderer renderer;
    private final PrintStream out;
    private final Dice dice;

    public ConsoleController(InputStream in, PrintStream out, Dice dice) {
        this.input = new ConsoleInputReader(in, out);
        this.renderer = new ConsoleRenderer(out);
        this.out = out;
        this.dice = dice;
    }

    public void run() {
        try {
            out.println("Welcome to Catan!");
            Game game = createGame();
            playSetup(game);
            playTurns(game);
        } catch (ConsoleInputReader.InputClosedException closed) {
            out.println();
            out.println("Input closed. Goodbye.");
        }
    }

    public Game createGame() {
        int playerCount = input.readInt("How many players", 3, 4);
        GameBuilder builder = new GameBuilder();
        List<String> names = new ArrayList<>();
        while (names.size() < playerCount) {
            String name = input.readNonBlank("Name of player " + (names.size() + 1) + ":");
            if (names.contains(name)) {
                out.println("That name is taken, choose another.");
            } else {
                names.add(name);
                builder.addPlayer(name);
            }
        }
        return builder.build();
    }

    public void playSetup(Game game) {
        GameSetupService setup = new GameSetupService(game);
        out.println();
        out.println("Setup: everyone places a settlement and a road, then again in reverse order.");
        out.println("Your second settlement gives you one card for each hex it touches.");

        while (!setup.isComplete()) {
            Player placer = setup.getCurrentPlacer();
            renderer.showBoard(game);
            out.println();
            out.println(placer.getName() + ", place a settlement.");
            Intersection spot = placeSetupSettlement(setup, game.getBoard());
            placeSetupRoad(setup, game.getBoard(), spot);
        }

        out.println();
        out.println("Setup is complete. Starting hands:");
        for (Player player : game.getPlayers()) {
            out.println("  " + player.getName() + ": " + renderer.describeHand(player));
        }
    }

    private Intersection placeSetupSettlement(GameSetupService setup, Board board) {
        while (true) {
            Intersection spot = askForIntersection(board, "Intersection for your settlement");
            try {
                setup.placeSettlement(spot);
                return spot;
            } catch (IllegalArgumentException | IllegalStateException problem) {
                out.println(problem.getMessage());
            }
        }
    }

    private void placeSetupRoad(GameSetupService setup, Board board, Intersection spot) {
        while (true) {
            out.println("Intersections next to " + spot.getId() + ": " + BoardLookup.describeNeighbours(board, spot));
            Intersection other = askForIntersection(board, "Build your road from " + spot.getId() + " to");
            Edge edge = BoardLookup.findEdge(board, spot, other);
            try {
                setup.placeRoad(edge);
                return;
            } catch (IllegalArgumentException | IllegalStateException problem) {
                out.println(problem.getMessage());
            }
        }
    }

    private Intersection askForIntersection(Board board, String prompt) {
        int id = input.readInt(prompt, 0, board.getIntersections().size() - 1);
        return BoardLookup.findIntersection(board, id);
    }

    public void playTurns(Game game) {
        TurnService turns = new TurnService(game, dice);
        ConsolePlayerChoices choices = new ConsolePlayerChoices(game, input, renderer, out);

        while (true) {
            Player player = game.getCurrentPlayer();
            out.println();
            out.println("===== " + player.getName() + "'s turn (turn " + game.getTurnNumber() + ") =====");
            renderer.showBoard(game);
            rollPhase(game, turns, choices, player);

            boolean stillPlaying = actionPhase(game, turns, choices, player);
            if (!stillPlaying) {
                out.println("Game ended early. Final scores:");
                showScores(game, turns);
                return;
            }

            Optional<Player> winner = turns.endTurn();
            if (winner.isPresent()) {
                out.println();
                out.println("***** " + winner.get().getName() + " wins the game! *****");
                showScores(game, turns);
                return;
            }
        }
    }

    private void rollPhase(Game game, TurnService turns, ConsolePlayerChoices choices, Player player) {
        Map<Player, Map<ResourceType, Integer>> before = snapshotHands(game);
        int roll = turns.rollDice();
        out.println();
        out.println(player.getName() + " rolled " + roll + ".");

        if (roll == ROBBER_ROLL) {
            handleSeven(game, turns, choices, player);
        } else {
            reportProduction(game, before);
        }
    }

    private Map<Player, Map<ResourceType, Integer>> snapshotHands(Game game) {
        Map<Player, Map<ResourceType, Integer>> snapshot = new HashMap<>();
        for (Player player : game.getPlayers()) {
            Map<ResourceType, Integer> hand = new EnumMap<>(ResourceType.class);
            for (ResourceType type : ResourceType.values()) {
                hand.put(type, player.getHand().amountOfCards(type));
            }
            snapshot.put(player, hand);
        }
        return snapshot;
    }

    private void reportProduction(Game game, Map<Player, Map<ResourceType, Integer>> before) {
        boolean anyone = false;
        for (Player player : game.getPlayers()) {
            for (ResourceType type : ResourceType.values()) {
                int gained = player.getHand().amountOfCards(type) - before.get(player).get(type);
                if (gained > 0) {
                    out.println("  " + player.getName() + " received " + gained + " " + renderer.resourceName(type));
                    anyone = true;
                }
            }
        }
        if (!anyone) {
            out.println("  Nobody received any resources.");
        }
    }

    private void handleSeven(Game game, TurnService turns, ConsolePlayerChoices choices, Player player) {
        for (Player other : game.getPlayers()) {
            int required = turns.cardsToDiscard(other);
            if (required > 0) {
                askForDiscard(turns, other, required);
            }
        }

        out.println(player.getName() + ", move the robber.");
        while (true) {
            HexTile hex = choices.chooseRobberHex();
            Player victim = choices.chooseVictim(hex);
            int cardsBefore = player.getHand().totalAmountOfCards();
            try {
                turns.moveRobber(hex, victim);
                if (player.getHand().totalAmountOfCards() > cardsBefore) {
                    out.println(player.getName() + " stole a card from " + victim.getName() + ".");
                }
                return;
            } catch (IllegalArgumentException | IllegalStateException problem) {
                out.println(problem.getMessage());
            }
        }
    }

    private void askForDiscard(TurnService turns, Player player, int required) {
        while (true) {
            out.println(player.getName() + " has more than 7 cards and must discard " + required + ".");
            out.println("  Hand: " + renderer.describeHand(player));
            Map<ResourceType, Integer> cards = new EnumMap<>(ResourceType.class);
            for (ResourceType type : ResourceType.values()) {
                int held = player.getHand().amountOfCards(type);
                if (held > 0) {
                    int amount = input.readInt("  How many " + renderer.resourceName(type) + " to discard", 0, held);
                    if (amount > 0) {
                        cards.put(type, amount);
                    }
                }
            }
            try {
                turns.discard(player, cards);
                return;
            } catch (IllegalArgumentException | IllegalStateException problem) {
                out.println(problem.getMessage());
            }
        }
    }

    private boolean actionPhase(Game game, TurnService turns, ConsolePlayerChoices choices, Player player) {
        while (true) {
            out.println();
            renderer.showPlayer(game, player, turns.getVictoryPoints(player));
            showMenu();
            int choice = input.readInt("Choose an action", BUILD_ROAD, QUIT);
            if (choice == END_TURN) {
                return true;
            }
            if (choice == QUIT) {
                return false;
            }
            try {
                doAction(choice, game, turns, choices, player);
            } catch (IllegalArgumentException | IllegalStateException problem) {
                out.println(problem.getMessage());
            }
        }
    }

    private void showMenu() {
        out.println("  " + BUILD_ROAD + ". Build a road (1 Wood, 1 Brick)");
        out.println("  " + BUILD_SETTLEMENT + ". Build a settlement (1 Wood, 1 Brick, 1 Wheat, 1 Sheep)");
        out.println("  " + BUILD_CITY + ". Upgrade a settlement to a city (2 Wheat, 3 Ore)");
        out.println("  " + BUY_CARD + ". Buy a development card (1 Sheep, 1 Wheat, 1 Ore)");
        out.println("  " + PLAY_CARD + ". Play a development card");
        out.println("  " + SHOW_BOARD + ". Show the board");
        out.println("  " + SHOW_SCORES + ". Show the scores");
        out.println("  " + END_TURN + ". End turn");
        out.println("  " + QUIT + ". Quit the game");
    }

    private void doAction(int choice, Game game, TurnService turns, ConsolePlayerChoices choices, Player player) {
        Board board = game.getBoard();
        if (choice == BUILD_ROAD) {
            Edge edge = choices.chooseRoadLocation();
            turns.buildRoad(edge);
            out.println("Road built on " + BoardLookup.describe(edge) + ".");
        } else if (choice == BUILD_SETTLEMENT) {
            Intersection spot = askForIntersection(board, "Intersection for the settlement");
            turns.buildSettlement(spot);
            out.println("Settlement built on " + spot.getId() + ".");
        } else if (choice == BUILD_CITY) {
            Intersection spot = askForIntersection(board, "Intersection of the settlement to upgrade");
            turns.buildCity(spot);
            out.println("City built on " + spot.getId() + ".");
        } else if (choice == BUY_CARD) {
            turns.buyDevelopmentCard();
            List<DevelopmentCard> cards = player.getDevelopmentCards();
            DevelopmentCard bought = cards.get(cards.size() - 1);
            out.println("You bought a " + renderer.cardName(bought.getType()) + " card.");
        } else if (choice == PLAY_CARD) {
            playCard(game, turns, choices, player);
        } else if (choice == SHOW_BOARD) {
            renderer.showBoard(game);
            renderer.showHexTable(game);
        } else if (choice == SHOW_SCORES) {
            showScores(game, turns);
        }
    }

    private void playCard(Game game, TurnService turns, ConsolePlayerChoices choices, Player player) {
        List<DevelopmentCardType> playable = new ArrayList<>();
        for (DevelopmentCard card : player.getDevelopmentCards()) {
            if (card.canBePlayed(game.getTurnNumber()) && !playable.contains(card.getType())) {
                playable.add(card.getType());
            }
        }
        if (playable.isEmpty()) {
            out.println("You have no development cards you can play right now.");
            return;
        }

        out.println("  0. Cancel");
        for (int i = 0; i < playable.size(); i++) {
            out.println("  " + (i + 1) + ". " + renderer.cardName(playable.get(i)));
        }
        int choice = input.readInt("Play which card", 0, playable.size());
        if (choice == 0) {
            return;
        }
        DevelopmentCardType type = playable.get(choice - 1);
        turns.playDevelopmentCard(type, choices);
        out.println(renderer.cardName(type) + " played.");
    }

    private void showScores(Game game, TurnService turns) {
        for (Player player : game.getPlayers()) {
            renderer.showScoreLine(player, turns.getVictoryPoints(player));
        }
    }
}
