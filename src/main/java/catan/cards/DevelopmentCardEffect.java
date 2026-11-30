package catan.cards;
import catan.turns.TurnService;

public interface DevelopmentCardEffect {
    void playDevelopmentCard(TurnService turns, PlayerChoices choices);
}

