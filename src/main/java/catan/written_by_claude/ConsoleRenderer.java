/*
 * Prints the board map, the hex table, player hands and scores. It never changes the game.
 *
 * UI code in this file: written by Claude Fable 5.2, for UI purposes only.
 * This header comment: written by Claude Sonnet 5.5.
 */
package catan.written_by_claude;

import java.io.PrintStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import catan.Game;
import catan.Player;
import catan.board.Board;
import catan.board.Edge;
import catan.board.HexTile;
import catan.board.HexType;
import catan.board.Intersection;
import catan.cards.DevelopmentCard;
import catan.cards.DevelopmentCardType;
import catan.pieces.City;
import catan.resources.ResourceType;

public class ConsoleRenderer {
    private static final int[][] CORNER_OFFSETS = {{0, -2}, {1, -1}, {1, 1}, {0, 2}, {-1, 1}, {-1, -1}};
    private static final int MAP_ROWS = 17;
    private static final int MAP_COLUMNS = 48;
    private static final int ROW_SHIFT = 8;
    private static final int COLUMN_SHIFT = 5;
    private static final int COLUMN_WIDTH = 4;

    private final PrintStream out;

    public ConsoleRenderer(PrintStream out) {
        this.out = out;
    }

    public void showBoard(Game game) {
        Board board = game.getBoard();
        char[][] grid = new char[MAP_ROWS][MAP_COLUMNS];
        for (char[] line : grid) {
            Arrays.fill(line, ' ');
        }

        int tileIndex = 0;
        for (int row = -2; row <= 2; row++) {
            for (int column = Math.max(-2, -row - 2); column <= Math.min(2, -row + 2); column++) {
                HexTile tile = board.getTiles().get(tileIndex);
                tileIndex++;
                int centerX = 2 * column + row;
                int centerY = 3 * row;
                write(grid, centerX, centerY, -1, tileLabel(board, tile));

                List<Intersection> corners = board.getIntersections(tile);
                for (int i = 0; i < corners.size(); i++) {
                    int x = centerX + CORNER_OFFSETS[i][0];
                    int y = centerY + CORNER_OFFSETS[i][1];
                    write(grid, x, y, 0, cornerLabel(game, corners.get(i)));
                }
            }
        }

        out.println();
        for (char[] line : grid) {
            out.println(new String(line).stripTrailing());
        }
        out.println();
        out.println("Numbers are intersections. Wd wood, Br brick, Sh sheep, Wh wheat, Or ore, * robber.");
        for (Player player : game.getPlayers()) {
            char letter = seatLetter(game, player);
            out.println("  " + letter + " = " + player.getName() + "'s settlement, "
                    + Character.toUpperCase(letter) + " = city, roads: " + describeRoads(board, player));
        }
    }

    private void write(char[][] grid, int x, int y, int nudge, String text) {
        int line = y + ROW_SHIFT;
        int start = (x + COLUMN_SHIFT) * COLUMN_WIDTH + nudge;
        for (int i = 0; i < text.length(); i++) {
            grid[line][start + i] = text.charAt(i);
        }
    }

    private String tileLabel(Board board, HexTile tile) {
        String marker = " ";
        if (board.getRobber().getCurrHexTile() == tile) {
            marker = "*";
        }
        if (tile.getHexType() == HexType.DESERT) {
            return marker + "Dsrt";
        }
        return marker + shortName(tile.getHexType()) + tile.getNumberToken();
    }

    private String shortName(HexType type) {
        switch (type) {
            case WOOD:
                return "Wd";
            case BRICK:
                return "Br";
            case SHEEP:
                return "Sh";
            case WHEAT:
                return "Wh";
            case ORE:
                return "Or";
            default:
                return "Dsrt";
        }
    }

    private String cornerLabel(Game game, Intersection spot) {
        String label = String.format("%02d", spot.getId());
        Player owner = game.getBoard().getSettlementOwner(spot);
        if (owner == null) {
            return label;
        }
        char letter = seatLetter(game, owner);
        if (game.getBoard().getBuilding(spot) instanceof City) {
            letter = Character.toUpperCase(letter);
        }
        return label + letter;
    }

    private char seatLetter(Game game, Player player) {
        return (char) ('a' + game.getPlayers().indexOf(player));
    }

    private String describeRoads(Board board, Player player) {
        List<String> roads = new ArrayList<>();
        for (Edge edge : board.getEdges()) {
            if (board.getRoadOwner(edge) == player) {
                roads.add(BoardLookup.describe(edge));
            }
        }
        if (roads.isEmpty()) {
            return "none";
        }
        return String.join(", ", roads);
    }

    public void showHexTable(Game game) {
        Board board = game.getBoard();
        out.println();
        for (int i = 0; i < board.getTiles().size(); i++) {
            HexTile tile = board.getTiles().get(i);
            String number = "-";
            if (tile.getHexType() != HexType.DESERT) {
                number = String.valueOf(tile.getNumberToken());
            }
            List<String> corners = new ArrayList<>();
            for (Intersection spot : board.getIntersections(tile)) {
                corners.add(String.valueOf(spot.getId()));
            }
            String line = String.format("  Hex %2d: %-6s %2s  corners %s", i, tile.getHexType(), number,
                    String.join(" ", corners));
            if (board.getRobber().getCurrHexTile() == tile) {
                line = line + "  <- robber";
            }
            out.println(line);
        }
    }

    public void showPlayer(Game game, Player player, int victoryPoints) {
        out.println(player.getName() + " has " + victoryPoints + " victory points");
        out.println("  Hand: " + describeHand(player));
        out.println("  Development cards: " + describeCards(player, game.getTurnNumber()));
    }

    public void showScoreLine(Player player, int victoryPoints) {
        out.println("  " + player.getName() + ": " + victoryPoints + " victory points, "
                + player.getHand().totalAmountOfCards() + " resource cards, "
                + player.getDevelopmentCards().size() + " development cards");
    }

    public String describeHand(Player player) {
        List<String> parts = new ArrayList<>();
        for (ResourceType type : ResourceType.values()) {
            parts.add(resourceName(type) + " " + player.getHand().amountOfCards(type));
        }
        return String.join(", ", parts) + " (" + player.getHand().totalAmountOfCards() + " cards)";
    }

    private String describeCards(Player player, int turnNumber) {
        List<String> parts = new ArrayList<>();
        for (DevelopmentCard card : player.getDevelopmentCards()) {
            String status;
            if (card.getType() == DevelopmentCardType.VICTORY_POINT) {
                status = "worth 1 point";
            } else if (card.isPlayed()) {
                status = "played";
            } else if (card.canBePlayed(turnNumber)) {
                status = "ready";
            } else {
                status = "bought this turn";
            }
            parts.add(cardName(card.getType()) + " (" + status + ")");
        }
        if (parts.isEmpty()) {
            return "none";
        }
        return String.join(", ", parts);
    }

    public String resourceName(ResourceType type) {
        return capitalise(type.name());
    }

    public String cardName(DevelopmentCardType type) {
        return capitalise(type.name().replace('_', ' '));
    }

    private String capitalise(String text) {
        return text.substring(0, 1) + text.substring(1).toLowerCase();
    }
}
