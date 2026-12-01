/*
 * PlayerChoices that answers from values the browser sent up front, because a web request
 * cannot pause and ask the player a question halfway through playing a card.
 *
 * UI code in this file: written by Claude Fable 5.1, for UI purposes only.
 */
package catan.written_by_claude.web;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

import catan.Player;
import catan.board.Edge;
import catan.board.HexTile;
import catan.cards.PlayerChoices;
import catan.resources.ResourceType;

public class PresetChoices implements PlayerChoices {
    private final HexTile hex;
    private final Player victim;
    private final Deque<ResourceType> resources;
    private final Deque<Edge> roads;

    public PresetChoices(HexTile hex, Player victim, List<ResourceType> resources, List<Edge> roads) {
        this.hex = hex;
        this.victim = victim;
        this.resources = new ArrayDeque<>(resources);
        this.roads = new ArrayDeque<>(roads);
    }

    @Override
    public HexTile chooseRobberHex() {
        if (hex == null) {
            throw new IllegalArgumentException("Choose a hex to move the robber to");
        }
        return hex;
    }

    @Override
    public Player chooseVictim(HexTile hex) {
        return victim;
    }

    @Override
    public ResourceType chooseResource() {
        if (resources.isEmpty()) {
            throw new IllegalArgumentException("Choose a resource");
        }
        // A single resource answers every request, so Year of Plenty can take two of one kind.
        return resources.size() == 1 ? resources.peek() : resources.poll();
    }

    @Override
    public Edge chooseRoadLocation() {
        if (roads.isEmpty()) {
            throw new IllegalArgumentException("Choose where to place the road");
        }
        return roads.poll();
    }
}
