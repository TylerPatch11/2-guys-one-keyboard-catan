package catan.turns;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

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
import catan.cards.PlayerChoices;
import catan.pieces.City;
import catan.resources.ResourceType;

class TurnServiceTest {

    private Game game;
    private Board board;
    private Player alice;
    private Player bob;
    private Player cara;
    private int nextRoll;
    private TurnService turns;
    private FakeChoices choices;

    @BeforeEach
    void setUp() {
        game = new GameBuilder().addPlayer("Alice").addPlayer("Bob").addPlayer("Cara").build();
        board = game.getBoard();
        alice = game.getPlayers().get(0);
        bob = game.getPlayers().get(1);
        cara = game.getPlayers().get(2);
        nextRoll = 8;
        turns = new TurnService(game, () -> nextRoll);
        choices = new FakeChoices();
    }

    private static class FakeChoices implements PlayerChoices {
        HexTile robberHex;
        Player victim;
        List<ResourceType> resources = new ArrayList<>();
        List<Edge> roads = new ArrayList<>();

        public HexTile chooseRobberHex() {
            return robberHex;
        }

        public Player chooseVictim(HexTile hex) {
            return victim;
        }

        public ResourceType chooseResource() {
            return resources.remove(0);
        }

        public Edge chooseRoadLocation() {
            return roads.remove(0);
        }
    }

    private void giveEachResource(Player player, int amount) {
        for (ResourceType type : ResourceType.values()) {
            player.getHand().add(type, amount);
        }
    }

    private int bankHolds(ResourceType type) {
        int amount = 0;
        while (game.getBank().canPay(type, amount + 1)) {
            amount++;
        }
        return amount;
    }

    private ResourceType resourceOf(HexTile tile) {
        return ResourceType.valueOf(tile.getHexType().name());
    }

    private HexTile hexWithoutRobber() {
        for (HexTile tile : board.getTiles()) {
            if (tile != board.getRobber().getCurrHexTile()) {
                return tile;
            }
        }
        throw new IllegalStateException("every hex has the robber");
    }

    private Edge edgeAt(Intersection spot, Edge skip) {
        for (Edge edge : board.getEdges()) {
            if (edge != skip && (edge.first() == spot || edge.second() == spot)) {
                return edge;
            }
        }
        throw new IllegalStateException("no edge found");
    }

    private Intersection otherEnd(Edge edge, Intersection spot) {
        if (edge.first() == spot) {
            return edge.second();
        }
        return edge.first();
    }

    // places settlements wherever the distance rule allows and returns the spots
    private List<Intersection> placeSettlements(Player player, int count) {
        List<Intersection> placed = new ArrayList<>();
        for (Intersection spot : board.getIntersections()) {
            if (placed.size() == count) {
                break;
            }
            try {
                board.placeSettlement(spot, player);
                placed.add(spot);
            } catch (IllegalArgumentException tooClose) {
                // try the next intersection
            }
        }
        return placed;
    }

    //  rolling and production 

    @Test
    void testingDiceWhenAlwaysEight() {
        Dice alwaysEight = () -> 8;
        TurnService eightTurns = new TurnService(game, alwaysEight);
        assertEquals(8, eightTurns.rollDice());
    }

    @Test
    void settlementOnTheRolledHexGetsOneCard() {
        HexTile tile = board.findTileWithNumber(8).get(0);
        board.placeSettlement(board.getIntersections(tile).get(0), alice);

        turns.rollDice();

        assertEquals(1, alice.getHand().amountOfCards(resourceOf(tile)));
        assertEquals(1, alice.getHand().totalAmountOfCards());
        assertEquals(18, bankHolds(resourceOf(tile)));
    }

    @Test
    void cityOnTheRolledHexGetsTwoCards() {
        HexTile tile = board.findTileWithNumber(8).get(0);
        Intersection spot = board.getIntersections(tile).get(0);
        board.placeSettlement(spot, alice);
        board.upgradeToCity(spot, alice);

        turns.rollDice();

        assertEquals(2, alice.getHand().amountOfCards(resourceOf(tile)));
    }

    @Test
    void playersWithoutABuildingOnTheHexGetNothing() {
        HexTile tile = board.findTileWithNumber(8).get(0);
        board.placeSettlement(board.getIntersections(tile).get(0), alice);

        turns.rollDice();

        assertEquals(0, bob.getHand().totalAmountOfCards());
        assertEquals(0, cara.getHand().totalAmountOfCards());
    }

    @Test
    void rollingSevenProducesNothing() {
        HexTile tile = board.findTileWithNumber(8).get(0);
        board.placeSettlement(board.getIntersections(tile).get(0), alice);
        nextRoll = 7;

        assertEquals(7, turns.rollDice());
        assertEquals(0, alice.getHand().totalAmountOfCards());
    }

    @Test
    void robberBlocksTheHexItSitsOn() {
        HexTile tile = board.findTileWithNumber(8).get(0);
        board.placeSettlement(board.getIntersections(tile).get(0), alice);
        turns.moveRobber(tile, null);

        turns.rollDice();

        assertEquals(0, alice.getHand().totalAmountOfCards());
    }

    // ---------- robber ----------

    @Test
    void moveRobberMovesItAndStealsOneCard() {
        HexTile target = hexWithoutRobber();
        board.placeSettlement(board.getIntersections(target).get(0), bob);
        bob.getHand().add(ResourceType.ORE, 3);

        turns.moveRobber(target, bob);

        assertSame(target, board.getRobber().getCurrHexTile());
        assertEquals(1, alice.getHand().amountOfCards(ResourceType.ORE));
        assertEquals(2, bob.getHand().amountOfCards(ResourceType.ORE));
    }

    @Test
    void moveRobberStealsNothingFromAnEmptyHand() {
        HexTile target = hexWithoutRobber();
        board.placeSettlement(board.getIntersections(target).get(0), bob);
        turns.moveRobber(target, bob);

        assertEquals(0, alice.getHand().totalAmountOfCards());
    }

    @Test
    void moveRobberWithNoVictimOnlyMovesTheRobber() {
        HexTile target = hexWithoutRobber();

        turns.moveRobber(target, null);

        assertSame(target, board.getRobber().getCurrHexTile());
        assertEquals(0, alice.getHand().totalAmountOfCards());
    }

    @Test
    void robberRejectsVictimWithoutBuildingOnChosenHex() {
        HexTile target = hexWithoutRobber();
        HexTile start = board.getRobber().getCurrHexTile();
        Intersection elsewhere = board.getIntersections().stream()
                .filter(spot -> !board.getIntersections(target).contains(spot))
                .findFirst().orElseThrow();
        board.placeSettlement(elsewhere, bob);
        bob.getHand().add(ResourceType.ORE, 3);

        assertThrows(IllegalArgumentException.class, () -> turns.moveRobber(target, bob));
        assertSame(start, board.getRobber().getCurrHexTile());
        assertEquals(3, bob.getHand().amountOfCards(ResourceType.ORE));
        assertEquals(0, alice.getHand().totalAmountOfCards());
    }

    @Test
    void robberCanStealFromCityOwnerOnChosenHex() {
        HexTile target = hexWithoutRobber();
        Intersection spot = board.getIntersections(target).get(0);
        board.placeSettlement(spot, bob);
        board.upgradeToCity(spot, bob);
        bob.getHand().add(ResourceType.ORE, 1);

        turns.moveRobber(target, bob);

        assertEquals(1, alice.getHand().amountOfCards(ResourceType.ORE));
        assertEquals(0, bob.getHand().totalAmountOfCards());
    }

    @Test
    void robberCannotStayOnTheSameHex() {
        HexTile current = board.getRobber().getCurrHexTile();

        assertThrows(IllegalArgumentException.class, () -> turns.moveRobber(current, null));
        assertSame(current, board.getRobber().getCurrHexTile());
    }

    @Test
    void playerCannotStealFromThemselves() {
        HexTile start = board.getRobber().getCurrHexTile();
        alice.getHand().add(ResourceType.WOOD, 2);

        assertThrows(IllegalArgumentException.class, () -> turns.moveRobber(hexWithoutRobber(), alice));
        assertSame(start, board.getRobber().getCurrHexTile());
        assertEquals(2, alice.getHand().totalAmountOfCards());
    }

    //  discarding on a 7 

    @Test
    void sevenCardsOrFewerDoNotDiscard() {
        alice.getHand().add(ResourceType.WHEAT, 7);

        assertEquals(0, turns.cardsToDiscard(alice));
        assertThrows(IllegalStateException.class,
                () -> turns.discard(alice, Map.of(ResourceType.WHEAT, 3)));
        assertEquals(7, alice.getHand().totalAmountOfCards());
    }

    @Test
    void moreThanSevenCardsDiscardsHalfRoundedDown() {
        alice.getHand().add(ResourceType.WHEAT, 9);

        assertEquals(4, turns.cardsToDiscard(alice));
    }

    @Test
    void discardMovesTheCardsToTheBank() {
        alice.getHand().add(ResourceType.WHEAT, 7);
        alice.getHand().add(ResourceType.SHEEP, 2);

        turns.discard(alice, Map.of(ResourceType.WHEAT, 3, ResourceType.SHEEP, 1));

        assertEquals(4, alice.getHand().amountOfCards(ResourceType.WHEAT));
        assertEquals(1, alice.getHand().amountOfCards(ResourceType.SHEEP));
        assertEquals(22, bankHolds(ResourceType.WHEAT));
        assertEquals(20, bankHolds(ResourceType.SHEEP));
    }

    @Test
    void discardRejectsTheWrongNumberOfCards() {
        alice.getHand().add(ResourceType.WHEAT, 9);

        assertThrows(IllegalArgumentException.class,
                () -> turns.discard(alice, Map.of(ResourceType.WHEAT, 3)));
        assertThrows(IllegalArgumentException.class,
                () -> turns.discard(alice, Map.of(ResourceType.WHEAT, 5)));
        assertEquals(9, alice.getHand().totalAmountOfCards());
    }

    @Test
    void discardRejectsCardsThePlayerDoesNotHold() {
        alice.getHand().add(ResourceType.WHEAT, 9);

        assertThrows(IllegalArgumentException.class,
                () -> turns.discard(alice, Map.of(ResourceType.ORE, 4)));
        assertEquals(9, alice.getHand().totalAmountOfCards());
    }

    @Test
    void discardRejectsNegativeAmounts() {
        alice.getHand().add(ResourceType.WHEAT, 9);

        assertThrows(IllegalArgumentException.class,
                () -> turns.discard(alice, Map.of(ResourceType.WHEAT, 5, ResourceType.ORE, -1)));
        assertEquals(9, alice.getHand().totalAmountOfCards());
    }

    //  dev card actions 

    @Test
    void monopolizeTakesThatResourceFromEveryOtherPlayer() {
        alice.getHand().add(ResourceType.WHEAT, 1);
        bob.getHand().add(ResourceType.WHEAT, 2);
        bob.getHand().add(ResourceType.WOOD, 4);
        cara.getHand().add(ResourceType.WHEAT, 5);

        turns.monopolize(ResourceType.WHEAT);

        assertEquals(8, alice.getHand().amountOfCards(ResourceType.WHEAT));
        assertEquals(0, bob.getHand().amountOfCards(ResourceType.WHEAT));
        assertEquals(0, cara.getHand().amountOfCards(ResourceType.WHEAT));
        assertEquals(4, bob.getHand().amountOfCards(ResourceType.WOOD));
    }

    @Test
    void takeFromBankGivesTheCurrentPlayerOneCard() {
        turns.takeFromBank(ResourceType.SHEEP);

        assertEquals(1, alice.getHand().amountOfCards(ResourceType.SHEEP));
        assertEquals(18, bankHolds(ResourceType.SHEEP));
    }

    @Test
    void takeFromBankThrowsWhenThePileIsEmpty() {
        for (int i = 0; i < 19; i++) {
            turns.takeFromBank(ResourceType.SHEEP);
        }

        assertThrows(IllegalArgumentException.class, () -> turns.takeFromBank(ResourceType.SHEEP));
    }

    @Test
    void placeFreeRoadPlacesARoadWithoutCharging() {
        Intersection home = board.getIntersections().get(0);
        board.placeSettlement(home, alice);
        Edge edge = edgeAt(home, null);
        giveEachResource(alice, 1);

        turns.placeFreeRoad(edge);

        assertSame(alice, board.getRoadOwner(edge));
        assertEquals(5, alice.getHand().totalAmountOfCards());
    }

    //  building 

    @Test
    void buildRoadPlacesTheRoadAndChargesWoodAndBrick() {
        Intersection home = board.getIntersections().get(0);
        board.placeSettlement(home, alice);
        Edge edge = edgeAt(home, null);
        giveEachResource(alice, 2);

        turns.buildRoad(edge);

        assertSame(alice, board.getRoadOwner(edge));
        assertEquals(1, alice.getHand().amountOfCards(ResourceType.WOOD));
        assertEquals(1, alice.getHand().amountOfCards(ResourceType.BRICK));
        assertEquals(8, alice.getHand().totalAmountOfCards());
        assertEquals(20, bankHolds(ResourceType.WOOD));
        assertEquals(20, bankHolds(ResourceType.BRICK));
    }

    @Test
    void buildRoadThrowsWhenThePlayerCannotAffordIt() {
        Intersection home = board.getIntersections().get(0);
        board.placeSettlement(home, alice);
        Edge edge = edgeAt(home, null);

        assertThrows(IllegalStateException.class, () -> turns.buildRoad(edge));
        assertNull(board.getRoadOwner(edge));
    }

    @Test
    void buildRoadOnATakenEdgeChargesNothing() {
        Intersection home = board.getIntersections().get(0);
        board.placeSettlement(home, alice);
        Edge edge = edgeAt(home, null);
        board.placeRoad(edge, alice);
        giveEachResource(alice, 2);

        assertThrows(IllegalArgumentException.class, () -> turns.buildRoad(edge));
        assertEquals(10, alice.getHand().totalAmountOfCards());
    }

    @Test
    void buildSettlementPlacesItAndChargesFourCards() {
        // a settlement two roads away from an existing one, so it is legal
        Intersection home = board.getIntersections().get(0);
        board.placeSettlement(home, alice);
        Edge firstRoad = edgeAt(home, null);
        Intersection middle = otherEnd(firstRoad, home);
        Edge secondRoad = edgeAt(middle, firstRoad);
        Intersection target = otherEnd(secondRoad, middle);
        board.placeRoad(firstRoad, alice);
        board.placeRoad(secondRoad, alice);
        giveEachResource(alice, 2);

        turns.buildSettlement(target);

        assertSame(alice, board.getSettlementOwner(target));
        assertEquals(1, alice.getHand().amountOfCards(ResourceType.WOOD));
        assertEquals(1, alice.getHand().amountOfCards(ResourceType.BRICK));
        assertEquals(1, alice.getHand().amountOfCards(ResourceType.WHEAT));
        assertEquals(1, alice.getHand().amountOfCards(ResourceType.SHEEP));
        assertEquals(2, alice.getHand().amountOfCards(ResourceType.ORE));
    }

    @Test
    void buildSettlementRejectsDisconnectedIntersectionWithoutCharging() {
        Intersection spot = board.getIntersections().get(0);
        giveEachResource(alice, 2);

        assertThrows(IllegalArgumentException.class, () -> turns.buildSettlement(spot));
        assertNull(board.getSettlementOwner(spot));
        assertEquals(10, alice.getHand().totalAmountOfCards());
        assertEquals(19, bankHolds(ResourceType.WOOD));
    }

    @Test
    void buildSettlementRejectsConnectionToOpponentRoad() {
        Intersection home = board.getIntersections().get(0);
        Edge firstRoad = edgeAt(home, null);
        Intersection middle = otherEnd(firstRoad, home);
        Edge secondRoad = edgeAt(middle, firstRoad);
        Intersection target = otherEnd(secondRoad, middle);
        board.placeSettlement(home, bob);
        board.placeRoad(firstRoad, bob);
        board.placeRoad(secondRoad, bob);
        giveEachResource(alice, 2);

        assertThrows(IllegalArgumentException.class, () -> turns.buildSettlement(target));
        assertNull(board.getSettlementOwner(target));
        assertEquals(10, alice.getHand().totalAmountOfCards());
    }

    @Test
    void buildSettlementThrowsWhenThePlayerCannotAffordIt() {
        Intersection spot = board.getIntersections().get(0);

        assertThrows(IllegalStateException.class, () -> turns.buildSettlement(spot));
        assertNull(board.getSettlementOwner(spot));
    }

    @Test
    void buildSettlementNextToAnotherChargesNothing() {
        Intersection home = board.getIntersections().get(0);
        board.placeSettlement(home, bob);
        Intersection neighbour = otherEnd(edgeAt(home, null), home);
        giveEachResource(alice, 2);

        assertThrows(IllegalArgumentException.class, () -> turns.buildSettlement(neighbour));
        assertEquals(10, alice.getHand().totalAmountOfCards());
    }

    @Test
    void buildCityUpgradesTheSettlementAndChargesWheatAndOre() {
        Intersection spot = board.getIntersections().get(0);
        board.placeSettlement(spot, alice);
        giveEachResource(alice, 3);

        turns.buildCity(spot);

        assertTrue(board.getBuilding(spot) instanceof City);
        assertEquals(1, alice.getHand().amountOfCards(ResourceType.WHEAT));
        assertEquals(0, alice.getHand().amountOfCards(ResourceType.ORE));
        assertEquals(10, alice.getHand().totalAmountOfCards());
    }

    @Test
    void buildCityThrowsWhenThePlayerCannotAffordIt() {
        Intersection spot = board.getIntersections().get(0);
        board.placeSettlement(spot, alice);

        assertThrows(IllegalStateException.class, () -> turns.buildCity(spot));
        assertFalse(board.getBuilding(spot) instanceof City);
    }

    @Test
    void buildCityWithoutASettlementChargesNothing() {
        Intersection spot = board.getIntersections().get(0);
        giveEachResource(alice, 3);

        assertThrows(IllegalArgumentException.class, () -> turns.buildCity(spot));
        assertEquals(15, alice.getHand().totalAmountOfCards());
    }

    //  buying dev cards 

    @Test
    void buyDevelopmentCardGivesACardAndChargesThreeCards() {
        giveEachResource(alice, 1);

        turns.buyDevelopmentCard();

        assertEquals(1, alice.getDevelopmentCards().size());
        assertEquals(1, alice.getHand().amountOfCards(ResourceType.WOOD));
        assertEquals(1, alice.getHand().amountOfCards(ResourceType.BRICK));
        assertEquals(2, alice.getHand().totalAmountOfCards());
        assertEquals(24, game.getDevelopmentCardDeck().size());
        assertEquals(20, bankHolds(ResourceType.ORE));
    }

    @Test
    void buyDevelopmentCardThrowsWhenThePlayerCannotAffordIt() {
        assertThrows(IllegalStateException.class, () -> turns.buyDevelopmentCard());
        assertEquals(0, alice.getDevelopmentCards().size());
        assertEquals(25, game.getDevelopmentCardDeck().size());
    }

    @Test
    void buyDevelopmentCardThrowsWhenTheDeckIsEmpty() {
        giveEachResource(alice, 30);
        for (int i = 0; i < 25; i++) {
            turns.buyDevelopmentCard();
        }
        int handBefore = alice.getHand().totalAmountOfCards();

        assertThrows(IllegalStateException.class, () -> turns.buyDevelopmentCard());
        assertEquals(25, alice.getDevelopmentCards().size());
        assertEquals(handBefore, alice.getHand().totalAmountOfCards());
    }

    @Test
    void cardBoughtThisTurnCannotBePlayedThisTurn() {
        giveEachResource(alice, 1);
        turns.buyDevelopmentCard();
        DevelopmentCardType bought = alice.getDevelopmentCards().get(0).getType();

        assertThrows(IllegalArgumentException.class, () -> turns.playDevelopmentCard(bought, choices));
        assertFalse(alice.getDevelopmentCards().get(0).isPlayed());
    }

    //  playing dev cards 

    @Test
    void playDevelopmentCardRunsTheEffectAndMarksTheCardPlayed() {
        alice.addDevelopmentCard(new DevelopmentCard(DevelopmentCardType.YEAR_OF_PLENTY));
        choices.resources.add(ResourceType.ORE);
        choices.resources.add(ResourceType.WHEAT);

        turns.playDevelopmentCard(DevelopmentCardType.YEAR_OF_PLENTY, choices);

        assertEquals(1, alice.getHand().amountOfCards(ResourceType.ORE));
        assertEquals(1, alice.getHand().amountOfCards(ResourceType.WHEAT));
        assertTrue(alice.getDevelopmentCards().get(0).isPlayed());
    }

    @Test
    void playingAKnightMovesTheRobberAndSteals() {
        alice.addDevelopmentCard(new DevelopmentCard(DevelopmentCardType.KNIGHT));
        bob.getHand().add(ResourceType.BRICK, 1);
        choices.robberHex = hexWithoutRobber();
        choices.victim = bob;
        board.placeSettlement(board.getIntersections(choices.robberHex).get(0), bob);

        turns.playDevelopmentCard(DevelopmentCardType.KNIGHT, choices);

        assertSame(choices.robberHex, board.getRobber().getCurrHexTile());
        assertEquals(1, alice.getHand().amountOfCards(ResourceType.BRICK));
    }

    @Test
    void playingMonopolyCollectsTheChosenResource() {
        alice.addDevelopmentCard(new DevelopmentCard(DevelopmentCardType.MONOPOLY));
        bob.getHand().add(ResourceType.SHEEP, 2);
        cara.getHand().add(ResourceType.SHEEP, 3);
        choices.resources.add(ResourceType.SHEEP);

        turns.playDevelopmentCard(DevelopmentCardType.MONOPOLY, choices);

        assertEquals(5, alice.getHand().amountOfCards(ResourceType.SHEEP));
    }

    @Test
    void playingRoadBuildingPlacesTwoRoads() {
        alice.addDevelopmentCard(new DevelopmentCard(DevelopmentCardType.ROAD_BUILDING));
        Intersection home = board.getIntersections().get(0);
        board.placeSettlement(home, alice);
        Edge firstRoad = edgeAt(home, null);
        Edge secondRoad = edgeAt(otherEnd(firstRoad, home), firstRoad);
        choices.roads.add(firstRoad);
        choices.roads.add(secondRoad);

        turns.playDevelopmentCard(DevelopmentCardType.ROAD_BUILDING, choices);

        assertSame(alice, board.getRoadOwner(firstRoad));
        assertSame(alice, board.getRoadOwner(secondRoad));
    }

    @Test
    void playDevelopmentCardThrowsWhenThePlayerDoesNotHoldIt() {
        assertThrows(IllegalArgumentException.class,
                () -> turns.playDevelopmentCard(DevelopmentCardType.KNIGHT, choices));
    }

    @Test
    void victoryPointCardsCannotBePlayed() {
        alice.addDevelopmentCard(new DevelopmentCard(DevelopmentCardType.VICTORY_POINT));

        assertThrows(IllegalArgumentException.class,
                () -> turns.playDevelopmentCard(DevelopmentCardType.VICTORY_POINT, choices));
    }

    @Test
    void onlyOneDevelopmentCardPerTurn() {
        alice.addDevelopmentCard(new DevelopmentCard(DevelopmentCardType.YEAR_OF_PLENTY));
        alice.addDevelopmentCard(new DevelopmentCard(DevelopmentCardType.MONOPOLY));
        choices.resources.add(ResourceType.ORE);
        choices.resources.add(ResourceType.ORE);
        turns.playDevelopmentCard(DevelopmentCardType.YEAR_OF_PLENTY, choices);

        assertThrows(IllegalStateException.class,
                () -> turns.playDevelopmentCard(DevelopmentCardType.MONOPOLY, choices));
        assertFalse(alice.getDevelopmentCards().get(1).isPlayed());
    }

    @Test
    void anotherDevelopmentCardCanBePlayedOnALaterTurn() {
        alice.addDevelopmentCard(new DevelopmentCard(DevelopmentCardType.YEAR_OF_PLENTY));
        alice.addDevelopmentCard(new DevelopmentCard(DevelopmentCardType.MONOPOLY));
        choices.resources.add(ResourceType.ORE);
        choices.resources.add(ResourceType.ORE);
        turns.playDevelopmentCard(DevelopmentCardType.YEAR_OF_PLENTY, choices);
        turns.endTurn();
        turns.endTurn();
        turns.endTurn();
        choices.resources.add(ResourceType.BRICK);

        turns.playDevelopmentCard(DevelopmentCardType.MONOPOLY, choices);

        assertSame(alice, game.getCurrentPlayer());
        assertTrue(alice.getDevelopmentCards().get(1).isPlayed());
    }

    //  ending the turn 

    @Test
    void endTurnPassesToTheNextPlayerWhenNobodyHasWon() {
        Optional<Player> winner = turns.endTurn();

        assertTrue(winner.isEmpty());
        assertSame(bob, game.getCurrentPlayer());
        assertEquals(2, game.getTurnNumber());
    }

    @Test
    void endTurnWrapsBackToTheFirstPlayer() {
        turns.endTurn();
        turns.endTurn();
        turns.endTurn();

        assertSame(alice, game.getCurrentPlayer());
    }

    @Test
    void endTurnReturnsTheWinnerAndKeepsTheirTurn() {
        // five cities are worth ten points
        for (Intersection spot : placeSettlements(alice, 5)) {
            board.upgradeToCity(spot, alice);
        }

        Optional<Player> winner = turns.endTurn();

        assertTrue(winner.isPresent());
        assertSame(alice, winner.get());
        assertSame(alice, game.getCurrentPlayer());
    }

    @Test
    void endTurnDoesNotDeclareAWinnerBelowTenPoints() {
        List<Intersection> spots = placeSettlements(alice, 5);
        for (int i = 0; i < 4; i++) {
            board.upgradeToCity(spots.get(i), alice);
        }

        assertTrue(turns.endTurn().isEmpty());
    }
}
