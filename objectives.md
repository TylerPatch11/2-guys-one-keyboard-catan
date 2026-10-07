# Catan Project Objectives

## Project

Create a Java implementation of the classic Catan board game for an object-oriented programming final project. The first playable version will run in the terminal. Keep game rules independent from the terminal interface so a web or Swing interface can be considered later without moving the rules into presentation code.

## Learning Objectives

- Model the game with cohesive classes, encapsulation, and clear responsibilities.
- Use composition and interfaces where they clarify game behavior.
- Apply the Builder pattern to assemble a board or game setup from validated configuration.
- Apply Factory pattern(s) to create typed game elements, such as terrain/resource tiles, development cards, or pieces, without spreading construction decisions throughout the game.
- Separate domain rules, turn orchestration, and user interaction.
- Use automated tests to verify rules and report test coverage with JaCoCo.
- Collaborate through small, reviewable changes and shared documentation.

## Playable-Game Objectives

### Initial Milestone: Project Foundation

- Establish the Gradle Java project and test configuration.
- Agree on the supported rules and divide responsibilities between teammates.
- Define the domain model and public responsibilities before implementation.

### Milestone: Core Game Loop

- Support a complete game with 3-4 players.
- Set up a board with hex terrain, number tokens, ports, and a robber.
- Support player turns, dice rolls, resource production, and the initial placement sequence.
- Support roads, settlements, and cities, including placement costs and legal-placement rules.
- Support resource cards, hand management, and the discard rule when a 7 is rolled.
- Support robber movement and stealing a resource when applicable.
- Support the standard victory-point goal and end the game when a player reaches it.
- Provide clear terminal prompts, input validation, and useful feedback for invalid actions.

### Later Milestone: Expanded Rules

- Add development cards and their play rules.
- Add maritime and player-to-player trading.
- Add longest road and largest army bonuses.
- Improve replayability with randomized setup and support for multiple games.

## Quality Objectives

- Keep rule decisions in the domain/game layer, not in terminal input/output code.
- Validate actions at the boundary where game state changes; invalid actions must not partially mutate the game.
- Cover core rules and edge cases with focused automated tests.
- Generate a JaCoCo coverage report as part of the Gradle test workflow.
- Document any intentional rule simplifications and agree on them as a team.

## Scope Decisions To Confirm

- Whether to implement the complete standard rule set or a smaller class-project subset.
- Whether the board is generated randomly, built from a fixed scenario, or supports both.
- Which rules for trading, development cards, ports, and bonus awards are included in the first playable version.
- Whether a future graphical interface is in scope for this course or only a possible extension.

## Current Status

As of 2026-10-05 the project is scaffolding only.

- Done: Gradle build targeting Java 17, with JUnit 5 and a JaCoCo report that runs after `test`.
- Done: package layout (`domain`, `application`, `console`, `setup`) and the architecture outline in `docs/architecture.md`.
- Not started: all 31 classes and enums under `src/main` are empty stubs, `src/test` has no tests, and there is no `main` method, so nothing runs yet.

## To Do

Sections are listed in the order the work depends on. Write the tests for each item along with it, not at the end.

### 1. Decisions and Project Setup

- [ ] Settle the scope decisions above. They determine how much of sections 3 to 6 gets built.
- [ ] Divide responsibilities between teammates.
- [ ] Commit the Gradle wrapper (`gradlew`). There is none in the repo, so each machine builds with whatever Gradle it has installed.
- [ ] Add the `application` plugin and a main class to `build.gradle`, with standard input connected, so the game starts with `gradlew run`.
- [ ] Add `.metals/` to `.gitignore` and stop tracking it. Its log and database files show up as modified after every editor session.
- [ ] Expand `README.md` with how to build, test, and run the game.

### 2. Domain Model

- [ ] Fill in the enums: `ResourceType` (brick, lumber, wool, grain, ore), `TerrainType` (five producing terrains plus desert, each mapped to its resource), `PieceType`, `PortType`, and `DevelopmentCardType`.
- [ ] `ResourceInventory`: add, remove, and check resources; a count can never go negative.
- [ ] `ResourceBank`: starts with 19 of each resource and pays out production.
- [ ] Decide how the board represents intersections and edges. Settlements and cities sit on intersections and roads sit on edges, but the stubs only have `HexTile`. This is the largest open design question and blocks all placement rules.
- [ ] `HexTile` (terrain and number token), `Port`, and `Robber` (current tile, blocks production there).
- [ ] `Board`: holds the 19 tiles, 54 intersections, and 72 edges, and answers adjacency questions.
- [ ] `GamePiece`, `Road`, `Settlement`, `City`: owner, build cost, and victory-point value.
- [ ] `Player`: name, resource hand, remaining pieces (15 roads, 5 settlements, 4 cities), and development cards.
- [ ] `Game`: players, board, bank, current player, and game phase.

### 3. Setup (Builder and Factory)

- [ ] `HexTileFactory`, `GamePieceFactory`, and `DevelopmentCardFactory`: create each element from its type enum.
- [ ] `BoardBuilder`: assemble the standard board (4 forest, 4 pasture, 4 fields, 3 hills, 3 mountains, 1 desert; 18 number tokens; 9 ports; robber on the desert) and reject an invalid configuration.
- [ ] `GameBuilder`: accept 3 or 4 players, validate names, and produce a ready `Game`.
- [ ] Make dice rolls and any board shuffling take an injectable or seeded random source so tests are repeatable.

### 4. Core Game Loop

- [ ] `GameSetupService`: initial placement in snake order (1-2-3-4, then 4-3-2-1), one settlement and one road per turn, with starting resources from the second settlement.
- [ ] `TurnService`: roll dice, pay production from the bank, let the player build, and end the turn.
- [ ] Rolling a 7: players holding more than 7 cards discard half (rounded down), then the roller moves the robber and steals one card from a player on that tile.
- [ ] Building rules: costs (road = brick + lumber; settlement = brick + lumber + wool + grain; city = 2 grain + 3 ore), the distance rule for settlements, road connectivity, and cities replacing the player's own settlements.
- [ ] Reject an illegal action before any state changes, so a failed build never spends resources or places a piece.
- [ ] `VictoryPointCalculator`: 1 per settlement, 2 per city, plus bonuses later; the game ends when the current player reaches 10.
- [ ] `GameService`: the single entry point the console calls for every player action.

### 5. Console Interface

- [ ] `CatanApplication`: the `main` method that wires everything together.
- [ ] `ConsoleInputReader`: read and parse commands, and re-prompt on bad input.
- [ ] `ConsoleRenderer`: show the board, each player's hand and pieces, dice results, and error messages.
- [ ] `ConsoleController`: the loop that collects player names, runs setup, and plays turns until someone wins.

### 6. Expanded Rules

- [ ] Development cards: a 25-card deck (14 knight, 5 victory point, 2 road building, 2 year of plenty, 2 monopoly), costing wool + grain + ore, with a card not playable on the turn it is bought.
- [ ] Maritime trade (4:1 with the bank, 3:1 and 2:1 through ports) and player-to-player trade.
- [ ] Longest road (5 or more connected roads) and largest army (3 or more knights played), worth 2 points each.
- [ ] Randomized board setup and starting a new game without restarting the program.

### 7. Testing and Wrap-Up

- [ ] Unit tests for every domain rule and its edge cases, using small fixed board states.
- [ ] Separate tests for setup validation and for console parsing.
- [ ] Run `gradlew test` and review the JaCoCo report in `build/reports/jacoco/test/html/index.html` for untested rules.
- [ ] Record any intentional rule simplifications in this file.
