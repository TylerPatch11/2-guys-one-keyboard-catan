package catan.turns;

import java.util.List;
import catan.Game;
import catan.Player;
import catan.board.Intersection;
import catan.board.Edge;

public class GameSetupService {

    private Game game;

    private List<Player> placementOrder;

    private int step;

    public Player getCurrentPlacer(){
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public void placeSettlement(Intersection spot){
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public void placeRoad(Edge edge){
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public Boolean isComplete(){
        throw new UnsupportedOperationException("Not implemented yet");
    }

    private void grantStartingResources(Player p, Intersection spot){
        throw new UnsupportedOperationException("Not implemented yet");
    }
}
