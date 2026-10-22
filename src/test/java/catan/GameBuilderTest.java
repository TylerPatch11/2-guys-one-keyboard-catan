package catan;

import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class GameBuilderTest {
    private GameBuilder threePlayers() {
        return new GameBuilder().addPlayer("Alice").addPlayer("Bob").addPlayer("Carol");
    }

    @Test
    void buildsThreePlayersInRegistrationOrderAndCreatesBank() {
        Game game = threePlayers().build();
        assertEquals(List.of("Alice", "Bob", "Carol"),
                game.getPlayers().stream().map(Player::getName).toList());
        assertNotNull(game.getBank());
    }

    @Test
    void acceptsFourPlayersAndTrimsNames() {
        Game game = threePlayers().addPlayer("  Dave  ").build();
        assertEquals(4, game.getPlayers().size());
        assertEquals("Dave", game.getPlayers().get(3).getName());
    }

    @Test
    void rejectsTooFewPlayers() {
        for (int count = 0; count < 3; count++) {
            GameBuilder builder = new GameBuilder();
            for (int i = 0; i < count; i++) {
                builder.addPlayer("Player " + i);
            }
            assertThrows(IllegalStateException.class, builder::build);
        }
    }

    @Test
    void rejectsTooManyPlayers() {
        GameBuilder builder = threePlayers().addPlayer("Dave").addPlayer("Eve");
        assertThrows(IllegalStateException.class, builder::build);
    }

    @Test
    void rejectsNullAndBlankNamesWithoutAddingThem() {
        GameBuilder builder = threePlayers();
        assertThrows(IllegalArgumentException.class, () -> builder.addPlayer(null));
        assertThrows(IllegalArgumentException.class, () -> builder.addPlayer(""));
        assertThrows(IllegalArgumentException.class, () -> builder.addPlayer(" \t\n"));
        assertEquals(3, builder.build().getPlayers().size());
    }

    @Test
    void rejectsDuplicateNamesIgnoringCaseAndSurroundingWhitespace() {
        GameBuilder builder = threePlayers();
        assertThrows(IllegalArgumentException.class, () -> builder.addPlayer("Alice"));
        assertThrows(IllegalArgumentException.class, () -> builder.addPlayer(" alice "));
        assertEquals(3, builder.build().getPlayers().size());
    }

    @Test
    void builtPlayerListCannotBeModifiedOrChangedByBuilder() {
        GameBuilder builder = threePlayers();
        Game game = builder.build();
        assertThrows(UnsupportedOperationException.class, () -> game.getPlayers().clear());
        builder.addPlayer("Dave");
        assertEquals(3, game.getPlayers().size());
        assertEquals(4, builder.build().getPlayers().size());
    }

    @Test
    void repeatedBuildsCreateIndependentPlayersHandsAndBanks() {
        GameBuilder builder = threePlayers();
        Game first = builder.build();
        Game second = builder.build();
        assertNotSame(first.getBank(), second.getBank());
        for (int i = 0; i < first.getPlayers().size(); i++) {
            assertNotSame(first.getPlayers().get(i), second.getPlayers().get(i));
            assertNotSame(first.getPlayers().get(i).getHand(), second.getPlayers().get(i).getHand());
        }
    }
}
