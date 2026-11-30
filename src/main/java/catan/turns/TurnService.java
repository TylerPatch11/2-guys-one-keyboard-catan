package catan.turns;

import java.util.List;
import java.util.Random;

import catan.Dice;
import catan.Game;
import catan.Player;
import catan.board.HexTile;
import catan.board.Intersection;
import catan.board.Board;
import catan.board.Edge;
import catan.resources.ResourceBank;
import catan.resources.ResourceInventory;
import catan.resources.ResourceType;
import catan.cards.DevelopmentCard;
import catan.cards.DevelopmentCardType;
import catan.cards.PlayerChoices;
import catan.board.Robber;
import java.util.List;

public class TurnService {
    private Game game;
    private final Dice dice;
    private final Robber robber;
    private final Random random = new Random();

    public TurnService(Game game, Dice dice){
        this.game = game;
        this.dice = dice;
        this.robber = game.getBoard().getRobber();
    }

    public int rollDice(){
        int roll = dice.roll();
        if(roll != 7){
            produceResources(roll);
        }
        return roll;
    }

    private void produceResources(int roll){
        Board board = game.getBoard();
        ResourceBank bank = game.getBank();

        //need to find tile with the number
        for (HexTile tile : board.findTileWithNumber(roll)) {
            // the robber blocks the hex it is sitting on
            if (tile == robber.getCurrHexTile()) {
                continue;
            }
            ResourceType resource = ResourceType.valueOf(tile.getHexType().name()); //converts

            for (Intersection spot : board.getIntersections(tile)) {
                Player owner = board.getSettlementOwner(spot);
                if (owner == null) {
                    continue;
                }
                // settlement yields 1, city yields 2
                int amount = board.getBuilding(spot).resourceYield();
                if (bank.canPay(resource, amount)) {
                    bank.payOut(owner, resource, amount);
                }
            }
        }
    }

    public void discard(Player p, ResourceInventory cards){
        //hmmmmmm little confuesed on how to acesses the player inventory since only Resource Inventory can remove cards from a players hand
        //maybe add a remove function in the player class but that feels redundant
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public void moveRobber(HexTile hex, Player victim){
        robber.moveRobberHex(hex);
        if (victim != null && victim.getHand().totalAmountOfCards() > 0) {
            ResourceType stolen = victim.getHand().removeRandom(random);
            game.getCurrentPlayer().getHand().add(stolen, 1);
        }
    }

    public void monopolize(ResourceType type){
        Player current = game.getCurrentPlayer();
        for (Player other : game.getPlayers()) {
            if (other == current) continue;
            int amount = other.getHand().amountOfCards(type);
            if (amount > 0) {
                other.getHand().remove(type, amount);
                current.getHand().add(type, amount);
            }
        }
    }

    // year of plenty
    public void takeFromBank(ResourceType type){
        game.getBank().payOut(game.getCurrentPlayer(), type, 1);
    }

    // road building
    public void placeFreeRoad(Edge edge){
        game.getBoard().placeRoad(edge, game.getCurrentPlayer());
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

    public void playDevelopmentCard(DevelopmentCardType type, PlayerChoices choices){
        for (DevelopmentCard card : game.getCurrentPlayer().getDevelopmentCards()) {
            if (card.getType() == type && card.canBePlayed(game.getTurnNumber())) {
                type.effect().playDevelopmentCard(this, choices);
                card.markPlayed();
                return;
            }
        }
        throw new IllegalArgumentException("No playable " + type + " card in hand");
    }

    public void endTurn(){
        throw new UnsupportedOperationException("Not implemented yet");
    }

}
