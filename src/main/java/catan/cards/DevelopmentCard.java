package catan.cards;

public class DevelopmentCard {
    private DevelopmentCardType type;
    private int turnBought;
    private Boolean played;

    public DevelopmentCard(DevelopmentCardType type) {
        this.type = type;
    }

    public DevelopmentCardType getType(){
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public void markBought(int turn){
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public Boolean canBePlayed(int currentTurn){
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public void markPlayed(){
        throw new UnsupportedOperationException("Not implemented yet");
    }
}
