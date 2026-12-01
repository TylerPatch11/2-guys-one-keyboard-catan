package catan.turns;

import java.util.ArrayList;
import java.util.List;
import catan.Game;
import catan.Player;
import catan.board.Intersection;
import catan.board.Edge;
import catan.board.HexTile;
import catan.board.HexType;
import catan.resources.ResourceType;
import java.util.ListIterator;

public class GameSetupService {

    private final Game game;
    private final List<Player> placementOrder;

    private int step;
    private Intersection pendingSettlement;

    public GameSetupService(Game game) {
        this.game = game;

        List<Player> players = game.getPlayers();
        List<Player> order = new ArrayList<>();

        ListIterator<Player> iterator = players.listIterator();

        while (iterator.hasNext()) {
            order.add(iterator.next());
        }

        while (iterator.hasPrevious()) {
            order.add(iterator.previous());
        }

        placementOrder = List.copyOf(order);
    }

    public Player getCurrentPlacer() {
        if (isComplete()) {
            throw new IllegalStateException("Initial placement is complete");
        }
        return placementOrder.get(step);
    }

    public List<Player> getPlacementOrder() {
        return placementOrder;
    }

    public void placeSettlement(Intersection spot) {
        Player player = getCurrentPlacer();
        if (pendingSettlement != null) {
            throw new IllegalStateException("Place a road before another settlement");
        }
        game.getBoard().placeSettlement(spot, player);
        pendingSettlement = spot;
        if (step >= game.getPlayers().size()) {
            grantStartingResources(player, spot);
        }
    }

    public void placeRoad(Edge edge) {
        Player player = getCurrentPlacer();
        if (pendingSettlement == null) {
            throw new IllegalStateException("Place a settlement before a road");
        }
        if (edge == null || (edge.first() != pendingSettlement && edge.second() != pendingSettlement)) {
            throw new IllegalArgumentException("The road must touch the settlement just placed");
        }
        game.getBoard().placeRoad(edge, player);
        pendingSettlement = null;
        step++;
    }

    public boolean isComplete() {
        return step == placementOrder.size();
    }

    private void grantStartingResources(Player player, Intersection spot) {
        var board = game.getBoard();
        var bank = game.getBank();
        for (HexTile tile : board.getTiles()) {
            if (tile.getHexType() != HexType.DESERT && board.getIntersections(tile).contains(spot)) {
                ResourceType resource = ResourceType.valueOf(tile.getHexType().name());
                if (bank.canPay(resource, 1)) {
                    bank.payOut(player, resource, 1);
                }
            }
        }
    }
}
