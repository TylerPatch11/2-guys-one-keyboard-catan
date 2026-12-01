package catan.board;

import catan.resources.ResourceType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class HexTypeTest {
    @Test
    void producingTerrainsMapToTheirResources() {
        assertSame(ResourceType.BRICK, HexType.BRICK.getResource());
        assertSame(ResourceType.WOOD, HexType.WOOD.getResource());
        assertSame(ResourceType.ORE, HexType.ORE.getResource());
        assertSame(ResourceType.WHEAT, HexType.WHEAT.getResource());
        assertSame(ResourceType.SHEEP, HexType.SHEEP.getResource());
        for (HexType type : HexType.values()) {
            if (type != HexType.DESERT) {
                assertTrue(type.producesResources());
            }
        }
    }

    @Test
    void desertProducesNoResource() {
        assertNull(HexType.DESERT.getResource());
        assertFalse(HexType.DESERT.producesResources());
    }
}
