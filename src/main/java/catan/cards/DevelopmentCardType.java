package catan.cards;

public enum DevelopmentCardType {    
    KNIGHT, VICTORY_POINT, ROAD_BUILDING, YEAR_OF_PLENTY, MONOPOLY; 

    private static final int MAX_AMOUNT_OF_KNIGHTS = 14;
    private static final int MAX_AMOUNT_OF_VICTORY_POINTS = 5;
    private static final int MAX_AMOUNT_OF_SPECIAL_DEV_CARD = 2; //road building, year of plenty, monopoly

    public int getCopiesInDeck(){
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public int getKnights(){
        return MAX_AMOUNT_OF_KNIGHTS;
    }

    public int getVictoryPoints(){
        return MAX_AMOUNT_OF_VICTORY_POINTS;
    }

    public int getMonoplys(){
        return MAX_AMOUNT_OF_SPECIAL_DEV_CARD;
    }

    public int getRoadBuildings(){
        return MAX_AMOUNT_OF_SPECIAL_DEV_CARD;
    }

    public int getYearOfPlentys(){
        return MAX_AMOUNT_OF_VICTORY_POINTS;
    }


}
