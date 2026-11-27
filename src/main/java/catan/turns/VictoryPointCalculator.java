package catan.turns;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.function.ToIntFunction;
import catan.Game;
import catan.Player;
import catan.board.Board;
import catan.board.Edge;
import catan.board.Intersection;
import catan.cards.DevelopmentCardType;
import catan.pieces.Building;

public class VictoryPointCalculator {
    private static final int POINTS_TO_WIN = 10;
    private static final int BONUS_POINTS = 2;

    private final Map<Game, Player> longestRoadOwners = new WeakHashMap<>();
    private final Map<Game, Player> largestArmyOwners = new WeakHashMap<>();

    /** Points from buildings and owned victory point cards. */
    public int currentVictoryPoints(Board board, Player player) {
        int cardPoints = (int) player.getDevelopmentCards().stream()
                .filter(card -> card.getType() == DevelopmentCardType.VICTORY_POINT)
                .count();
        return pointsFromBuildings(board.getBuildings(player)) + cardPoints;
    }

    /** Total score including the game's bonus awards. */
    public int currentVictoryPoints(Game game, Player player) {
        int points = currentVictoryPoints(game.getBoard(), player);
        if (longestRoadOwner(game).orElse(null) == player) {
            points += BONUS_POINTS;
        }
        if (largestArmyOwner(game).orElse(null) == player) {
            points += BONUS_POINTS;
        }
        return points;
    }

    public Optional<Player> findWinner(Game game) {
        Player current = game.getCurrentPlayer();
        return currentVictoryPoints(game, current) >= POINTS_TO_WIN
                ? Optional.of(current) : Optional.empty();
    }

    public Optional<Player> longestRoadOwner(Game game) {
        return updateAward(game, longestRoadOwners, 5,
                player -> longestRoadLength(game.getBoard(), player));
    }

    public Optional<Player> largestArmyOwner(Game game) {
        return updateAward(game, largestArmyOwners, 3, player ->
                (int) player.getDevelopmentCards().stream()
                        .filter(card -> card.getType() == DevelopmentCardType.KNIGHT && card.isPlayed())
                        .count());
    }

    private Optional<Player> updateAward(Game game, Map<Game, Player> owners,
                                         int minimum, ToIntFunction<Player> score) {
        int highest = game.getPlayers().stream().mapToInt(score).max().orElse(0);
        List<Player> leaders = game.getPlayers().stream()
                .filter(player -> highest >= minimum && score.applyAsInt(player) == highest)
                .toList();
        Player incumbent = owners.get(game);
        Player winner = leaders.contains(incumbent) ? incumbent
                : leaders.size() == 1 ? leaders.get(0) : null;
        if (winner == null) {
            owners.remove(game);
        } else {
            owners.put(game, winner);
        }
        return Optional.ofNullable(winner);
    }

    public int longestRoadLength(Board board, Player player) {
        int longest = 0;
        for (Edge edge : board.getEdges()) {
            if (board.getRoadOwner(edge) == player) {
                Set<Edge> used = new HashSet<>();
                used.add(edge);
                longest = Math.max(longest, 1 + extendRoad(board, player, edge.first(), used));
                longest = Math.max(longest, 1 + extendRoad(board, player, edge.second(), used));
            }
        }
        return longest;
    }

    private int extendRoad(Board board, Player player, Intersection spot, Set<Edge> used) {
        Player owner = board.getSettlementOwner(spot);
        if (owner != null && owner != player) {
            return 0;
        }
        int longest = 0;
        for (Edge edge : board.getEdges()) {
            if (board.getRoadOwner(edge) != player || used.contains(edge)) {
                continue;
            }
            if (edge.first() != spot && edge.second() != spot) {
                continue;
            }
            Intersection next = edge.first() == spot ? edge.second() : edge.first();
            used.add(edge);
            longest = Math.max(longest, 1 + extendRoad(board, player, next, used));
            used.remove(edge);
        }
        return longest;
    }

    public int pointsFromBuildings(List<Building> buildings) {
        return buildings.stream().mapToInt(Building::victoryPoints).sum();
    }
}
