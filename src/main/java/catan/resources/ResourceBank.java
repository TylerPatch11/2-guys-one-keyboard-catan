package catan.resources;

import java.util.Map;
import catan.Player;

public class ResourceBank {
    private static final int MAX_AMOUNT_OF_RESOURCE_TYPE = 19;
    
    private ResourceInventory supply = new ResourceInventory();

    public Boolean canPay(ResourceType resource, int amount){
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public void payOut(Player player, ResourceType resource, int amount){
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public void collect (Map<ResourceType, Integer> cards){
        throw new UnsupportedOperationException("Not implemented yet");
    }
}
