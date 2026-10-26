package catan.resources;

import java.util.Map;
import catan.Player;

public class ResourceBank {
    private static final int MAX_AMOUNT_OF_RESOURCE_TYPE = 19;

    private ResourceInventory bankInventory = new ResourceInventory(MAX_AMOUNT_OF_RESOURCE_TYPE);

    public boolean canPay(ResourceType resource, int amount){
        return bankInventory.amountOfCards(resource) >= amount;
    }

    public void payOut(Player player, ResourceType resource, int amount){
        if (!canPay(resource, amount)){
            throw new IllegalArgumentException("Bank does not have " + amount + " " + resource);
        }
        bankInventory.remove(resource, amount);
        player.getHand().add(resource, amount);
    }

    public void collect (Map<ResourceType, Integer> cards){
        for (ResourceType typeOfResource : ResourceType.values()){
            if(cards.getOrDefault(typeOfResource, 0) > 0){
                bankInventory.add(typeOfResource, cards.get(typeOfResource));
            }
        }
    }
}
