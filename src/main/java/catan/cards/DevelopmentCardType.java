package catan.cards;

public enum DevelopmentCardType {    
    KNIGHT(14), VICTORY_POINT(5), ROAD_BUILDING(2), YEAR_OF_PLENTY(2), MONOPOLY(2);

    private final int copiesInDeck;

    DevelopmentCardType(int copiesInDeck) {
        this.copiesInDeck = copiesInDeck;
    }

    public int getCopiesInDeck(){
        return this.copiesInDeck;
    }

}
