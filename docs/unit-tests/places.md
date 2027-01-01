# Used places (`core/places`)

## UsedPlacesTest

Which places the player has used, and how the AI is told of them.

| Test | What it checks |
|---|---|
| `withoutAnyThereIsOnlyTheFirstLine` | The reply without any place |
| `eachPlaceSaysWhatThereIsToSayOfIt` | The line of a chest, a station, a bed, a portal and an empty large chest |
| `afterThoseNearbyComesAnEnderChestThatIsGoneAndThenWhatWasUsedLastElsewhere` | The order of the lines, and the dimension in those of another one |
| `theSameItemInSeveralSlotsIsCountedTogether` | Also when the tools among them are worn differently |
| `forItemsOnlyTheChestsWithThemAreToldAndOnlyThese` | Other chests and other items are left out, and what is nowhere is named |
| `forKindsOnlyThesePlacesAreTold` | Other places are left out, and a kind that was not used is named |
| `chestStandsForEverythingThatKeepsThings` | A barrel is told for `chest`; for `trapped_chest` it is not, and neither is a chest |
| `aKindIsAnIdOrHowItEnds` | Only at a `_`, and not the other way around |
| `whatIsSeenLaterTakesThePlaceOfWhatWasThereBefore` | What was in the chest before is no longer told |
| `bothHalvesOfALargeChestAreOnePlace` | When a small one becomes large, when the other half is opened, and when one is gone |
| `theSamePositionInAnotherDimensionIsAnotherPlace` | One does not replace the other, and neither does it take it away |
| `ofAllEnderChestsOnlyTheLastOneIsTold` | Also in another dimension; when it is gone, the next one takes its place |
| `whatIsInTheEnderChestIsStillKnownWhenAnotherChestStandsThere` | The other chest does not replace it |
| `onlyTheLastBedIsTheSpawn` | The one before it is still told; a station changes nothing |
| `whenTheSpawnIsLostTheBedIsStillKnown` | Without `spawn` |
| `comingOutOfAPortalKeepsWhereItLeads` | Going through it again replaces that, and so does another block in its place |
| `ofTooManyTheOneUsedTheLongestAgoIsForgotten` | The 501st place replaces the oldest |
| `aReplyThatWouldBeTooLongTellsTheNearestAndHowManyAreLeftOut` | With the hint how to be told of fewer |
| `aClockThatWasSetBackGivesNoTimeToCome` | `ago` is never below zero |
