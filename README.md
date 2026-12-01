# 2-guys-one-keyboard-catan
OOP Final project

# Our Project 

We are creating catan for our final project

## Build and test

From the project root ->

Powershell : .\gradlew.bat clean test


Running the tests also generates the reports:

- Test results: `build/reports/tests/test/index.html`
- JaCoCo coverage: `build/reports/jacoco/test/html/index.html`


## Mid Code Review

### Implemented with tests

- Resoucre Inventory : Add/Remove cards, multi resource costs, and taking a random card from another player

- Resource Bank : 19 of each resource, checks that a player can pay before hading the cards out

- Development Cards : the 25 card dev card deck with 14 knights, 5 vicotry points, 2 of each road building, year of plenty, and monopoly, a factory that builds and shuffles it and the rule that a card cant be turn that it was bought

- Game Builder : Sets up a 3-4 player game with fresh players, hands and bank

- Dice : a Dice interface with RandomDie, passed into TurnService

- Buildings and Scoring : an abstract Building wiht Settlement 1 VP and City 2 VP, and victory points added up  acorss any mix of buildings

38 tests all passing

### yet to implemnt

- Board layout 
- Setup phases
- Turn flow
- Development card effects, longest road and largest army
- no main 

### UML

![https://gitdiagram.com/tylerpatch11/2-guys-one-keyboard-catan ](diagram.png)

### Coverage Screenshot

![71% coverage](Coverage-catan.png)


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
