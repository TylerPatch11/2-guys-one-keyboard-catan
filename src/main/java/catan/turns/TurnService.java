package catan.turns;

import java.util.Map;
import java.util.Optional;
import java.util.Random;

import catan.Dice;
import catan.Game;
import catan.Player;
import catan.board.HexTile;
import catan.board.Intersection;
import catan.board.Board;
import catan.board.Edge;
import catan.resources.BuildCost;
import catan.resources.ResourceBank;
import catan.resources.ResourceType;
import catan.cards.DevelopmentCard;
import catan.cards.DevelopmentCardType;
import catan.cards.PlayerChoices;
import catan.board.Robber;

public class TurnService {
    private static final int MAX_HAND_BEFORE_DISCARD = 7;

    private Game game;
    private final Dice dice;
    private final Robber robber;
    private final Random random = new Random();
    private boolean hasPlayedDevelopmentCardThisTurn = false;
    private final VictoryPointCalculator scoring = new VictoryPointCalculator();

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
            if (tile == robber.getCurrHexTile() || !tile.getHexType().producesResources()) {
                continue;
            }
            ResourceType resource = tile.getHexType().getResource();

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

    // when a 7 is rolled players holding more than 7 cards must discard half rounded down
    public int cardsToDiscard(Player player){
        int total = player.getHand().totalAmountOfCards();
        if(total > MAX_HAND_BEFORE_DISCARD){
            return total / 2;
        }
        return 0;
    }

    public void discard(Player player, Map<ResourceType, Integer> cards){
        int required = cardsToDiscard(player);
        if(required == 0){
            throw new IllegalStateException(player.getName() + " does not have to discard");
        }

        int chosen = 0;
        for(int amount : cards.values()){
            if(amount < 0){
                throw new IllegalArgumentException("Cannot discard a negative number of cards");
            }
            chosen += amount;
        }
        if(chosen != required){
            throw new IllegalArgumentException(player.getName() + " must discard exactly " + required + " cards");
        }
        if(!player.getHand().canAfford(cards)){
            throw new IllegalArgumentException(player.getName() + " does not hold those cards");
        }

        player.getHand().removeAll(cards);
        game.getBank().collect(cards);
    }

    public void moveRobber(HexTile hex, Player victim){
        if (hex == null || !game.getBoard().getTiles().contains(hex)) {
            throw new IllegalArgumentException("Choose a hex on the board");
        }
        if(hex == robber.getCurrHexTile()){
            throw new IllegalArgumentException("The robber must move to a different hex");
        }
        if(victim == game.getCurrentPlayer()){
            throw new IllegalArgumentException("You cannot steal from yourself");
        }
        if (victim != null && !game.getBoard().getPlayersOnHex(hex).contains(victim)) {
            throw new IllegalArgumentException("Victim must own a building on the chosen hex");
        }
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
        if(game.getCurrentPlayer().getHand().canAfford(BuildCost.ROAD.getCost())){
            game.getBoard().placeRoad(edge, game.getCurrentPlayer());
            game.getCurrentPlayer().getHand().removeAll(BuildCost.ROAD.getCost());
            game.getBank().collect(BuildCost.ROAD.getCost());
        } else {
            throw new IllegalStateException("Player does not meet required resources, 1 Brick and 1 Wood");
        }
    }

    public void buildSettlement(Intersection spot){ 
        if(game.getCurrentPlayer().getHand().canAfford(BuildCost.SETTLEMENT.getCost())){
            if (!game.getBoard().hasRoadConnection(spot, game.getCurrentPlayer())) {
                throw new IllegalArgumentException("Settlement must connect to your existing road");
            }
            game.getBoard().placeSettlement(spot, game.getCurrentPlayer());
            game.getCurrentPlayer().getHand().removeAll(BuildCost.SETTLEMENT.getCost());
            game.getBank().collect(BuildCost.SETTLEMENT.getCost());
        } else {
            throw new IllegalStateException("Player does not meet required resources, 1 Wood, 1 Wheat, 1 Brick, and 1 Sheep");
        }
    }

    public void buildCity(Intersection spot){  
        if(game.getCurrentPlayer().getHand().canAfford(BuildCost.CITY.getCost())){
            game.getBoard().upgradeToCity(spot, game.getCurrentPlayer());
            game.getCurrentPlayer().getHand().removeAll(BuildCost.CITY.getCost());
            game.getBank().collect(BuildCost.CITY.getCost());
        } else {
            throw new IllegalStateException("Player does not meet required resources, 3 Ore and 2 Wheat");
        }
    }

    public void buyDevelopmentCard(){
        if(game.getDevelopmentCardDeck().isEmpty()){
            throw new IllegalStateException ("Development card deck is empty. No more cards to be bought");
        }
        if(game.getCurrentPlayer().getHand().canAfford(BuildCost.DEVELOPMENT_CARD.getCost())){
            DevelopmentCard card = game.drawDevelopmentCard();
            card.markBought(game.getTurnNumber());
            game.getCurrentPlayer().addDevelopmentCard(card);
            game.getCurrentPlayer().getHand().removeAll(BuildCost.DEVELOPMENT_CARD.getCost());
            game.getBank().collect(BuildCost.DEVELOPMENT_CARD.getCost());
        } else {
            throw new IllegalStateException("Player does not meet required resources, 1 Sheep, 1 Wheat, and 1 Ore");
        }
    }

    public void playDevelopmentCard(DevelopmentCardType type, PlayerChoices choices){
        if(hasPlayedDevelopmentCardThisTurn){
            throw new IllegalStateException("Only one development card can be played per turn");
        }
        for (DevelopmentCard card : game.getCurrentPlayer().getDevelopmentCards()) {
            if (card.getType() == type && card.canBePlayed(game.getTurnNumber())) {
                type.effect().playDevelopmentCard(this, choices);
                card.markPlayed();
                hasPlayedDevelopmentCardThisTurn = true;
                return; 
            }
        }
        throw new IllegalArgumentException("No playable " + type + " card in hand");
    }

    public Optional<Player> endTurn(){
        Optional<Player> winner = scoring.findWinner(game);
        if (winner.isEmpty()) {
            game.advanceTurn();
            hasPlayedDevelopmentCardThisTurn = false;
        }
        return winner;
    }

    public int getVictoryPoints(Player player){ // written by Claude Fable 5.2 for UI purposes
        return scoring.currentVictoryPoints(game, player); // written by Claude Fable 5.2 for UI purposes
    } // written by Claude Fable 5.2 for UI purposes

}
