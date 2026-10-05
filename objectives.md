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
