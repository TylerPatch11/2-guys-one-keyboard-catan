package catan.cards;

import java.util.Deque;
public class DevelopmentCardFactory {
    
    public DevelopmentCard create(DevelopmentCardType type){
        return new DevelopmentCard(type);
    }

    public Deque<DevelopmentCard> createShuffledDeck(){
        throw new UnsupportedOperationException("Not implemented yet");
    }

}
