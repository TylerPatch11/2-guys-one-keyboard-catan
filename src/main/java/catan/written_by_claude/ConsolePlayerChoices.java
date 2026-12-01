/*
 * Asks the current player for the choices a development card or the robber needs.
 *
 * UI code in this file: written by Claude Fable 5.2, for UI purposes only.
 * This header comment: written by Claude Sonnet 5.5.
 */
package catan.written_by_claude;

import java.io.PrintStream;
import java.util.ArrayList;
import java.util.List;

import catan.Game;
import catan.Player;
import catan.board.Board;
import catan.board.Edge;
import catan.board.HexTile;
import catan.board.Intersection;
import catan.cards.PlayerChoices;
import catan.resources.ResourceType;

public class ConsolePlayerChoices implements PlayerChoices {
    private final Game game;
    private final ConsoleInputReader input;
    private final ConsoleRenderer renderer;
    private final PrintStream out;

    public ConsolePlayerChoices(Game game, ConsoleInputReader input, ConsoleRenderer renderer, PrintStream out) {
        this.game = game;
        this.input = input;
        this.renderer = renderer;
        this.out = out;
    }

    @Override
    public HexTile chooseRobberHex() {
        renderer.showHexTable(game);
        List<HexTile> tiles = game.getBoard().getTiles();
        int index = input.readInt("Move the robber to which hex", 0, tiles.size() - 1);
        return tiles.get(index);
    }

    @Override
    public Player chooseVictim(HexTile hex) {
        List<Player> candidates = playersOn(hex);
        if (candidates.isEmpty()) {
            out.println("Nobody else has a building on that hex, so nothing is stolen.");
            return null;
        }
        for (int i = 0; i < candidates.size(); i++) {
            Player candidate = candidates.get(i);
            out.println("  " + (i + 1) + ". " + candidate.getName() + " ("
                    + candidate.getHand().totalAmountOfCards() + " cards)");
        }
        int choice = input.readInt("Steal from which player", 1, candidates.size());
        return candidates.get(choice - 1);
    }

    private List<Player> playersOn(HexTile hex) {
        Board board = game.getBoard();
        List<Player> found = new ArrayList<>();
        for (Intersection spot : board.getIntersections(hex)) {
            Player owner = board.getSettlementOwner(spot);
            if (owner != null && owner != game.getCurrentPlayer() && !found.contains(owner)) {
                found.add(owner);
            }
        }
        return found;
    }

    @Override
    public ResourceType chooseResource() {
        ResourceType[] types = ResourceType.values();
        for (int i = 0; i < types.length; i++) {
            out.println("  " + (i + 1) + ". " + renderer.resourceName(types[i]));
        }
        int choice = input.readInt("Choose a resource", 1, types.length);
        return types[choice - 1];
    }

    @Override
    public Edge chooseRoadLocation() {
        Board board = game.getBoard();
        int lastId = board.getIntersections().size() - 1;
        while (true) {
            int fromId = input.readInt("Road from intersection", 0, lastId);
            Intersection from = BoardLookup.findIntersection(board, fromId);
            out.println("Intersections next to " + fromId + ": " + BoardLookup.describeNeighbours(board, from));
            int toId = input.readInt("Road to intersection", 0, lastId);
            Edge edge = BoardLookup.findEdge(board, from, BoardLookup.findIntersection(board, toId));
            if (edge != null) {
                return edge;
            }
            out.println("Those two intersections are not next to each other.");
        }
    }
}
