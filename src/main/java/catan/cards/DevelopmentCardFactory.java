package catan.cards;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
public class DevelopmentCardFactory {
    
    public DevelopmentCard create(DevelopmentCardType type){
        return new DevelopmentCard(type);
    }

    public Deque<DevelopmentCard> createShuffledDeck(){
        List<DevelopmentCard> cards = new ArrayList<>();
        for (DevelopmentCardType type : DevelopmentCardType.values()) {
            for (int i = 0; i < type.getCopiesInDeck(); i++) {
                cards.add(create(type));         
            }
        }
        Collections.shuffle(cards);
        return new ArrayDeque<>(cards);
    }

}
