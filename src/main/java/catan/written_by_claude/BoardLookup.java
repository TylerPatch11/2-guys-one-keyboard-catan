/*
 * Turns the intersection numbers a player types into the board's intersections and edges.
 *
 * UI code in this file: written by Claude Fable 5.2, for UI purposes only.
 * This header comment: written by Claude Sonnet 5.5.
 */
package catan.written_by_claude;

import java.util.ArrayList;
import java.util.List;

import catan.board.Board;
import catan.board.Edge;
import catan.board.Intersection;

public final class BoardLookup {

    private BoardLookup() {
    }

    public static Intersection findIntersection(Board board, int id) {
        for (Intersection spot : board.getIntersections()) {
            if (spot.getId() == id) {
                return spot;
            }
        }
        return null;
    }

    public static Edge findEdge(Board board, Intersection a, Intersection b) {
        for (Edge edge : board.getEdges()) {
            if (edge.first() == a && edge.second() == b) {
                return edge;
            }
            if (edge.first() == b && edge.second() == a) {
                return edge;
            }
        }
        return null;
    }

    public static List<Intersection> neighbours(Board board, Intersection spot) {
        List<Intersection> found = new ArrayList<>();
        for (Edge edge : board.getEdges()) {
            if (edge.first() == spot) {
                found.add(edge.second());
            } else if (edge.second() == spot) {
                found.add(edge.first());
            }
        }
        return found;
    }

    public static String describe(Edge edge) {
        return edge.first().getId() + "-" + edge.second().getId();
    }

    public static String describeNeighbours(Board board, Intersection spot) {
        List<String> ids = new ArrayList<>();
        for (Intersection neighbour : neighbours(board, spot)) {
            ids.add(String.valueOf(neighbour.getId()));
        }
        return String.join(", ", ids);
    }
}
