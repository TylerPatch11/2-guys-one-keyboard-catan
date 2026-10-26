package catan.resources;

import java.util.EnumMap;
import java.util.Map;
import java.util.Random;

public class ResourceInventory {
    private EnumMap<ResourceType, Integer> inventory = new EnumMap<>(ResourceType.class);   // WHEAT, SHEEP, ORE, WOOD, BRICK;

    public ResourceInventory(Map<ResourceType, Integer> myCards){
        for (ResourceType typeOfResource : ResourceType.values()){
            inventory.put(typeOfResource, myCards.getOrDefault(typeOfResource, 0));
        }
    }

    public ResourceInventory(int resourceAmount){
        for (ResourceType typeOfResource : ResourceType.values()){
            inventory.put(typeOfResource, resourceAmount);
        }
    }

    public ResourceInventory(){
        this(0);
    }

    public void add(ResourceType resource, int amountOfCards){
        if (amountOfCards <= 0 ){
            throw new IllegalArgumentException ("Cant add negitave number of cards");
        }
        inventory.put(resource, inventory.get(resource) + amountOfCards);
    }

    public void remove(ResourceType resource, int amountOfCards){
        if (amountOfCards <= 0){
            throw new IllegalArgumentException("Cant remove negitave number of cards");
        }
        if (inventory.get(resource) < amountOfCards){
            throw new IllegalArgumentException("Cant remove more " + resource + " than are held");
        }
        inventory.put(resource, inventory.get(resource) - amountOfCards);
    }

    public int amountOfCards(ResourceType resource){
        return inventory.get(resource);
    }

    public int totalAmountOfCards(){
        int total = 0;
        for (ResourceType typeOfResource : ResourceType.values()){
            total += inventory.get(typeOfResource);
        }
        return total;
    }

    public boolean canAfford(Map<ResourceType, Integer> cost){
        for (ResourceType typeOfResource : ResourceType.values()){
            if(inventory.get(typeOfResource) < cost.getOrDefault(typeOfResource, 0)){
                return false;
            }
        }
        return true;
    }

    public void removeAll(Map<ResourceType, Integer> cost){
        if (!canAfford(cost)){
            throw new IllegalArgumentException("Cant remove more cards than are held");
        }
        for (Map.Entry<ResourceType, Integer> entry : cost.entrySet()){
            inventory.put(entry.getKey(), inventory.get(entry.getKey()) - entry.getValue());
        }
    }

    public ResourceType removeRandom(Random random){
        int total = totalAmountOfCards();
        if (total == 0) {
            throw new IllegalStateException("Cant remove a card from an empty inventory");
        }

        int position = random.nextInt(total);

        for (ResourceType type : ResourceType.values()) {
            position -= inventory.get(type);
            if (position < 0) {
                remove(type, 1);
                return type;
            }
        }
        throw new IllegalStateException("Unreachable position was within total");
    }
}
