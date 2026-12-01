package catan.board;

import catan.Player;
import catan.pieces.Building;
import catan.pieces.City;
import catan.pieces.Settlement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import static catan.board.HexType.*;

public class Board {
    private final Map<HexTile, List<Intersection>> cornersByTile;
    private final Map<HexTile, List<Edge>> edgesByTile;
    private final List<HexTile> tiles;
    private final List<Intersection> intersections;
    private final List<Edge> edges;
    private final Robber robber;
    private final Map<Intersection, Player> settlementOwners = new LinkedHashMap<>();
    private final Map<Intersection, Building> buildings = new LinkedHashMap<>();
    private final Map<Edge, Player> roadOwners = new LinkedHashMap<>();

    private Board(Map<HexTile, List<Intersection>> cornersByTile,
                  Map<HexTile, List<Edge>> edgesByTile,
                  List<Intersection> intersections, List<Edge> edges) {
        tiles = List.copyOf(cornersByTile.keySet());
        this.cornersByTile = Map.copyOf(cornersByTile);
        this.edgesByTile = Map.copyOf(edgesByTile);
        this.intersections = List.copyOf(intersections);
        this.edges = List.copyOf(edges);
        robber = new Robber(tiles.stream().filter(tile -> tile.getHexType() == DESERT)
                .findFirst().orElseThrow());
    }

    public Player getSettlementOwner(Intersection spot) {
        return settlementOwners.get(spot);
    }

    public Player getRoadOwner(Edge edge) {
        return roadOwners.get(edge);
    }

    public List<Building> getBuildings(Player player) {
        return intersections.stream()
                .filter(spot -> settlementOwners.get(spot) == player)
                .map(buildings::get)
                .toList();
    }

    public void upgradeToCity(Intersection spot, Player player) {
        Objects.requireNonNull(player);
        if (settlementOwners.get(spot) != player || !(buildings.get(spot) instanceof Settlement)) {
            throw new IllegalArgumentException("Choose your own settlement to upgrade");
        }
        buildings.put(spot, new City());
    }

    public void placeSettlement(Intersection spot, Player player) {
        Objects.requireNonNull(player);
        if (spot == null || !intersections.contains(spot) || settlementOwners.containsKey(spot)) {
            throw new IllegalArgumentException("Choose an empty intersection on the board");
        }
        for (Edge edge : edges) {
            if ((edge.first() == spot && settlementOwners.containsKey(edge.second()))
                    || (edge.second() == spot && settlementOwners.containsKey(edge.first()))) {
                throw new IllegalArgumentException("Settlements cannot occupy adjacent intersections");
            }
        }
        settlementOwners.put(spot, player);
        buildings.put(spot, new Settlement());
    }

    public void placeRoad(Edge edge, Player player) {
        Objects.requireNonNull(player);
        if (edge == null || !edges.contains(edge) || roadOwners.containsKey(edge)) {
            throw new IllegalArgumentException("Choose an empty edge on the board");
        }
        if (!hasRoadConnection(edge.first(), player) && !hasRoadConnection(edge.second(), player)) {
            throw new IllegalArgumentException("Road must connect to your existing road or building");
        }
        roadOwners.put(edge, player);
    }

    private boolean hasRoadConnection(Intersection spot, Player player) {
        Player owner = getSettlementOwner(spot);
        if (owner != null) {
            return owner == player;
            //returns true if settlement of city is present and owned by the player
        }
        for (Edge edge : edges) {
            if ((edge.first() == spot || edge.second() == spot) && getRoadOwner(edge) == player) {
                return true;
            }
            //returns true if road is present and owned by the player
        }
        return false;
    }

    public static Builder getNewBuilder(HexTileFactory hexTileFactory) {
        return new Builder(hexTileFactory);
    }

    public List<HexTile> getTiles() {
        return tiles;
    }

    public List<Intersection> getIntersections() {
        return intersections;
    }

    public List<Edge> getEdges() {
        return edges;
    }

    public List<Intersection> getIntersections(HexTile tile) {
        return cornersByTile.getOrDefault(tile, List.of());
    }

    public List<Player> getPlayersOnHex(HexTile tile) {
        return getIntersections(tile).stream().map(this::getSettlementOwner) .filter(Objects::nonNull) .distinct().toList();
    }

    public List<Edge> getEdges(HexTile tile) {
        return edgesByTile.getOrDefault(tile, List.of());
    }

    public Robber getRobber() {
        return robber;
    }

    public List<HexTile> findTileWithNumber(int roll){
        List<HexTile> tilesWithRoll = new ArrayList<>();
        for(HexTile typeOfTile: tiles){
            if(typeOfTile.getNumberToken() == roll){
                tilesWithRoll.add(typeOfTile);
            }
        }
        return tilesWithRoll;
    }

    public Building getBuilding(Intersection spot) {
        return buildings.get(spot);
    }


    public static class Builder {
        private static final List<TileSpec> DEFAULT_LAYOUT = List.of(
                new TileSpec(WOOD, 6), new TileSpec(SHEEP, 3), new TileSpec(WHEAT, 8),
                new TileSpec(BRICK, 2), new TileSpec(ORE, 9), new TileSpec(WOOD, 10), new TileSpec(SHEEP, 4),
                new TileSpec(WHEAT, 5), new TileSpec(BRICK, 11), new TileSpec(DESERT, 0),
                new TileSpec(ORE, 12), new TileSpec(WOOD, 4),
                new TileSpec(SHEEP, 10), new TileSpec(WHEAT, 9), new TileSpec(BRICK, 5), new TileSpec(ORE, 11),
                new TileSpec(WOOD, 8), new TileSpec(SHEEP, 3), new TileSpec(WHEAT, 6));

        private static final List<Corner> CORNER_OFFSETS = List.of(
                new Corner(0, -2), new Corner(1, -1), new Corner(1, 1),
                new Corner(0, 2), new Corner(-1, 1), new Corner(-1, -1));

        private final HexTileFactory hexTileFactory;
        private final List<TileSpec> layout = new ArrayList<>();

        private Builder(HexTileFactory hexTileFactory) {
            this.hexTileFactory = Objects.requireNonNull(hexTileFactory);
        }

        public Builder addHexTile(HexType hexType, int numberToken) {
            layout.add(new TileSpec(hexType, numberToken));
            return this;
        }

        public Board build() {
            List<TileSpec> specs = layout.isEmpty() ? DEFAULT_LAYOUT : layout;
            validateLayout(specs);
            Map<Corner, Intersection> intersections = new LinkedHashMap<>();
            Map<Edge, Edge> edges = new LinkedHashMap<>();
            Map<HexTile, List<Intersection>> cornersByTile = new LinkedHashMap<>();
            Map<HexTile, List<Edge>> edgesByTile = new LinkedHashMap<>();

            int tileIndex = 0;
            for (int row = -2; row <= 2; row++) {
                // Axial coordinates form rows of 3, 4, 5, 4, and 3 hexes.
                for (int column = Math.max(-2, -row - 2); column <= Math.min(2, -row + 2); column++) {
                    TileSpec spec = specs.get(tileIndex++);
                    HexTile tile = hexTileFactory.createHexTile(spec.type(), spec.token());
                    int centerX = 2 * column + row;
                    int centerY = 3 * row;
                    List<Intersection> corners = new ArrayList<>(6);
                    for (Corner offset : CORNER_OFFSETS) {
                        Corner position = new Corner(centerX + offset.x(), centerY + offset.y());
                        corners.add(intersections.computeIfAbsent(position,
                                unused -> new Intersection(intersections.size())));
                    }

                    List<Edge> tileEdges = new ArrayList<>(6);
                    for (int i = 0; i < corners.size(); i++) {
                        Edge side = new Edge(corners.get(i), corners.get((i + 1) % corners.size()));
                        tileEdges.add(edges.computeIfAbsent(side, unused -> side));
                    }
                    cornersByTile.put(tile, List.copyOf(corners));
                    edgesByTile.put(tile, List.copyOf(tileEdges));
                }
            }

            return new Board(cornersByTile, edgesByTile,
                    List.copyOf(intersections.values()), List.copyOf(edges.values()));
        }

        private static void validateLayout(List<TileSpec> specs) {
            List<HexType> terrain = specs.stream().map(TileSpec::type).sorted().toList();
            List<HexType> standardTerrain = DEFAULT_LAYOUT.stream().map(TileSpec::type).sorted().toList();
            List<Integer> tokens = specs.stream().map(TileSpec::token).sorted().toList();
            List<Integer> standardTokens = DEFAULT_LAYOUT.stream().map(TileSpec::token).sorted().toList();
            if (!terrain.equals(standardTerrain) || !tokens.equals(standardTokens)) {
                throw new IllegalStateException("A board requires the standard terrain and number token counts");
            }
        }

        private record Corner(int x, int y) {}

        private record TileSpec(HexType type, int token) {
            private TileSpec {
                HexTile.validate(type, token);
            }
        }
    }
}
