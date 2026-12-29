# Brewing (`core/brewing`)

## BrewsTest

The table of what a brewing stand makes. A game test compares it with the recipes of the game.

| Test | What it checks |
|---|---|
| `anIngredientChangesThePotionAndNotTheBottle` | Nether wart and magma cream do the same to a potion, a splash potion and a lingering potion, which each stay what they are |
| `gunpowderAndDragonBreathChangeTheBottleAndNotThePotion` | Gunpowder makes a splash potion of the same kind, dragon breath a lingering one |
| `whatAnIngredientDoesNotChangeStaysAsItIs` | Any other bottle stays as it is, and with dirt every one does |
| `eachBottleBecomesOnlyOneThingWithAnIngredient` | No bottle is in the table twice with the same ingredient |
| `aBottleIsMeantByItsNameOrWithoutThePotion` | `potion[water]` is meant by that name and by `potion`, not by another potion or another bottle |

## StandTest

What the reply says about a brewing stand.

| Test | What it checks |
|---|---|
| `whatBrewsIsToldWithWhatItBecomes` | The bottles, the ingredient, what they become and the fuel |
| `bottlesThatTheIngredientDoesNotChangeStayAsTheyAre` | Among different bottles, only those that change become something else |
| `whenNothingBrewsItSaysSo` | An empty one says `brewing=none` |
| `whatIsStillInItIsTold` | Without brewing, the bottles and the ingredient that lie in it are listed |
| `theBlazePowderThatLiesThereCountsAsFuel` | Each blaze powder that lies there is 20 brews more |
| `whatWasJustPutInCountsAsBrewing` | Before the server says that it brews, it is told as if it did |
| `eachNameIsCounted` | Each name comes once, with how many there are |

## OrderTest

What to put into a brewing stand, or why nothing is.

| Test | What it checks |
|---|---|
| `takingOutIsAlwaysPossibleAndPutsNothingIn` | Without an ingredient nothing is refused and nothing goes in, also while it brews |
| `whatIsNoIngredientIsRefused` | Dirt is refused before the brewing stand is opened |
| `anIngredientThatDoesNotChangeTheBottlesSaysWhichItDoes` | The error lists the bottles that it does change, of the kind of bottle that was asked for if there are any |
| `whatMakesAnotherBottleSaysOfWhichKind` | For gunpowder and dragon breath it says any brewed potion or splash potion instead of listing all |
| `upToThreeBottlesGoIn` | Two of two, and three of four |
| `blazePowderIsAddedOnlyWithoutFuel` | One blaze powder goes in when there is no fuel; without any, the error says how to get it |
| `theBlazePowderThatBurnsIsTold` | The blaze powder that goes in as fuel is named, also in an error, and apart from the one to brew with |
| `theBlazePowderToBrewWithDoesNotBurn` | To brew with blaze powder without fuel takes two |
| `aBrewingStandThatBrewsIsNotDisturbed` | While it brews, nothing is put in; the reason says what it makes |
| `bottlesThatThePlayerDoesNotCarryAreNamedWithThoseTheyDo` | The error lists the potions that the player does carry, if any |
| `whatIsStillInTheBrewingStandIsNotSaidToBeCarried` | The errors about bottles tell what the player carries apart from what is still in the brewing stand |
| `whatComesOutCanGoInAgain` | Bottles from the brewing stand count together with those that the player carries |
| `withoutThePotionTheOneKindThatTheIngredientChangesIsMeant` | `potion` picks the only kind that the ingredient changes, and is refused when there is none |
| `ofSeveralKindsTheAiMustNameOne` | With two such kinds the error names them |
| `withoutTheIngredientNothingIsPutIn` | Bottles alone are refused |
| `anErrorTellsWhatWasMoved` | What came out and what went in are named, each only when there was something |

## BrewNewsTest

When the AI hears that a brewing stand is done or has stopped.

| Test | What it checks |
|---|---|
| `whenThePlayerHearsItThatIsToldOnce` | Done when the player hears it, also a moment late, and told once |
| `aBrewingStandThatIsNotHeardInTimeHasStopped` | Not heard for 5 seconds after its time, something was taken out |
| `whereItIsNotHeardItIsReckoned` | Too far away to be heard, it is done after its time |
| `whenThePlayerMayHaveMissedItItIsReckonedToo` | The same once the player has been that far away |
| `farAwayItStandsStill` | The time that the player is too far away for it to go on does not count |
| `aBrewingStandThatIsGoneHasStopped` | One that is gone for more than a second has stopped |
| `oneThatTheServerPutsBackIsNotGone` | One that is back before that has not |
| `usingItAgainReplacesWhatThereWasToTell` | Using it again drops the event, or the reckoning before it, and begins anew; an empty one is not followed |
| `whatTheAiWasNotToldStaysToBeTold` | After an error the event is still told |
| `aBrewingStandThatWasBusyIsFollowedToo` | After an error, one that brews is followed |
| `eachBrewingStandHasItsOwnNews` | Several brewing stands each have their event |
| `anotherWorldBeginsWithoutNews` | Leaving the world drops the events and the brewing stands |
