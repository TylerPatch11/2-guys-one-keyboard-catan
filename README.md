# 2-guys-one-keyboard-catan

# Our Project 

We built a working catan game inspired by the online game https://colonist.io and used our knowlage from this class to create it.

## Build and test

From the project root ->

Powershell : `.\gradlew.bat clean test`


Running the tests also generates the reports:

- Test results: `build/reports/tests/test/index.html`
- JaCoCo coverage: `build/reports/jacoco/test/html/index.html`

Running the game : `.\gradlew.bat runWeb`

# Code Review

## Patterns Used

### 1. Builder Pattern

- GameBuilder : we add player names with a chained addPlayer, then build() checks there are 3 or 4 players and puts together the players, board, bank, and shuffled dev card deck into a Game. Lines 12-31
- Board.Builder : a nested static builder inside Board with a private constructor, you get one from Board.getNewBuilder. It takes a HexTileFactory and lays out the 19 tiles, 54 intersections, and 72 edges. Lines 127-152

### 2. Factory Pattern

- HexTileFactory : createHexTile(type, token) makes the tiles from the HexType enum. The board builder calls it on Board.java line 165
- DevelopmentCardFactory : create(type) makes one card and createShuffledDeck() builds the full 25 card deck using how many copies each type has
- DevelopmentCardType : the effect() method is a small factory method that maps each enum value to its effect object

### 3. Strategy Pattern

- DevelopmentCardEffect is the strategy interface. Knight, Monopoly, RoadBuilding, YearOfPleanty, and VictoryPoint each implement it
- TurnService picks the strategy at runtime and calls it on line 192 so the turn logic never has to switch on the card type

### 4. Iterator Pattern

- GameSetupService uses a ListIterator in the constructor to build the snake placement order. It walks the players forward with hasNext then backwards with hasPrevious so you get 1-2-3-4 then 4-3-2-1

### 5. Dependency Injection

- Dice is an interface, RandomDice is the real one, and TurnService takes a Dice in its constructor. In tests we pass in a fixed die so rolls are repeatable
- PlayerChoices is an interface the dev cards use to ask the player questions, so the rules never touch the console or web input

## Catan Video Walkthrough

[![Catan demo video](https://img.youtube.com/vi/wRZs6EcK70U/maxresdefault.jpg)](https://youtu.be/wRZs6EcK70U)

## UML

[![Architecture diagram of tylerpatch11/2-guys-one-keyboard-catan](https://gitdiagram.com/tylerpatch11/2-guys-one-keyboard-catan/diagram.png)](https://gitdiagram.com/tylerpatch11/2-guys-one-keyboard-catan?utm_source=readme&utm_medium=picture)


## Coverage Screenshot


![87% coverage](images/Coverage-catan.png)

- 133 test all passing

## Rule simplifications

- No trading or ports
- Fixed board layout
- The card stolen by the robber is picked with an unseeded Random, so it is not repeatable in tests

## AI UI Section

Everything in this section was written by Claude (Anthropic's AI coding assistant) and is
kept separate from the game rules so it is clear which code is ours and which is AI-generated.


### Where the AI code lives

All AI-written code is in folders named `written_by_claude`:

- `src/main/java/catan/written_by_claude/` : console UI (`ConsoleController`, `ConsoleRenderer`,
  `ConsoleInputReader`, `ConsolePlayerChoices`, `BoardLookup`, `CatanApplication`)
- `src/main/java/catan/written_by_claude/web/` : browser UI backend (`WebApplication`, `WebServer`,
  `GameSession`, `PresetChoices`, `Json`)
- `src/main/resources/catan/written_by_claude/web/` : browser UI front end (`index.html`, `style.css`, `app.js`)
- `src/test/java/catan/written_by_claude/` : tests for all of the above

Every file in those folders has a header comment naming the model that wrote it.
The few AI-written lines outside those folders carry a trailing citation comment on
each line (`// written by Claude ... for UI purposes`). They are:

- `build.gradle` : the `application` plugin, the `application` block, the `run` task and the `runWeb` task
- `src/main/java/catan/turns/TurnService.java` : the `getVictoryPoints` method

No game rules were written by AI. The UI only calls `GameBuilder`, `GameSetupService`,
`TurnService`, `Game`, `Board` and `Player`, and shows whatever those return or throw.

### Running the browser UI

From the project root:

    Powershell : .\gradlew.bat runWeb

Then open <http://localhost:8080> in a browser. To use a different port:

    .\gradlew.bat runWeb -Pport=9000

Stop it with Ctrl+C. The console version still runs with `.\gradlew.bat run`.
No extra dependencies are needed: the server uses the JDK's built-in `HttpServer`
and the page is plain HTML, CSS and JavaScript.

### What the browser UI does

- Hot-seat play for 3 or 4 players on one screen, styled after online Catan tables.
- Lobby with player names and a victory point slider (3 to 10). The slider also sits
  in the top bar so the target can be changed mid-game, which is handy for a short demo.
- SVG board: hex tiles, number tokens with probability pips (6 and 8 in red), the robber,
  roads, settlements and cities in player colours. Legal spots light up when placing.
- Full turn flow: setup placement in snake order, dice roll with resource report,
  discard dialog on a 7, robber move and steal, build road / settlement / city,
  buy and play development cards (Knight, Monopoly, Year of Plenty, Road Building),
  end turn, winner screen.
- Side panels: player scores with longest road / largest army badges, bank totals,
  collapsible build cost table, and a colour-coded game log.
- Any rule violation thrown by the game code appears as a red message with the original text.

### How it is wired to the Java game

`WebApplication` starts `WebServer` on localhost. `WebServer` serves the three static files
and maps `/api/...` calls onto `GameSession`. `GameSession` holds one `Game` plus a
`GameSetupService` and a `TurnService`, tracks the current phase (lobby, setup settlement,
setup road, roll, discard, robber, actions, finished), refuses calls made in the wrong
phase with a short hint, and turns the whole table into JSON for the page.

Development cards ask the player questions through the `PlayerChoices` interface, which
blocks. A web request cannot pause, so the browser sends the answers up front and
`PresetChoices` hands them back when the card asks.

The victory target is enforced in `GameSession` at the end of the current player's turn,
using `TurnService.getVictoryPoints`. At the default of 10 the result is identical to
`VictoryPointCalculator`.

### API

All calls return the full game state as JSON, or `{"error": "..."}` with status 400.

| Method | Path | Parameters |
|--------|------|------------|
| GET  | `/api/state` | |
| GET  | `/api/victims?hex=N` | players that can be robbed on hex N |
| POST | `/api/game` | `name` (3 or 4 times), `points` (3-10, optional) |
| POST | `/api/target` | `points` (3-10) |
| POST | `/api/reset` | |
| POST | `/api/setup/settlement` | `id` |
| POST | `/api/setup/road` | `from`, `to` |
| POST | `/api/roll` | |
| POST | `/api/discard` | `player`, then `WOOD=n`, `BRICK=n`, ... |
| POST | `/api/robber` | `hex`, `victim` (optional) |
| POST | `/api/build/road` | `from`, `to` |
| POST | `/api/build/settlement` | `id` |
| POST | `/api/build/city` | `id` |
| POST | `/api/buy-card` | |
| POST | `/api/play-card` | `type`, plus `hex`/`victim`, `resource` (1 or 2), or `road=a-b` (2) |
| POST | `/api/end-turn` | |

`id` is an intersection number (0-53), `hex` is a tile index (0-18), roads are two
adjacent intersection ids.

### Tests

`GameSessionTest` plays through setup, rolls, discards, the robber, building, development
cards and the victory target. `WebServerTest` starts a real server on a free port and
checks the static files, parameter parsing and error responses. `ConsoleControllerTest`
scripts the console version. They run with the rest of the suite via `.\gradlew.bat test`.
