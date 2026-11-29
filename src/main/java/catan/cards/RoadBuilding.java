package catan.cards;

import catan.turns.TurnService;

class RoadBuilding implements DevelopmentCardEffect {
    private static final int ROADS_TO_PLACE = 2;

    public void playDevelopmentCard(TurnService turns, PlayerChoices choices){
        for (int i = 0; i < ROADS_TO_PLACE; i++) {
            turns.placeFreeRoad(choices.chooseRoadLocation());
        }
    }
}
