package catan.resources;

import java.util.EnumMap;
import java.util.Map;
import java.util.Random;

public class ResourceInventory {
    private EnumMap<ResourceType, Integer> counts;

    public void add(ResourceType resource, int amount){
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public void remove(ResourceType resource, int amount){
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public int count(ResourceType resource){
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public int total(){
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public Boolean containsAll(Map<ResourceType, Integer> cost){
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public void removeAll(Map<ResourceType, Integer> cost){
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public ResourceType removeRandom(Random random){
        throw new UnsupportedOperationException("Not implemented yet");
    }
     
}
