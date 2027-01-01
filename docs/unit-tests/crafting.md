# Crafting (`core/crafting`)

## RecipeTest

Which recipe is taken for an item, and what the AI is told when there is not enough for any.

| Test | What it checks |
|---|---|
| `aCraftThatMakesSeveralIsDoneAsOftenAsItTakes` | How many crafts it takes, rounded up |
| `aRecipeWithoutACraftingTableComesFirst` | Of two recipes with enough for them, the one without a crafting table is taken |
| `aRecipeWithTooLittleForAllCraftsIsNotTaken` | What the player carries has to be enough for all crafts, not only the first |
| `thereIsNoRecipeToTakeWithoutEnough` | None is taken when there is not enough for any |
| `whatIsMissingIsCountedForAllCrafts` | Each ingredient is named with how many all crafts need, and how many the player carries |
| `whatEachCraftGivesBackIsCountedOnce` | What one craft makes for the next one, such as a smithing template to copy, is needed only once |
| `onlyWhatMakesMoreOfTheSameItemCopiesIt` | A recipe copies an item only if it uses it up and makes more of it |
| `whatIsDyedAlreadyMakesNothing` | A bundle is not to be dyed red while the player carries a red one |
| `whatTheFirstCraftHasDyedMakesNothingInTheNext` | Nor are two at once |
| `anotherRecipeAlwaysMakesSomething` | Neither holds for a recipe that copies the item or does not use it up |
| `everyRecipeIsNamedWhenNoneHasEnough` | An item with several recipes lists all of them |
| `anIngredientOfAFewItemsNamesThemAll` | Up to three items are all named |
| `anIngredientOfManyItemsIsNamedByItsTag` | More are named by their tag, with one of them |
| `anIngredientOfManyItemsWithoutATagNamesOne` | Without a tag, by one of them and how many others there are |

## CraftProgressTest

What to do in each tick while crafting, from what the last tick brought.

| Test | What it checks |
|---|---|
| `everyCraftIsLaidOutAndTakenOnce` | Lay out the recipe, take what it makes and wait for the server; then the next craft, until all are made |
| `withoutRoomForOneAsManyAsPossibleAreLaidOutAndTakenAtOnce` | Without room for what one craft makes, as many as possible are laid out, and those that have room are taken at once; the next craft is laid out alone again |
| `withoutRoomForAnyOfThemItEnds` | It ends when there is no room even then |
| `whereNoSecondOneComesThereAreNoMaterialsForIt` | It also ends when the server lays out no second craft within a second |
| `aCraftingTableIsOpenedFirst` | With a crafting table, click on it and wait until it is open before the first craft |
| `aGridThatCannotBeUsedEndsIt` | It ends when a screen or something else is in the way for too long in all, also between two crafts |
| `aScreenOfThePlayerHoldsUpOnlyTheNextCraft` | When the player opens a screen, the craft that has begun is finished, and the next one waits, also for a chest |
| `aClosedCraftingTableEndsIt` | It ends when the crafting table closes too early |
| `aCraftingTableThatClosesBeforeTheRecipeIsLaidOutEndsIt` | The same before the recipe is laid out |
| `anotherContainerEndsTheCraftThatHasBegun` | Without a crafting table, it ends when the player opens a chest during a craft |
| `whatWasTakenBeforeTheCraftingTableClosedCounts` | What the player has taken out by then is made |
| `whatIsNotThereWhenTheCraftingTableClosesDoesNotCount` | It is not when the player does not carry it |
| `whatIsStillPutAwayIsWaitedFor` | It waits until nothing lies in the grid or on the mouse, also when the player has what was made |
| `whatHasNoRoomAnyMoreIsMadeAndEndsIt` | When there is no room for a part of it, it counts as made, and no other craft follows |
| `whatHasNoRoomAnyMoreIsToldAlsoWhenTheCraftingTableCloses` | The same when the crafting table closes in that moment |
| `whatTheServerHasNotToldMayBeMade` | What the server was asked for and has not told of is not made, but may be |
| `whatTheServerTakesBackIsNotMade` | What is still missing a while after the server has answered is not made |
| `anAnswerToSomethingElseIsWaitedOut` | When the server changes something else first, such as an item picked up, it waits on |
| `aServerThatDoesNotAnswerEndsIt` | It ends when the server does not answer, and waits longer for every craft |
| `aCraftingTableThatDoesNotOpenEndsIt` | The same when the crafting table was clicked on and stays closed |
| `theLongestCourseEndsWithinTheMostTicks` | The slowest possible course ends exactly at the most ticks it says it can take |
