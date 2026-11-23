package catan.board;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BoardTest {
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
