package catan.board;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import catan.GameBuilder;
import catan.Player;
import catan.turns.GameSetupService;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BoardTest {
    @Test
    void roadConnectsToOwnBuildingOrRoad() {
        Board board = Board.getNewBuilder(new HexTileFactory()).build();
        Player player = new Player("Alice");
        List<Intersection> corners = board.getIntersections(board.getTiles().get(0));
        List<Edge> sides = board.getEdges(board.getTiles().get(0));
        board.placeSettlement(corners.get(0), player);
        board.placeRoad(sides.get(0), player);
        board.placeRoad(sides.get(1), player);
        board.upgradeToCity(corners.get(0), player);
        board.placeRoad(sides.get(5), player);

        assertSame(player, board.getRoadOwner(sides.get(0)));
        assertSame(player, board.getRoadOwner(sides.get(1)));
        assertSame(player, board.getRoadOwner(sides.get(5)));
    }

    @Test
    void rejectsDisconnectedRoadAndRoadConnectedOnlyToOpponent() {
        Board board = Board.getNewBuilder(new HexTileFactory()).build();
        Player player = new Player("Alice");
        Player opponent = new Player("Bob");
        List<Intersection> corners = board.getIntersections(board.getTiles().get(0));
        List<Edge> sides = board.getEdges(board.getTiles().get(0));
        assertThrows(IllegalArgumentException.class, () -> board.placeRoad(sides.get(0), player));
        board.placeSettlement(corners.get(0), opponent);
        board.placeRoad(sides.get(0), opponent);
        assertThrows(IllegalArgumentException.class, () -> board.placeRoad(sides.get(1), player));
        assertThrows(IllegalArgumentException.class, () -> board.placeRoad(sides.get(5), player));
        assertNull(board.getRoadOwner(sides.get(1)));
        assertNull(board.getRoadOwner(sides.get(5)));
    }

    @Test
    void opponentBuildingBlocksRoadExtension() {
        Board board = Board.getNewBuilder(new HexTileFactory()).build();
        Player player = new Player("Alice");
        Player opponent = new Player("Bob");
        List<Intersection> corners = board.getIntersections(board.getTiles().get(0));
        List<Edge> sides = board.getEdges(board.getTiles().get(0));
        board.placeSettlement(corners.get(0), player);
        board.placeRoad(sides.get(0), player);
        board.placeRoad(sides.get(1), player);
        board.placeSettlement(corners.get(2), opponent);

        assertThrows(IllegalArgumentException.class, () -> board.placeRoad(sides.get(2), player));
        assertNull(board.getRoadOwner(sides.get(2)));
        board.placeRoad(sides.get(5), player);
        board.placeRoad(sides.get(4), player);
        board.placeRoad(sides.get(3), player);
        board.placeRoad(sides.get(2), player);
        assertSame(player, board.getRoadOwner(sides.get(2)));
    }

    @Test
    void initialRoadCanConnectToJustPlacedSettlement() {
        var game = new GameBuilder().addPlayer("Alice").addPlayer("Bob").addPlayer("Carol").build();
        var setup = new GameSetupService(game);
        Board board = game.getBoard();
        Player player = setup.getCurrentPlacer();
        Edge edge = board.getEdges().get(0);
        setup.placeSettlement(edge.first());
        setup.placeRoad(edge);

        assertSame(player, board.getRoadOwner(edge));
        assertSame(game.getPlayers().get(1), setup.getCurrentPlacer());
    }

    @Test
    void buildsSharedTopologyAndStartsRobberOnDesert() {
        Board board = Board.getNewBuilder(new HexTileFactory()).build();

        assertEquals(19, board.getTiles().size());
        assertEquals(54, board.getIntersections().size());
        assertEquals(72, board.getEdges().size());
        for (HexTile tile : board.getTiles()) {
            assertEquals(6, board.getIntersections(tile).size());
            assertEquals(6, board.getEdges(tile).size());
        }

        HexTile first = board.getTiles().get(0);
        HexTile second = board.getTiles().get(1);
        List<Edge> shared = board.getEdges(first).stream()
                .filter(edge -> board.getEdges(second).stream().anyMatch(other -> other == edge))
                .toList();
        assertEquals(1, shared.size());
        assertTrue(board.getIntersections(second).containsAll(
                List.of(shared.get(0).first(), shared.get(0).second())));

        HexTile desert = board.getTiles().stream()
                .filter(tile -> tile.getHexType() == HexType.DESERT).findFirst().orElseThrow();
        assertSame(desert, board.getRobber().getCurrHexTile());
    }

    @Test
    void usesInjectedFactoryAndPreservesCustomLayoutOrder() {
        Board standard = Board.getNewBuilder(new HexTileFactory()).build();
        List<HexTile> reversed = new ArrayList<>(standard.getTiles());
        Collections.reverse(reversed);
        List<HexTile> created = new ArrayList<>();
        HexTileFactory factory = new HexTileFactory() {
            @Override
            public HexTile createHexTile(HexType type, int token) {
                HexTile tile = super.createHexTile(type, token);
                created.add(tile);
                return tile;
            }
        };
        Board.Builder builder = Board.getNewBuilder(factory);
        reversed.forEach(tile -> builder.addHexTile(tile.getHexType(), tile.getNumberToken()));

        Board board = builder.build();
        assertEquals(19, created.size());
        assertEquals(created, board.getTiles());
        assertEquals(reversed.get(0).getHexType(), board.getTiles().get(0).getHexType());
        assertEquals(reversed.get(0).getNumberToken(), board.getTiles().get(0).getNumberToken());
    }

    @Test
    void rejectsIncompleteLayoutsAndInvalidNumberTokens() {
        Board.Builder builder = Board.getNewBuilder(new HexTileFactory());
        assertThrows(IllegalArgumentException.class, () -> builder.addHexTile(HexType.WOOD, 7));
        assertThrows(IllegalArgumentException.class, () -> builder.addHexTile(HexType.DESERT, 6));
        assertThrows(IllegalStateException.class, () -> builder.addHexTile(HexType.WOOD, 6).build());
    }
}
