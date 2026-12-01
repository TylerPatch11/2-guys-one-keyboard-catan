/*
 * Holds one game for the web UI: which phase it is in, what the browser may do next, and a
 * JSON view of everything on the table. It only calls the game services, never the rules.
 *
 * UI code in this file: written by Claude Fable 5.1, for UI purposes only.
 */
package catan.written_by_claude.web;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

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
import catan.pieces.Building;
import catan.pieces.City;
import catan.resources.BuildCost;
import catan.resources.ResourceType;
import catan.turns.GameSetupService;
import catan.turns.TurnService;
import catan.turns.VictoryPointCalculator;
import catan.written_by_claude.BoardLookup;

public class GameSession {

    public enum Phase { LOBBY, SETUP_SETTLEMENT, SETUP_ROAD, ROLL, DISCARD, ROBBER, ACTIONS, FINISHED }

    private static final int ROBBER_ROLL = 7;
    public static final int MIN_POINTS_TO_WIN = 3;
    public static final int MAX_POINTS_TO_WIN = 10;
    private static final int MAX_LOG = 80;
    private static final int[][] CORNER_OFFSETS = {{0, -2}, {1, -1}, {1, 1}, {0, 2}, {-1, 1}, {-1, -1}};

    private final Dice dice;
    private final VictoryPointCalculator awards = new VictoryPointCalculator();
    private final List<Map<String, Object>> log = new ArrayList<>();

    private Game game;
    private GameSetupService setup;
    private TurnService turns;
    private Phase phase = Phase.LOBBY;
    private Intersection setupSettlement;
    private int lastRoll;
    private List<Player> mustDiscard = new ArrayList<>();
    private Player winner;
    private int version;
    private int pointsToWin = MAX_POINTS_TO_WIN;

    public GameSession(Dice dice) {
        this.dice = dice;
    }

    // ----- lifecycle -----

    public synchronized void newGame(List<String> names) {
        newGame(names, pointsToWin);
    }

    public synchronized void newGame(List<String> names, int pointsToWin) {
        checkPointsToWin(pointsToWin);
        GameBuilder builder = new GameBuilder();
        List<String> seen = new ArrayList<>();
        for (String name : names) {
            String trimmed = name == null ? "" : name.trim();
            if (seen.contains(trimmed)) {
                throw new IllegalArgumentException("Player names must be different");
            }
            seen.add(trimmed);
            builder.addPlayer(trimmed);
        }
        game = builder.build();
        setup = new GameSetupService(game);
        turns = new TurnService(game, dice);
        log.clear();
        winner = null;
        lastRoll = 0;
        mustDiscard = new ArrayList<>();
        setupSettlement = null;
        this.pointsToWin = pointsToWin;
        phase = Phase.SETUP_SETTLEMENT;
        say(null, "Game started, first to " + pointsToWin + " points wins. "
                + setup.getCurrentPlacer().getName() + " places first.");
        bump();
    }

    // The target can change mid-game so a demo can be made shorter or longer on the fly.
    public synchronized void setPointsToWin(int points) {
        checkPointsToWin(points);
        if (points != pointsToWin) {
            pointsToWin = points;
            if (game != null) {
                say(null, "Victory target changed: first to " + points + " points wins.");
            }
            bump();
        }
    }

    public synchronized int getPointsToWin() {
        return pointsToWin;
    }

    private static void checkPointsToWin(int points) {
        if (points < MIN_POINTS_TO_WIN || points > MAX_POINTS_TO_WIN) {
            throw new IllegalArgumentException("Points to win must be between "
                    + MIN_POINTS_TO_WIN + " and " + MAX_POINTS_TO_WIN);
        }
    }

    public synchronized void reset() {
        game = null;
        setup = null;
        turns = null;
        phase = Phase.LOBBY;
        log.clear();
        bump();
    }

    // ----- setup -----

    public synchronized void placeSetupSettlement(int intersectionId) {
        require(Phase.SETUP_SETTLEMENT);
        Intersection spot = intersection(intersectionId);
        Player placer = setup.getCurrentPlacer();
        setup.placeSettlement(spot);
        setupSettlement = spot;
        phase = Phase.SETUP_ROAD;
        say(placer, placer.getName() + " placed a settlement.");
        bump();
    }

    public synchronized void placeSetupRoad(int fromId, int toId) {
        require(Phase.SETUP_ROAD);
        Edge edge = edge(fromId, toId);
        Player placer = setup.getCurrentPlacer();
        setup.placeRoad(edge);
        setupSettlement = null;
        say(placer, placer.getName() + " placed a road.");
        if (setup.isComplete()) {
            phase = Phase.ROLL;
            say(null, "Setup complete. " + game.getCurrentPlayer().getName() + " starts.");
        } else {
            phase = Phase.SETUP_SETTLEMENT;
        }
        bump();
    }

    // ----- turn flow -----

    public synchronized void roll() {
        require(Phase.ROLL);
        Player player = game.getCurrentPlayer();
        Map<Player, Map<ResourceType, Integer>> before = snapshotHands();
        lastRoll = turns.rollDice();
        say(player, player.getName() + " rolled " + lastRoll + ".");

        if (lastRoll == ROBBER_ROLL) {
            mustDiscard = new ArrayList<>();
            for (Player other : game.getPlayers()) {
                if (turns.cardsToDiscard(other) > 0) {
                    mustDiscard.add(other);
                }
            }
            if (mustDiscard.isEmpty()) {
                phase = Phase.ROBBER;
            } else {
                phase = Phase.DISCARD;
                for (Player other : mustDiscard) {
                    say(other, other.getName() + " must discard " + turns.cardsToDiscard(other) + " cards.");
                }
            }
        } else {
            reportProduction(before);
            phase = Phase.ACTIONS;
        }
        bump();
    }

    public synchronized void discard(String playerName, Map<ResourceType, Integer> cards) {
        require(Phase.DISCARD);
        Player player = player(playerName);
        if (!mustDiscard.contains(player)) {
            throw new IllegalStateException(player.getName() + " does not have to discard");
        }
        turns.discard(player, cards);
        mustDiscard.remove(player);
        say(player, player.getName() + " discarded " + describe(cards) + ".");
        if (mustDiscard.isEmpty()) {
            phase = Phase.ROBBER;
        }
        bump();
    }

    public synchronized void moveRobber(int hexIndex, String victimName) {
        require(Phase.ROBBER);
        HexTile hex = tile(hexIndex);
        Player victim = victimOn(hex, victimName);
        steal(hex, victim, "moved the robber");
        phase = Phase.ACTIONS;
        bump();
    }

    public synchronized void buildRoad(int fromId, int toId) {
        require(Phase.ACTIONS);
        Player player = game.getCurrentPlayer();
        turns.buildRoad(edge(fromId, toId));
        say(player, player.getName() + " built a road.");
        bump();
    }

    public synchronized void buildSettlement(int intersectionId) {
        require(Phase.ACTIONS);
        Player player = game.getCurrentPlayer();
        turns.buildSettlement(intersection(intersectionId));
        say(player, player.getName() + " built a settlement.");
        bump();
    }

    public synchronized void buildCity(int intersectionId) {
        require(Phase.ACTIONS);
        Player player = game.getCurrentPlayer();
        turns.buildCity(intersection(intersectionId));
        say(player, player.getName() + " upgraded to a city.");
        bump();
    }

    public synchronized void buyDevelopmentCard() {
        require(Phase.ACTIONS);
        Player player = game.getCurrentPlayer();
        turns.buyDevelopmentCard();
        say(player, player.getName() + " bought a development card.");
        bump();
    }

    public synchronized void playDevelopmentCard(DevelopmentCardType type, Integer hexIndex, String victimName,
                                                 List<ResourceType> resources, List<int[]> roads) {
        require(Phase.ACTIONS);
        Player player = game.getCurrentPlayer();
        if (type == null) {
            throw new IllegalArgumentException("Choose a card to play");
        }
        HexTile hex = null;
        Player victim = null;
        List<Edge> edges = new ArrayList<>();

        switch (type) {
            case KNIGHT -> {
                if (hexIndex == null) {
                    throw new IllegalArgumentException("Choose a hex to move the robber to");
                }
                hex = tile(hexIndex);
                victim = victimOn(hex, victimName);
            }
            case MONOPOLY -> {
                if (resources.isEmpty()) {
                    throw new IllegalArgumentException("Choose a resource to monopolize");
                }
            }
            case YEAR_OF_PLENTY -> {
                if (resources.isEmpty()) {
                    throw new IllegalArgumentException("Choose two resources to take");
                }
            }
            case ROAD_BUILDING -> {
                if (roads.size() != 2) {
                    throw new IllegalArgumentException("Choose two edges for your roads");
                }
                for (int[] road : roads) {
                    Edge edge = edge(road[0], road[1]);
                    if (game.getBoard().getRoadOwner(edge) != null || edges.contains(edge)) {
                        throw new IllegalArgumentException("Choose two different empty edges");
                    }
                    edges.add(edge);
                }
            }
            case VICTORY_POINT -> throw new IllegalArgumentException("Victory point cards score on their own");
        }

        if (type == DevelopmentCardType.KNIGHT) {
            // Steal through the same path as the robber so the log can report it.
            ensurePlayable(type);
            turns.playDevelopmentCard(type, new PresetChoices(hex, victim, resources, edges));
            reportSteal(player, victim, "played a Knight");
        } else {
            turns.playDevelopmentCard(type, new PresetChoices(hex, victim, resources, edges));
            say(player, player.getName() + " played " + cardName(type) + ".");
        }
        bump();
    }

    public synchronized void endTurn() {
        require(Phase.ACTIONS);
        Player player = game.getCurrentPlayer();
        // The rules always play to 10; a shorter target is decided here, at the same moment
        // the rules would check (the end of the current player's turn), using the same score.
        Optional<Player> result = turns.getVictoryPoints(player) >= pointsToWin
                ? Optional.of(player)
                : turns.endTurn();
        if (result.isPresent()) {
            winner = result.get();
            phase = Phase.FINISHED;
            say(winner, winner.getName() + " wins the game with "
                    + turns.getVictoryPoints(winner) + " points!");
        } else {
            lastRoll = 0;
            phase = Phase.ROLL;
            say(player, player.getName() + " ended their turn.");
        }
        bump();
    }

    // ----- state view -----

    public synchronized String toJson() {
        Map<String, Object> root = new LinkedHashMap<>();
        root.put("version", version);
        root.put("phase", phase);
        root.put("pointsToWin", pointsToWin);
        root.put("log", new ArrayList<>(log));
        if (game == null) {
            return Json.write(root);
        }

        Board board = game.getBoard();
        Map<Player, Integer> colours = new HashMap<>();
        for (int i = 0; i < game.getPlayers().size(); i++) {
            colours.put(game.getPlayers().get(i), i);
        }

        root.put("turn", game.getTurnNumber());
        root.put("lastRoll", lastRoll);
        root.put("currentPlayer", game.getCurrentPlayer().getName());
        root.put("activePlayer", activePlayer().getName());
        root.put("winner", winner == null ? null : winner.getName());
        root.put("setupSettlement", setupSettlement == null ? null : setupSettlement.getId());
        root.put("deckSize", game.getDevelopmentCardDeck().size());

        List<String> discarders = new ArrayList<>();
        for (Player player : mustDiscard) {
            discarders.add(player.getName());
        }
        root.put("mustDiscard", discarders);

        Optional<Player> longestRoad = awards.longestRoadOwner(game);
        Optional<Player> largestArmy = awards.largestArmyOwner(game);
        List<Object> players = new ArrayList<>();
        for (Player player : game.getPlayers()) {
            players.add(describePlayer(player, colours.get(player), longestRoad, largestArmy));
        }
        root.put("players", players);

        root.put("bank", countBank());
        root.put("board", describeBoard(board, colours));
        root.put("costs", describeCosts());
        return Json.write(root);
    }

    public synchronized Phase getPhase() {
        return phase;
    }

    public synchronized Game getGame() {
        return game;
    }

    // ----- helpers -----

    private Map<String, Object> describePlayer(Player player, int colour,
                                               Optional<Player> longestRoad, Optional<Player> largestArmy) {
        Map<String, Object> view = new LinkedHashMap<>();
        view.put("name", player.getName());
        view.put("colour", colour);
        view.put("victoryPoints", turns.getVictoryPoints(player));
        view.put("hand", countHand(player));
        view.put("handSize", player.getHand().totalAmountOfCards());
        view.put("mustDiscard", mustDiscard.contains(player) ? turns.cardsToDiscard(player) : 0);

        List<Object> cards = new ArrayList<>();
        int knights = 0;
        for (DevelopmentCard card : player.getDevelopmentCards()) {
            if (card.getType() == DevelopmentCardType.KNIGHT && card.isPlayed()) {
                knights++;
            }
            if (card.isPlayed()) {
                continue;
            }
            Map<String, Object> cardView = new LinkedHashMap<>();
            cardView.put("type", card.getType());
            cardView.put("name", cardName(card.getType()));
            cardView.put("playable", card.canBePlayed(game.getTurnNumber())
                    && player == game.getCurrentPlayer() && phase == Phase.ACTIONS);
            cards.add(cardView);
        }
        view.put("developmentCards", cards);
        view.put("knightsPlayed", knights);
        view.put("longestRoadLength", awards.longestRoadLength(game.getBoard(), player));
        view.put("hasLongestRoad", longestRoad.orElse(null) == player);
        view.put("hasLargestArmy", largestArmy.orElse(null) == player);

        int settlements = 0;
        int cities = 0;
        for (Building building : game.getBoard().getBuildings(player)) {
            if (building instanceof City) {
                cities++;
            } else {
                settlements++;
            }
        }
        int roads = 0;
        for (Edge edge : game.getBoard().getEdges()) {
            if (game.getBoard().getRoadOwner(edge) == player) {
                roads++;
            }
        }
        view.put("settlements", settlements);
        view.put("cities", cities);
        view.put("roads", roads);
        return view;
    }

    private Map<String, Object> describeBoard(Board board, Map<Player, Integer> colours) {
        Map<Intersection, int[]> positions = new HashMap<>();
        List<Object> tiles = new ArrayList<>();
        int tileIndex = 0;
        for (int row = -2; row <= 2; row++) {
            for (int column = Math.max(-2, -row - 2); column <= Math.min(2, -row + 2); column++) {
                HexTile tile = board.getTiles().get(tileIndex);
                int centerX = 2 * column + row;
                int centerY = 3 * row;
                List<Intersection> corners = board.getIntersections(tile);
                List<Integer> cornerIds = new ArrayList<>();
                for (int i = 0; i < corners.size(); i++) {
                    positions.putIfAbsent(corners.get(i),
                            new int[]{centerX + CORNER_OFFSETS[i][0], centerY + CORNER_OFFSETS[i][1]});
                    cornerIds.add(corners.get(i).getId());
                }
                Map<String, Object> view = new LinkedHashMap<>();
                view.put("index", tileIndex);
                view.put("type", tile.getHexType());
                view.put("token", tile.getNumberToken());
                view.put("x", centerX);
                view.put("y", centerY);
                view.put("corners", cornerIds);
                view.put("robber", board.getRobber().getCurrHexTile() == tile);
                tiles.add(view);
                tileIndex++;
            }
        }

        List<Object> intersections = new ArrayList<>();
        for (Intersection spot : board.getIntersections()) {
            int[] position = positions.get(spot);
            Map<String, Object> view = new LinkedHashMap<>();
            view.put("id", spot.getId());
            view.put("x", position[0]);
            view.put("y", position[1]);
            Player owner = board.getSettlementOwner(spot);
            view.put("owner", owner == null ? null : colours.get(owner));
            Building building = board.getBuilding(spot);
            view.put("building", building == null ? null : (building instanceof City ? "city" : "settlement"));
            intersections.add(view);
        }

        List<Object> edges = new ArrayList<>();
        for (Edge edge : board.getEdges()) {
            Map<String, Object> view = new LinkedHashMap<>();
            view.put("a", edge.first().getId());
            view.put("b", edge.second().getId());
            Player owner = board.getRoadOwner(edge);
            view.put("owner", owner == null ? null : colours.get(owner));
            edges.add(view);
        }

        Map<String, Object> view = new LinkedHashMap<>();
        view.put("tiles", tiles);
        view.put("intersections", intersections);
        view.put("edges", edges);
        return view;
    }

    private Map<String, Object> describeCosts() {
        Map<String, Object> costs = new LinkedHashMap<>();
        for (BuildCost cost : BuildCost.values()) {
            Map<String, Object> amounts = new LinkedHashMap<>();
            for (ResourceType type : ResourceType.values()) {
                int amount = cost.getCost().getOrDefault(type, 0);
                if (amount > 0) {
                    amounts.put(type.name(), amount);
                }
            }
            costs.put(cost.name(), amounts);
        }
        return costs;
    }

    private Map<String, Object> countHand(Player player) {
        Map<String, Object> hand = new LinkedHashMap<>();
        for (ResourceType type : ResourceType.values()) {
            hand.put(type.name(), player.getHand().amountOfCards(type));
        }
        return hand;
    }

    private Map<String, Object> countBank() {
        // The bank starts with 19 of each; what is in hands is what has left it.
        Map<String, Object> bank = new LinkedHashMap<>();
        for (ResourceType type : ResourceType.values()) {
            int held = 0;
            for (Player player : game.getPlayers()) {
                held += player.getHand().amountOfCards(type);
            }
            bank.put(type.name(), 19 - held);
        }
        return bank;
    }

    private Player activePlayer() {
        if (phase == Phase.SETUP_SETTLEMENT || phase == Phase.SETUP_ROAD) {
            return setup.getCurrentPlacer();
        }
        if (phase == Phase.DISCARD && !mustDiscard.isEmpty()) {
            return mustDiscard.get(0);
        }
        return game.getCurrentPlayer();
    }

    private void steal(HexTile hex, Player victim, String action) {
        Player player = game.getCurrentPlayer();
        int before = player.getHand().totalAmountOfCards();
        turns.moveRobber(hex, victim);
        if (victim != null && player.getHand().totalAmountOfCards() > before) {
            say(player, player.getName() + " " + action + " and stole a card from " + victim.getName() + ".");
        } else {
            say(player, player.getName() + " " + action + ".");
        }
    }

    private void reportSteal(Player player, Player victim, String action) {
        if (victim != null) {
            say(player, player.getName() + " " + action + " and stole a card from " + victim.getName() + ".");
        } else {
            say(player, player.getName() + " " + action + ".");
        }
    }

    private void ensurePlayable(DevelopmentCardType type) {
        for (DevelopmentCard card : game.getCurrentPlayer().getDevelopmentCards()) {
            if (card.getType() == type && card.canBePlayed(game.getTurnNumber())) {
                return;
            }
        }
        throw new IllegalArgumentException("No playable " + cardName(type) + " card in hand");
    }

    private Player victimOn(HexTile hex, String victimName) {
        List<Player> candidates = new ArrayList<>();
        for (Intersection spot : game.getBoard().getIntersections(hex)) {
            Player owner = game.getBoard().getSettlementOwner(spot);
            if (owner != null && owner != game.getCurrentPlayer() && !candidates.contains(owner)
                    && owner.getHand().totalAmountOfCards() > 0) {
                candidates.add(owner);
            }
        }
        if (candidates.isEmpty()) {
            return null;
        }
        if (victimName == null || victimName.isBlank()) {
            throw new IllegalArgumentException("Choose a player to steal from");
        }
        Player victim = player(victimName);
        if (!candidates.contains(victim)) {
            throw new IllegalArgumentException(victim.getName() + " has nothing to steal on that hex");
        }
        return victim;
    }

    public synchronized List<String> victimCandidates(int hexIndex) {
        List<String> names = new ArrayList<>();
        if (game == null) {
            return names;
        }
        HexTile hex = tile(hexIndex);
        for (Intersection spot : game.getBoard().getIntersections(hex)) {
            Player owner = game.getBoard().getSettlementOwner(spot);
            if (owner != null && owner != game.getCurrentPlayer() && !names.contains(owner.getName())
                    && owner.getHand().totalAmountOfCards() > 0) {
                names.add(owner.getName());
            }
        }
        return names;
    }

    private Map<Player, Map<ResourceType, Integer>> snapshotHands() {
        Map<Player, Map<ResourceType, Integer>> snapshot = new HashMap<>();
        for (Player player : game.getPlayers()) {
            Map<ResourceType, Integer> hand = new EnumMap<>(ResourceType.class);
            for (ResourceType type : ResourceType.values()) {
                hand.put(type, player.getHand().amountOfCards(type));
            }
            snapshot.put(player, hand);
        }
        return snapshot;
    }

    private void reportProduction(Map<Player, Map<ResourceType, Integer>> before) {
        boolean anyone = false;
        for (Player player : game.getPlayers()) {
            Map<ResourceType, Integer> gained = new EnumMap<>(ResourceType.class);
            for (ResourceType type : ResourceType.values()) {
                int delta = player.getHand().amountOfCards(type) - before.get(player).get(type);
                if (delta > 0) {
                    gained.put(type, delta);
                }
            }
            if (!gained.isEmpty()) {
                say(player, player.getName() + " received " + describe(gained) + ".");
                anyone = true;
            }
        }
        if (!anyone) {
            say(null, "Nobody received any resources.");
        }
    }

    private String describe(Map<ResourceType, Integer> cards) {
        List<String> parts = new ArrayList<>();
        for (Map.Entry<ResourceType, Integer> entry : cards.entrySet()) {
            if (entry.getValue() > 0) {
                parts.add(entry.getValue() + " " + resourceName(entry.getKey()));
            }
        }
        return parts.isEmpty() ? "nothing" : String.join(", ", parts);
    }

    static String resourceName(ResourceType type) {
        return switch (type) {
            case WHEAT -> "wheat";
            case SHEEP -> "sheep";
            case ORE -> "ore";
            case WOOD -> "wood";
            case BRICK -> "brick";
        };
    }

    static String cardName(DevelopmentCardType type) {
        return switch (type) {
            case KNIGHT -> "Knight";
            case VICTORY_POINT -> "Victory Point";
            case ROAD_BUILDING -> "Road Building";
            case YEAR_OF_PLENTY -> "Year of Plenty";
            case MONOPOLY -> "Monopoly";
        };
    }

    private void say(Player player, String text) {
        Map<String, Object> entry = new LinkedHashMap<>();
        entry.put("text", text);
        entry.put("player", player == null ? null : player.getName());
        log.add(entry);
        if (log.size() > MAX_LOG) {
            log.remove(0);
        }
    }

    private void bump() {
        version++;
    }

    private void require(Phase expected) {
        if (game == null) {
            throw new IllegalStateException("No game is running");
        }
        if (phase != expected) {
            throw new IllegalStateException(switch (phase) {
                case LOBBY -> "No game is running";
                case SETUP_SETTLEMENT -> "Place a settlement first";
                case SETUP_ROAD -> "Place a road next to your new settlement first";
                case ROLL -> "Roll the dice first";
                case DISCARD -> "Players must discard before the robber moves";
                case ROBBER -> "Move the robber first";
                case ACTIONS -> "You already rolled this turn";
                case FINISHED -> "The game is over";
            });
        }
    }

    private Player player(String name) {
        for (Player player : game.getPlayers()) {
            if (player.getName().equals(name)) {
                return player;
            }
        }
        throw new IllegalArgumentException("Unknown player: " + name);
    }

    private HexTile tile(int index) {
        List<HexTile> tiles = game.getBoard().getTiles();
        if (index < 0 || index >= tiles.size()) {
            throw new IllegalArgumentException("No hex with index " + index);
        }
        return tiles.get(index);
    }

    private Intersection intersection(int id) {
        Board board = game.getBoard();
        if (id < 0 || id >= board.getIntersections().size()) {
            throw new IllegalArgumentException("No intersection with id " + id);
        }
        return BoardLookup.findIntersection(board, id);
    }

    private Edge edge(int fromId, int toId) {
        Edge edge = BoardLookup.findEdge(game.getBoard(), intersection(fromId), intersection(toId));
        if (edge == null) {
            throw new IllegalArgumentException("Those two intersections are not next to each other");
        }
        return edge;
    }
}
