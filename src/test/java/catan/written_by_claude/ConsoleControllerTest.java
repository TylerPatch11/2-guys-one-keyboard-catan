/*
 * Tests the console UI by playing the game with scripted input and checking the results.
 *
 * UI code in this file: written by Claude Fable 5.2, for UI purposes only.
 * This header comment: written by Claude Sonnet 5.5.
 */
package catan.written_by_claude;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import catan.Game;
import catan.GameBuilder;
import catan.Player;
import catan.board.Board;
import catan.board.HexTile;
import catan.board.Intersection;
import catan.cards.DevelopmentCard;
import catan.cards.DevelopmentCardType;
import catan.pieces.City;
import catan.resources.ResourceType;

class ConsoleControllerTest {

    private Game game;
    private Board board;
    private Player alice;
    private Player bob;
    private ByteArrayOutputStream captured;
    private int nextRoll;

    @BeforeEach
    void setUp() {
        game = new GameBuilder().addPlayer("Alice").addPlayer("Bob").addPlayer("Cara").build();
        board = game.getBoard();
        alice = game.getPlayers().get(0);
        bob = game.getPlayers().get(1);
        nextRoll = 8;
    }

    private ConsoleController controllerTyping(List<String> lines) {
        captured = new ByteArrayOutputStream();
        String typed = String.join("\n", lines) + "\n";
        return new ConsoleController(new ByteArrayInputStream(typed.getBytes()),
                new PrintStream(captured), () -> nextRoll);
    }

    private String printed() {
        return captured.toString();
    }

    private String id(Intersection spot) {
        return String.valueOf(spot.getId());
    }

    private Intersection firstNeighbour(Intersection spot) {
        return BoardLookup.neighbours(board, spot).get(0);
    }

    private Intersection neighbourOtherThan(Intersection spot, Intersection skip) {
        for (Intersection neighbour : BoardLookup.neighbours(board, spot)) {
            if (neighbour != skip) {
                return neighbour;
            }
        }
        throw new IllegalStateException("no other neighbour");
    }

    private Intersection notNextTo(Intersection spot) {
        for (Intersection other : board.getIntersections()) {
            if (other != spot && !BoardLookup.neighbours(board, spot).contains(other)) {
                return other;
            }
        }
        throw new IllegalStateException("everything is next to it");
    }

    private List<Intersection> spreadOutSpots(int count) {
        List<Intersection> chosen = new ArrayList<>();
        for (Intersection spot : board.getIntersections()) {
            boolean tooClose = false;
            for (Intersection taken : chosen) {
                if (taken == spot || BoardLookup.neighbours(board, taken).contains(spot)) {
                    tooClose = true;
                }
            }
            if (!tooClose) {
                chosen.add(spot);
            }
            if (chosen.size() == count) {
                break;
            }
        }
        return chosen;
    }

    private List<String> setupAnswers() {
        List<String> lines = new ArrayList<>();
        for (Intersection spot : spreadOutSpots(6)) {
            lines.add(id(spot));
            lines.add(id(firstNeighbour(spot)));
        }
        return lines;
    }

    private void giveEachResource(Player player, int amount) {
        for (ResourceType type : ResourceType.values()) {
            player.getHand().add(type, amount);
        }
    }

    private int indexOf(HexTile tile) {
        return board.getTiles().indexOf(tile);
    }

    @Test
    void createGameKeepsAskingUntilTheAnswersAreUsable() {
        List<String> lines = List.of("five", "2", "3", "Alice", "", "Alice", "Bob", "Cara");

        Game created = controllerTyping(lines).createGame();

        assertEquals(3, created.getPlayers().size());
        assertEquals("Alice", created.getPlayers().get(0).getName());
        assertEquals("Cara", created.getPlayers().get(2).getName());
        assertTrue(printed().contains("Please enter a number from 3 to 4."));
        assertTrue(printed().contains("Please type something."));
        assertTrue(printed().contains("That name is taken"));
    }

    @Test
    void setupGivesEveryPlayerTwoSettlementsAndTwoRoads() {
        controllerTyping(setupAnswers()).playSetup(game);

        for (Player player : game.getPlayers()) {
            assertEquals(2, board.getBuildings(player).size());
        }
        int roads = 0;
        for (catan.board.Edge edge : board.getEdges()) {
            if (board.getRoadOwner(edge) != null) {
                roads++;
            }
        }
        assertEquals(6, roads);
        assertTrue(printed().contains("Setup is complete."));
    }

    @Test
    void setupExplainsIllegalPlacementsAndAsksAgain() {
        List<Intersection> spots = spreadOutSpots(6);
        List<String> lines = new ArrayList<>();
        lines.add(id(spots.get(0)));
        lines.add(id(notNextTo(spots.get(0))));
        lines.add(id(firstNeighbour(spots.get(0))));
        lines.add(id(firstNeighbour(spots.get(0))));
        for (int i = 1; i < spots.size(); i++) {
            lines.add(id(spots.get(i)));
            lines.add(id(firstNeighbour(spots.get(i))));
        }

        controllerTyping(lines).playSetup(game);

        assertTrue(printed().contains("The road must touch the settlement just placed"));
        assertTrue(printed().contains("Settlements cannot occupy adjacent intersections"));
        assertEquals(2, board.getBuildings(bob).size());
    }

    @Test
    void playerCanBuildAndBuyFromTheMenu() {
        Intersection home = board.getIntersections().get(0);
        Intersection middle = firstNeighbour(home);
        Intersection far = neighbourOtherThan(middle, home);
        board.placeSettlement(home, alice);
        giveEachResource(alice, 10);
        List<String> lines = List.of(
                "1", id(home), id(middle),
                "1", id(middle), id(far),
                "2", id(far),
                "3", id(home),
                "4",
                "6",
                "7",
                "8",
                "9");

        controllerTyping(lines).playTurns(game);

        assertSame(alice, board.getRoadOwner(BoardLookup.findEdge(board, home, middle)));
        assertSame(alice, board.getRoadOwner(BoardLookup.findEdge(board, middle, far)));
        assertSame(alice, board.getSettlementOwner(far));
        assertTrue(board.getBuilding(home) instanceof City);
        assertEquals(1, alice.getDevelopmentCards().size());
        assertSame(bob, game.getCurrentPlayer());
        assertTrue(printed().contains("Road built on"));
        assertTrue(printed().contains("Settlement built on " + far.getId()));
        assertTrue(printed().contains("City built on " + home.getId()));
        assertTrue(printed().contains("You bought a"));
        assertTrue(printed().contains("<- robber"));
        assertTrue(printed().contains("===== Bob's turn"));
        assertTrue(printed().contains("Game ended early."));
    }

    @Test
    void rollReportsWhoReceivedResources() {
        HexTile tile = board.findTileWithNumber(8).get(0);
        board.placeSettlement(board.getIntersections(tile).get(0), bob);

        controllerTyping(List.of("9")).playTurns(game);

        assertTrue(printed().contains("Alice rolled 8."));
        assertTrue(printed().contains("Bob received 1"));
    }

    @Test
    void rollWithNoBuildingsSaysNobodyReceivedAnything() {
        controllerTyping(List.of("9")).playTurns(game);

        assertTrue(printed().contains("Nobody received any resources."));
    }

    @Test
    void mistakesAreExplainedAndTheTurnCarriesOn() {
        Intersection home = board.getIntersections().get(0);
        List<String> lines = List.of(
                "hello",
                "1", id(home), id(notNextTo(home)), id(home), id(firstNeighbour(home)),
                "5",
                "9");

        controllerTyping(lines).playTurns(game);

        assertTrue(printed().contains("Please enter a number from 1 to 9."));
        assertTrue(printed().contains("Those two intersections are not next to each other."));
        assertTrue(printed().contains("Player does not meet required resources"));
        assertTrue(printed().contains("You have no development cards you can play right now."));
    }

    @Test
    void rollingSevenMakesPlayersDiscardThenMovesTheRobber() {
        nextRoll = 7;
        HexTile target = board.getTiles().get(0);
        HexTile robberStart = board.getRobber().getCurrHexTile();
        board.placeSettlement(board.getIntersections(target).get(0), bob);
        bob.getHand().add(ResourceType.WHEAT, 9);
        List<String> lines = List.of(
                "2",
                "4",
                String.valueOf(indexOf(robberStart)),
                String.valueOf(indexOf(target)), "1",
                "9");

        controllerTyping(lines).playTurns(game);

        assertEquals(4, bob.getHand().amountOfCards(ResourceType.WHEAT));
        assertEquals(1, alice.getHand().amountOfCards(ResourceType.WHEAT));
        assertSame(target, board.getRobber().getCurrHexTile());
        assertTrue(printed().contains("Bob must discard exactly 4 cards"));
        assertTrue(printed().contains("The robber must move to a different hex"));
        assertTrue(printed().contains("Alice stole a card from Bob."));
    }

    @Test
    void yearOfPlentyIsPlayedFromTheMenuAndOnlyOneCardPerTurn() {
        alice.addDevelopmentCard(new DevelopmentCard(DevelopmentCardType.YEAR_OF_PLENTY));
        alice.addDevelopmentCard(new DevelopmentCard(DevelopmentCardType.MONOPOLY));
        List<String> lines = List.of(
                "5", "0",
                "5", "1", "5", "5",
                "5", "1",
                "9");

        ResourceType fifth = ResourceType.values()[4];

        controllerTyping(lines).playTurns(game);

        assertEquals(2, alice.getHand().amountOfCards(fifth));
        assertTrue(printed().contains("Year of plenty played."));
        assertTrue(printed().contains("Only one development card can be played per turn"));
    }

    @Test
    void knightMovesTheRobberAndSteals() {
        alice.addDevelopmentCard(new DevelopmentCard(DevelopmentCardType.KNIGHT));
        HexTile target = board.getTiles().get(0);
        board.placeSettlement(board.getIntersections(target).get(0), bob);
        bob.getHand().add(ResourceType.BRICK, 1);
        nextRoll = 2;
        List<String> lines = List.of("5", "1", String.valueOf(indexOf(target)), "1", "9");

        controllerTyping(lines).playTurns(game);

        assertSame(target, board.getRobber().getCurrHexTile());
        assertEquals(1, alice.getHand().amountOfCards(ResourceType.BRICK));
        assertTrue(printed().contains("Knight played."));
    }

    @Test
    void knightOnAnEmptyHexStealsNothing() {
        alice.addDevelopmentCard(new DevelopmentCard(DevelopmentCardType.KNIGHT));
        HexTile target = board.getTiles().get(0);
        List<String> lines = List.of("5", "1", String.valueOf(indexOf(target)), "9");

        controllerTyping(lines).playTurns(game);

        assertSame(target, board.getRobber().getCurrHexTile());
        assertTrue(printed().contains("Nobody else has a building on that hex"));
    }

    @Test
    void monopolyCollectsTheChosenResource() {
        alice.addDevelopmentCard(new DevelopmentCard(DevelopmentCardType.MONOPOLY));
        bob.getHand().add(ResourceType.WOOD, 3);
        List<String> lines = List.of("5", "1", "4", "9");
        ResourceType fourth = ResourceType.values()[3];
        bob.getHand().add(fourth, 2);
        int expected = bob.getHand().amountOfCards(fourth);

        controllerTyping(lines).playTurns(game);

        assertEquals(expected, alice.getHand().amountOfCards(fourth));
    }

    @Test
    void roadBuildingPlacesTwoRoads() {
        alice.addDevelopmentCard(new DevelopmentCard(DevelopmentCardType.ROAD_BUILDING));
        Intersection home = board.getIntersections().get(0);
        Intersection middle = firstNeighbour(home);
        Intersection far = neighbourOtherThan(middle, home);
        board.placeSettlement(home, alice);
        List<String> lines = List.of("5", "1", id(home), id(middle), id(middle), id(far), "9");

        controllerTyping(lines).playTurns(game);

        assertSame(alice, board.getRoadOwner(BoardLookup.findEdge(board, home, middle)));
        assertSame(alice, board.getRoadOwner(BoardLookup.findEdge(board, middle, far)));
    }

    @Test
    void endingTheTurnWithTenPointsAnnouncesTheWinner() {
        for (Intersection spot : spreadOutSpots(5)) {
            board.placeSettlement(spot, alice);
            board.upgradeToCity(spot, alice);
        }

        controllerTyping(List.of("8")).playTurns(game);

        assertTrue(printed().contains("Alice wins the game!"));
        assertTrue(printed().contains("Alice: 10 victory points"));
    }

    @Test
    void runPlaysFromTheWelcomeThroughSetupToQuitting() {
        List<String> lines = new ArrayList<>(List.of("3", "Alice", "Bob", "Cara"));
        lines.addAll(setupAnswers());
        lines.add("9");

        controllerTyping(lines).run();

        assertTrue(printed().contains("Welcome to Catan!"));
        assertTrue(printed().contains("Setup is complete."));
        assertTrue(printed().contains("===== Alice's turn (turn 1) ====="));
        assertTrue(printed().contains("Game ended early."));
    }

    @Test
    void runStopsCleanlyWhenThereIsNothingLeftToRead() {
        controllerTyping(List.of("3", "Alice")).run();

        assertTrue(printed().contains("Input closed. Goodbye."));
    }
}
