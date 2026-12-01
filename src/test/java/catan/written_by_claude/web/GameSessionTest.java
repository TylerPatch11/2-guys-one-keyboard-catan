/*
 * Tests the web game session: phase order, error messages and the JSON view.
 *
 * UI code in this file: written by Claude Fable 5.1, for UI purposes only.
 */
package catan.written_by_claude.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import catan.Game;
import catan.Player;
import catan.board.Board;
import catan.board.Edge;
import catan.board.HexTile;
import catan.board.Intersection;
import catan.cards.DevelopmentCard;
import catan.cards.DevelopmentCardType;
import catan.resources.ResourceType;
import catan.written_by_claude.BoardLookup;
import catan.written_by_claude.web.GameSession.Phase;

class GameSessionTest {

    private int nextRoll = 8;
    private GameSession session;

    @BeforeEach
    void setUp() {
        session = new GameSession(() -> nextRoll);
    }

    private void startThreePlayerGame() {
        session.newGame(List.of("Alice", "Bob", "Cara"));
    }

    private Board board() {
        return session.getGame().getBoard();
    }

    // An empty intersection with no occupied neighbours.
    private Intersection freeSpot() {
        Board board = board();
        for (Intersection spot : board.getIntersections()) {
            if (board.getSettlementOwner(spot) != null) {
                continue;
            }
            boolean clear = true;
            for (Intersection near : BoardLookup.neighbours(board, spot)) {
                if (board.getSettlementOwner(near) != null) {
                    clear = false;
                }
            }
            if (clear) {
                return spot;
            }
        }
        throw new IllegalStateException("No free spot");
    }

    private void finishSetup() {
        for (int i = 0; i < 6; i++) {
            Intersection spot = freeSpot();
            session.placeSetupSettlement(spot.getId());
            Intersection other = BoardLookup.neighbours(board(), spot).get(0);
            session.placeSetupRoad(spot.getId(), other.getId());
        }
    }

    private Intersection connectedSettlementSpot(Player player) {
        Board board = board();
        for (Intersection spot : board.getIntersections()) {
            if (board.getSettlementOwner(spot) != null || BoardLookup.neighbours(board, spot).stream()
                    .anyMatch(near -> board.getSettlementOwner(near) != null)) {
                continue;
            }
            if (board.hasRoadConnection(spot, player)) {
                return spot;
            }
            for (Edge edge : board.getEdges()) {
                if (board.getRoadOwner(edge) != null) continue;
                Intersection other = edge.first() == spot ? edge.second()
                        : edge.second() == spot ? edge.first() : null;
                if (other != null && board.hasRoadConnection(other, player)) {
                    board.placeRoad(edge, player);
                    return spot;
                }
            }
        }
        throw new IllegalStateException("No connected settlement spot");
    }

    private Player current() {
        return session.getGame().getCurrentPlayer();
    }

    private void give(Player player, ResourceType type, int amount) {
        session.getGame().getBank().payOut(player, type, amount);
    }

    @Test
    void startsInLobbyAndMovesToSetup() {
        assertEquals(Phase.LOBBY, session.getPhase());
        assertTrue(session.toJson().contains("\"phase\":\"LOBBY\""));
        startThreePlayerGame();
        assertEquals(Phase.SETUP_SETTLEMENT, session.getPhase());
        assertEquals("Alice", current().getName());
    }

    @Test
    void rejectsDuplicateAndBlankNames() {
        assertThrows(IllegalArgumentException.class, () -> session.newGame(List.of("A", "A", "B")));
        assertThrows(IllegalArgumentException.class, () -> session.newGame(List.of("A", " ", "B")));
        assertThrows(IllegalStateException.class, () -> session.newGame(List.of("A", "B")));
    }

    @Test
    void actionsOutsideTheirPhaseAreRefusedWithAHint() {
        assertEquals("No game is running",
                assertThrows(IllegalStateException.class, () -> session.roll()).getMessage());
        startThreePlayerGame();
        assertEquals("Place a settlement first",
                assertThrows(IllegalStateException.class, () -> session.roll()).getMessage());
        session.placeSetupSettlement(freeSpot().getId());
        assertEquals("Place a road next to your new settlement first",
                assertThrows(IllegalStateException.class, () -> session.placeSetupSettlement(0)).getMessage());
    }

    @Test
    void setupRotatesThroughEveryPlayerTwiceThenStartsTheGame() {
        startThreePlayerGame();
        finishSetup();
        assertEquals(Phase.ROLL, session.getPhase());
        assertEquals("Alice", current().getName());
        String json = session.toJson();
        assertTrue(json.contains("\"phase\":\"ROLL\""));
        assertTrue(json.contains("\"settlements\":2"));
    }

    @Test
    void setupRoadMustTouchTheNewSettlement() {
        startThreePlayerGame();
        Intersection spot = freeSpot();
        session.placeSetupSettlement(spot.getId());
        Intersection far = null;
        for (Intersection candidate : board().getIntersections()) {
            if (candidate != spot && !BoardLookup.neighbours(board(), spot).contains(candidate)) {
                far = candidate;
                break;
            }
        }
        Intersection farNeighbour = BoardLookup.neighbours(board(), far).get(0);
        int farId = far.getId();
        int farNeighbourId = farNeighbour.getId();
        assertThrows(IllegalArgumentException.class, () -> session.placeSetupRoad(farId, farNeighbourId));
        assertThrows(IllegalArgumentException.class, () -> session.placeSetupRoad(spot.getId(), 99));
        assertEquals(Phase.SETUP_ROAD, session.getPhase());
    }

    @Test
    void rollingMovesToActionsAndEndTurnPassesPlay() {
        startThreePlayerGame();
        finishSetup();
        nextRoll = 8;
        session.roll();
        assertEquals(Phase.ACTIONS, session.getPhase());
        assertTrue(session.toJson().contains("\"lastRoll\":8"));
        assertEquals("You already rolled this turn",
                assertThrows(IllegalStateException.class, () -> session.roll()).getMessage());
        session.endTurn();
        assertEquals(Phase.ROLL, session.getPhase());
        assertEquals("Bob", current().getName());
    }

    @Test
    void rollingSevenWithoutBigHandsGoesStraightToTheRobber() {
        startThreePlayerGame();
        finishSetup();
        nextRoll = 7;
        session.roll();
        assertEquals(Phase.ROBBER, session.getPhase());
        assertEquals("Move the robber first",
                assertThrows(IllegalStateException.class, () -> session.endTurn()).getMessage());

        HexTile robberHex = board().getRobber().getCurrHexTile();
        int sameIndex = board().getTiles().indexOf(robberHex);
        assertThrows(IllegalArgumentException.class, () -> session.moveRobber(sameIndex, null));

        int target = sameIndex == 0 ? 1 : 0;
        List<String> victims = session.victimCandidates(target);
        session.moveRobber(target, victims.isEmpty() ? null : victims.get(0));
        assertEquals(Phase.ACTIONS, session.getPhase());
        assertTrue(session.toJson().contains("\"robber\":true"));
    }

    @Test
    void rollingSevenForcesDiscardsFirst() {
        startThreePlayerGame();
        finishSetup();
        Player bob = session.getGame().getPlayers().get(1);
        give(bob, ResourceType.ORE, 8);
        nextRoll = 7;
        session.roll();
        assertEquals(Phase.DISCARD, session.getPhase());
        assertTrue(session.toJson().contains("\"mustDiscard\":[\"Bob\"]"));
        assertEquals("Bob", activePlayerFromJson());

        Map<ResourceType, Integer> wrong = new EnumMap<>(ResourceType.class);
        wrong.put(ResourceType.ORE, 1);
        assertThrows(IllegalArgumentException.class, () -> session.discard("Bob", wrong));
        assertThrows(IllegalStateException.class, () -> session.discard("Alice", wrong));

        int required = bob.getHand().totalAmountOfCards() / 2;
        Map<ResourceType, Integer> right = new EnumMap<>(ResourceType.class);
        right.put(ResourceType.ORE, required);
        session.discard("Bob", right);
        assertEquals(Phase.ROBBER, session.getPhase());
    }

    private String activePlayerFromJson() {
        String json = session.toJson();
        int start = json.indexOf("\"activePlayer\":\"") + "\"activePlayer\":\"".length();
        return json.substring(start, json.indexOf('"', start));
    }

    @Test
    void buildingNeedsResourcesAndReportsInTheLog() {
        startThreePlayerGame();
        finishSetup();
        nextRoll = 2;
        session.roll();
        Player alice = current();
        Intersection mine = null;
        for (Intersection spot : board().getIntersections()) {
            if (board().getSettlementOwner(spot) == alice) {
                mine = spot;
                break;
            }
        }
        Intersection neighbour = null;
        for (Intersection near : BoardLookup.neighbours(board(), mine)) {
            Edge edge = BoardLookup.findEdge(board(), mine, near);
            if (board().getRoadOwner(edge) == null) {
                neighbour = near;
                break;
            }
        }
        int from = mine.getId();
        int to = neighbour.getId();

        alice.getHand().removeAll(snapshot(alice));
        assertThrows(IllegalStateException.class, () -> session.buildRoad(from, to));
        give(alice, ResourceType.WOOD, 1);
        give(alice, ResourceType.BRICK, 1);
        session.buildRoad(from, to);
        assertTrue(session.toJson().contains("Alice built a road."));

        give(alice, ResourceType.WHEAT, 2);
        give(alice, ResourceType.ORE, 3);
        session.buildCity(from);
        assertTrue(session.toJson().contains("\"building\":\"city\""));
        assertTrue(session.toJson().contains("\"cities\":1"));
    }

    private Map<ResourceType, Integer> snapshot(Player player) {
        Map<ResourceType, Integer> held = new EnumMap<>(ResourceType.class);
        for (ResourceType type : ResourceType.values()) {
            int amount = player.getHand().amountOfCards(type);
            if (amount > 0) {
                held.put(type, amount);
            }
        }
        return held;
    }

    @Test
    void developmentCardsCanBeBoughtAndPlayedWithPresetChoices() {
        startThreePlayerGame();
        finishSetup();
        nextRoll = 2;
        session.roll();
        Player alice = current();
        give(alice, ResourceType.WHEAT, 1);
        give(alice, ResourceType.ORE, 1);
        give(alice, ResourceType.SHEEP, 1);
        session.buyDevelopmentCard();
        assertEquals(1, alice.getDevelopmentCards().size());
        assertTrue(session.toJson().contains("\"playable\":false"));

        // Cards wait a turn, so play around the table once.
        session.endTurn();
        nextRoll = 2;
        session.roll();
        session.endTurn();
        session.roll();
        session.endTurn();
        session.roll();
        assertEquals(alice, current());

        DevelopmentCardType type = alice.getDevelopmentCards().get(0).getType();
        List<ResourceType> none = new ArrayList<>();
        List<int[]> noRoads = new ArrayList<>();
        if (type == DevelopmentCardType.VICTORY_POINT) {
            assertThrows(IllegalArgumentException.class,
                    () -> session.playDevelopmentCard(type, null, null, none, noRoads));
            return;
        }
        if (type == DevelopmentCardType.MONOPOLY || type == DevelopmentCardType.YEAR_OF_PLENTY) {
            assertThrows(IllegalArgumentException.class,
                    () -> session.playDevelopmentCard(type, null, null, none, noRoads));
            session.playDevelopmentCard(type, null, null, List.of(ResourceType.WHEAT), noRoads);
        } else if (type == DevelopmentCardType.KNIGHT) {
            assertThrows(IllegalArgumentException.class,
                    () -> session.playDevelopmentCard(type, null, null, none, noRoads));
            int robberIndex = board().getTiles().indexOf(board().getRobber().getCurrHexTile());
            int target = robberIndex == 0 ? 1 : 0;
            List<String> victims = session.victimCandidates(target);
            session.playDevelopmentCard(type, target, victims.isEmpty() ? null : victims.get(0), none, noRoads);
        } else {
            assertThrows(IllegalArgumentException.class,
                    () -> session.playDevelopmentCard(type, null, null, none, noRoads));
            List<int[]> roads = twoFreeRoadsFor(alice);
            session.playDevelopmentCard(type, null, null, none, roads);
        }
        DevelopmentCard card = alice.getDevelopmentCards().get(0);
        assertTrue(card.isPlayed());
        assertTrue(session.toJson().contains("played"));
    }

    private List<int[]> twoFreeRoadsFor(Player player) {
        List<int[]> roads = new ArrayList<>();
        for (Edge edge : board().getEdges()) {
            if (board().getRoadOwner(edge) == null && roads.size() < 2) {
                roads.add(new int[]{edge.first().getId(), edge.second().getId()});
            }
        }
        return roads;
    }

    @Test
    void victoryTargetMustBeBetweenThreeAndTen() {
        assertEquals(10, session.getPointsToWin());
        assertThrows(IllegalArgumentException.class, () -> session.setPointsToWin(2));
        assertThrows(IllegalArgumentException.class, () -> session.setPointsToWin(11));
        assertThrows(IllegalArgumentException.class, () -> session.newGame(List.of("A", "B", "C"), 0));
        session.setPointsToWin(5);
        assertEquals(5, session.getPointsToWin());
        startThreePlayerGame();
        assertTrue(session.toJson().contains("\"pointsToWin\":5"));
        assertTrue(session.toJson().contains("first to 5 points"));
    }

    @Test
    void aShorterTargetEndsTheGameAtTheEndOfTheWinningTurn() {
        session.newGame(List.of("Alice", "Bob", "Cara"), 3);
        finishSetup();
        nextRoll = 2;
        session.roll();
        Player alice = current();
        assertEquals(2, session.getGame().getBoard().getBuildings(alice).size());

        // Two settlements score 2, so one more settlement reaches the target of 3.
        give(alice, ResourceType.WOOD, 1);
        give(alice, ResourceType.BRICK, 1);
        give(alice, ResourceType.WHEAT, 1);
        give(alice, ResourceType.SHEEP, 1);
        session.buildSettlement(connectedSettlementSpot(alice).getId());
        assertEquals(Phase.ACTIONS, session.getPhase());

        session.endTurn();
        assertEquals(Phase.FINISHED, session.getPhase());
        assertTrue(session.toJson().contains("\"winner\":\"Alice\""));
        assertTrue(session.toJson().contains("Alice wins the game with 3 points!"));
        assertEquals("The game is over",
                assertThrows(IllegalStateException.class, () -> session.roll()).getMessage());
    }

    @Test
    void raisingTheTargetMidGameKeepsPlaying() {
        session.newGame(List.of("Alice", "Bob", "Cara"), 3);
        finishSetup();
        nextRoll = 2;
        session.roll();
        Player alice = current();
        give(alice, ResourceType.WOOD, 1);
        give(alice, ResourceType.BRICK, 1);
        give(alice, ResourceType.WHEAT, 1);
        give(alice, ResourceType.SHEEP, 1);
        session.buildSettlement(connectedSettlementSpot(alice).getId());
        session.setPointsToWin(4);
        assertTrue(session.toJson().contains("Victory target changed"));
        session.endTurn();
        assertEquals(Phase.ROLL, session.getPhase());
        assertEquals("Bob", current().getName());
    }

    @Test
    void resetReturnsToTheLobby() {
        startThreePlayerGame();
        session.reset();
        assertEquals(Phase.LOBBY, session.getPhase());
        assertFalse(session.toJson().contains("players"));
    }

    @Test
    void jsonDescribesTheWholeBoard() {
        startThreePlayerGame();
        String json = session.toJson();
        assertNotNull(json);
        assertTrue(json.contains("\"tiles\":["));
        assertTrue(json.contains("\"type\":\"DESERT\""));
        assertTrue(json.contains("\"intersections\":["));
        assertTrue(json.contains("\"edges\":["));
        assertTrue(json.contains("\"costs\":{\"ROAD\":{\"WOOD\":1,\"BRICK\":1}"));
        assertTrue(json.contains("\"bank\":{\"WHEAT\":19"));
        assertEquals(Game.class, session.getGame().getClass());
    }
}
