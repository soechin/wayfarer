# Using chests (`core/storing`)

## ChestRulesTest

What is put into a chest or taken out, why it is not, and what the replies say.

| Test | What it checks |
|---|---|
| `aChestThatOpensAndThatNobodyGuardsIsNotRefused` | With nothing on it and no piglins it may be opened |
| `aLidThatCannotOpenIsRefused` | The reason names what keeps it shut |
| `piglinsThatWouldSeeItAreNamed` | The reason lists the piglins that would get angry |
| `withoutANumberAllOfEachItemGoes` | Without a count, every stack of each item is moved |
| `withANumberJustSoManyGo` | With a count, just so many are moved, also when that is all of them |
| `theWorstIsPutInAndTheBestIsTakenOut` | Of two bows the worse one goes in, and the better one comes out |
| `whatIsNotThereIsNamed` | The reason names every item that the player does not carry or that is not in the chest |
| `whenThereAreTooFewNoneGoes` | With fewer than the count nothing is moved, and the reason says how many there are |
| `whatAChestDoesNotTakeIsNamed` | The reason names the items that may not go in, such as a shulker box into another one |
| `whatFitsIsNotRefused` | Nothing is wrong when there is room for everything |
| `withoutRoomTheReasonSaysHowMuchThereIs` | The reason says how many of each item fit into the chest or the inventory, and leaves out those that fit |
| `anErrorAfterTheMoveSaysWhatWasMoved` | An error that comes before the server has confirmed the move lists what was put in or taken out, and says nothing when nothing was |
| `aLookListsWhatIsInIt` | The reply after a look, with the other half of a large chest, and for an empty one |
| `theReplyTellsWhatWasMovedAndWhatIsCarriedNow` | The reply after putting in and taking out |
| `whatIsOnlyMissingOrTooManyOnOneSideIsNotPutBack` | The server has put back as many as are missing on one side and too many on the other; what the player picks up or a hopper takes does not count |
| `whatWasTakenBeforeThePlayerCouldIsNotTakenOut` | Only as many as the player really got count as taken out |
| `whatAHopperTakesOutOfTheChestWasPutInAllTheSame` | What was put in counts, also when a hopper has taken it out again |
| `anErrorSaysWhatIsPutBackAndWhatIsNot` | The error names what the server has put back and what it has left, or says that it is everything |
