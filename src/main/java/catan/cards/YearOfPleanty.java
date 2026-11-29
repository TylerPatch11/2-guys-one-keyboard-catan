package catan.cards;

import catan.turns.TurnService;

class YearOfPleanty implements DevelopmentCardEffect {
    private static final int CARDS_TO_TAKE = 2;

    public void playDevelopmentCard(TurnService turns, PlayerChoices choices){
        for (int i = 0; i < CARDS_TO_TAKE; i++) {
            turns.takeFromBank(choices.chooseResource());
        }
    }
}
