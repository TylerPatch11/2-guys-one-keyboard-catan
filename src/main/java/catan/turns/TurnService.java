package catan.turns;

import catan.Dice;
import catan.Game;
import catan.Player;
import catan.board.HexTile;
import catan.board.Intersection;
import catan.board.Edge;
import catan.resources.ResourceInventory;
import catan.cards.DevelopmentCardType;

public class TurnService {
    private Game game;
    private final Dice dice;

    public TurnService(Game game, Dice dice){
        this.game = game;
        this.dice = dice;
    }

    public int rollDice(){
        return dice.roll();
    }

    private void produceResources(int roll){
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public void discard(Player p, ResourceInventory cards){
        //hmmmmmm little confuesed on how to acesses the player inventory since only Resource Inventory can remove cards from a players hand
        //maybe add a remove function in the player class but that feels redundant
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public void moveRobber(HexTile hex, Player victim){
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public void buildRoad(Edge edge){
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public void buildSettlement(Intersection spot){
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public void buildCity(Intersection spot){ //might be better to make citys and settlements stratagies to switch their type easier
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public void buyDevelopmentCard(){
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public void playDevelopmentCard(DevelopmentCardType card){ //could even use the strat pattern for dev cards maybe
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public void endTurn(){
        throw new UnsupportedOperationException("Not implemented yet");
    }

}
