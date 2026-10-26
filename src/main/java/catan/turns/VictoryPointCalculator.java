package catan.turns;

import java.util.List;
import java.util.Optional;
import catan.Game;
import catan.Player;
import catan.pieces.Building;

public class VictoryPointCalculator {

    public int currentVictoryPoints(){
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public Optional<Player> findWinner(Game game){
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public Optional<Player> longestRoadOwner(Game game){
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public Optional<Player> largestArmyOwner(Game game){
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public int pointsFromBuildings(List<Building> buildings) {
        return 0; // need to implment
        // loop, sum building.victoryPoints(). Never check the class.
    }

}
