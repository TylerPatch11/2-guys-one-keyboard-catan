package catan.cards;

public class DevelopmentCard {
    private DevelopmentCardType type;
    private int turnBought;
    private boolean played;

    public DevelopmentCard(DevelopmentCardType type) {
        this.type = type;
    }

    public DevelopmentCardType getType(){
        return type;
    }

    public void markBought(int turn){
        this.turnBought = turn;
        this.played = false;
    }

    public Boolean canBePlayed(int currentTurn){
        if(currentTurn > turnBought && type != DevelopmentCardType.VICTORY_POINT && !played){
            return true;
        }
        return false;
    }

    public void markPlayed(){
        this.played = true;
    }

    public boolean isPlayed() {
        return played;
    }
}
