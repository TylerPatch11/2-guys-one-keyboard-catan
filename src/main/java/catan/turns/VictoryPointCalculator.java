package catan.turns;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import catan.Game;
import catan.Player;
import catan.board.Board;
import catan.board.Edge;
import catan.board.Intersection;
import catan.cards.DevelopmentCard;
import catan.cards.DevelopmentCardType;
import catan.pieces.Building;

public class VictoryPointCalculator {
    private static final int POINTS_TO_WIN = 10;
    private static final int BONUS_POINTS = 2;
    private static final int MIN_ROADS_FOR_LONGEST_ROAD = 5;
    private static final int MIN_KNIGHTS_FOR_LARGEST_ARMY = 3;

    // who holds each award right now, null when nobody does
    private Player longestRoadHolder;
    private Player largestArmyHolder;

    // points from buildings and victory point cards
    public int currentVictoryPoints(Board board, Player player) {
        int cardPoints = 0;
        for (DevelopmentCard card : player.getDevelopmentCards()) {
            if (card.getType() == DevelopmentCardType.VICTORY_POINT) {
                cardPoints++;
            }
        }
        return pointsFromBuildings(board.getBuildings(player)) + cardPoints;
    }

    // total score including longest road and largest army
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

    // only the current player can win, and only on their own turn
    public Optional<Player> findWinner(Game game) {
        Player current = game.getCurrentPlayer();
        if (currentVictoryPoints(game, current) >= POINTS_TO_WIN) {
            return Optional.of(current);
        }
        return Optional.empty();
    }

    public Optional<Player> longestRoadOwner(Game game) {
        List<Integer> roadLengths = new ArrayList<>();
        for (Player player : game.getPlayers()) {
            roadLengths.add(longestRoadLength(game.getBoard(), player));
        }
        longestRoadHolder = chooseHolder(game.getPlayers(), roadLengths,
                MIN_ROADS_FOR_LONGEST_ROAD, longestRoadHolder);
        return Optional.ofNullable(longestRoadHolder);
    }

    public Optional<Player> largestArmyOwner(Game game) {
        List<Integer> knightCounts = new ArrayList<>();
        for (Player player : game.getPlayers()) {
            knightCounts.add(knightsPlayed(player));
        }
        largestArmyHolder = chooseHolder(game.getPlayers(), knightCounts,
                MIN_KNIGHTS_FOR_LARGEST_ARMY, largestArmyHolder);
        return Optional.ofNullable(largestArmyHolder);
    }

    private int knightsPlayed(Player player) {
        int knights = 0;
        for (DevelopmentCard card : player.getDevelopmentCards()) {
            if (card.getType() == DevelopmentCardType.KNIGHT && card.isPlayed()) {
                knights++;
            }
        }
        return knights;
    }

    //scores.get(i) is the score of players.get(i)
    private Player chooseHolder(List<Player> players, List<Integer> scores, int minimum, Player currentHolder) {
        int highest = 0;
        for (int score : scores) {
            if (score > highest) {
                highest = score;
            }
        }
        if (highest < minimum) {
            return null;
        }

        List<Player> leaders = new ArrayList<>();
        for (int i = 0; i < players.size(); i++) {
            if (scores.get(i) == highest) {
                leaders.add(players.get(i));
            }
        }

        // on a tie the current holder keeps the award
        if (leaders.contains(currentHolder)) {
            return currentHolder;
        }
        if (leaders.size() == 1) {
            return leaders.get(0);
        }
        // tied with no current holder, so nobody gets it
        return null;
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

    // longest chain of this player's unused roads leading away from spot
    private int extendRoad(Board board, Player player, Intersection spot, Set<Edge> used) {
        // another player's building breaks the road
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
            Intersection next;
            if (edge.first() == spot) {
                next = edge.second();
            } else {
                next = edge.first();
            }
            used.add(edge);
            longest = Math.max(longest, 1 + extendRoad(board, player, next, used));
            used.remove(edge);
        }
        return longest;
    }

    public int pointsFromBuildings(List<Building> buildings) {
        int points = 0;
        for (Building building : buildings) {
            points += building.victoryPoints();
        }
        return points;
    }
}
