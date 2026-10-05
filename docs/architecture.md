# Architecture Outline

## Guiding Structure

Keep the rules and state of the game independent from how a player enters commands or sees output. The first user interface is a terminal adapter. A future web or Swing interface should call the same application-level game operations rather than reimplement rules.

Suggested package root: `com.twoguysonekeyboard.catan`.

- `domain`: game state and rule concepts, such as players, resources, board, tiles, pieces, cards, and legal actions.
- `application`: game setup, turn progression, action coordination, and win-condition checks.
- `console`: terminal prompts, parsing, display, and conversion of user input into application requests.
- `setup`: board/game configuration and construction support, if setup responsibilities grow beyond the domain model.

These are design boundaries, not a requirement to create a class for every noun. Keep the first implementation small and let real responsibilities determine class boundaries.

## Pattern Use

### Builder

Use a builder when a complete board or game setup requires several related choices and validation before it is usable. A board builder can collect tiles, number tokens, ports, and player setup, then validate invariants and produce a ready setup. It should not become a second owner of game rules or mutable runtime state.

### Factory

Use factories where callers should request a game element by meaningful type while construction details stay centralized. Candidates include terrain tiles/resources, development cards, and buildable pieces. Prefer one focused factory per family when creation rules differ; avoid a universal factory that knows about every domain type.

### Keep the Roles Distinct

A builder assembles a configured object from multiple inputs. A factory selects and creates one object or a related object family. Neither pattern should replace ordinary constructors for simple value objects.

## Runtime Flow

1. The console gathers player names and setup choices.
2. Setup construction produces a validated initial game state.
3. The application layer advances turns and coordinates requested actions.
4. The domain layer decides whether an action is legal and applies the corresponding state change.
5. The console renders the resulting state and requests the next action.

## Testing Direction

- Test domain rules with small deterministic board/game states.
- Test setup validation separately from random board generation.
- Keep random choices injectable or seedable so tests can be repeatable.
- Test console parsing/rendering separately from game rules where practical.
- Use JaCoCo reports to identify untested code; do not treat a coverage percentage as a substitute for meaningful rule assertions.

## Evolution Notes

Start with the terminal interface and keep its dependencies pointing inward to application/domain abstractions. If a web or Swing interface is later approved, add it as another adapter. Do not choose a web framework or GUI toolkit until the course requirements and team decision are clear.
