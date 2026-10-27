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

