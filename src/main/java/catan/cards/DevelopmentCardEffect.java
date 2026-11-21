package catan.cards;
import catan.turns.TurnService;

interface DevelopmentCardEffect {
    void playDevelopmentCard(TurnService turns, PlayerChoices choices);
}

