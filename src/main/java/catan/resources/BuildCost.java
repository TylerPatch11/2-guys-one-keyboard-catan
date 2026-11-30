package catan.resources;

import catan.resources.ResourceType;
import java.util.Map;

public enum BuildCost {
    ROAD(Map.of(ResourceType.WOOD, 1, ResourceType.BRICK, 1)),
    SETTLEMENT(Map.of(ResourceType.WOOD, 1, ResourceType.BRICK, 1, ResourceType.WHEAT, 1, ResourceType.SHEEP, 1)),
    CITY(Map.of(ResourceType.WHEAT, 2, ResourceType.ORE, 3)),
    DEVELOPMENT_CARD(Map.of(ResourceType.WHEAT, 1, ResourceType.ORE, 1 , ResourceType.SHEEP, 1 ));

    private final Map<ResourceType, Integer> cost;

    BuildCost(Map<ResourceType, Integer> cost) {
        this.cost = cost;
    }

    public Map<ResourceType, Integer> getCost() {
        return cost;
    }
}
