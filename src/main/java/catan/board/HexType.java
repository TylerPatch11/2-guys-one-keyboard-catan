package catan.board;

import catan.resources.ResourceType;

public enum HexType {
    DESERT(null),
    BRICK(ResourceType.BRICK),
    WOOD(ResourceType.WOOD),
    ORE(ResourceType.ORE),
    WHEAT(ResourceType.WHEAT),
    SHEEP(ResourceType.SHEEP);

    private final ResourceType resource;

    HexType(ResourceType resource) {
        this.resource = resource;
    }

    public ResourceType getResource() {
        return resource;
    }

    public boolean producesResources() {
        return resource != null;
    }
}
