package catan.cards;

public class DevelopmentCard {
    private DevelopmentCardType type;
    private int turnBought;
    private Boolean played;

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
        if(currentTurn == turnBought-1 && type != DevelopmentCardType.VICTORY_POINT){
            return true;
        }
        return false;
    }

    public void markPlayed(){
        this.played = false;
    }
}
