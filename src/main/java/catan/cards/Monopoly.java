package catan.cards;

import catan.resources.ResourceType;
import catan.turns.TurnService;

class Monopoly implements DevelopmentCardEffect {
    public void playDevelopmentCard(TurnService turns, PlayerChoices choices){
        ResourceType type = choices.chooseResource();
        turns.monopolize(type);
    }
}
