# Smelting (`core/smelting`)

## BurnTimesTest

How long a fuel burns, from the name of its time in vanilla.

| Test | What it checks |
|---|---|
| `aTimeIsFoundByItsName` | Coal burns for 8 items |
| `aFasterFurnaceBurnsAFuelInHalfTheTimeRoundedDown` | In a blast furnace and a smoker it is half the time, rounded down |
| `aTimeOfADataPackIsNotKnown` | Another name has no time |

## FurnaceKindTest

What a furnace, a blast furnace and a smoker have to themselves.

| Test | What it checks |
|---|---|
| `aKindIsFoundByItsBlock` | Each of the three has its block id, and other blocks are no furnace |
| `anItemTakesTenSecondsInAFurnaceAndFiveInTheOthers` | How long each item takes |
| `whatAKindTakesIsNotRefused` | An item that the kind takes is no error |
| `whatOnlyAnotherKindTakesIsRefusedWithThatKind` | Food in a blast furnace is refused, and the reason names every kind that does take it |
| `whatNoKindTakesIsRefusedAsWell` | For an item that cannot be smelted at all, no kind is named |

## FurnaceTest

What a reply tells about a furnace, and how long it still burns.

| Test | What it checks |
|---|---|
| `theTimeLeftIsWithoutWhatIsSmeltedAlready` | The time left is for what is still to be done |
| `theTimeLeftIsOnlyForWhatThereIsFuelFor` | With too little fuel, the time left is for the items that have some; without any it is 0 |
| `withTooLittleFuelItSaysForHowMany` | With too little fuel it says for how many there is some |
| `whatIsSmeltedAlreadyNeedsNoFuelAnyMore` | A half smelted item needs fuel for the other half only, and the last tick of a fuel does not count |
| `fuelThatIsGoneWithoutAFireIsAboutToBurn` | Fuel that is gone while no new fire is there is about to burn, also when it leaves something, such as a bucket |
| `aFurnaceThatBurnsOrHasAllItsFuelIsNotAboutTo` | Not when the new fire is there, or when no fuel is gone |
| `anEmptyFurnaceSmeltsNothing` | Without anything to smelt it says `none`, also when it burns |
| `whatIsDoneAndStillInItIsTold` | What got done and is still in it is told, with or without more to smelt |
| `aFasterFurnaceTakesHalfTheTime` | In a smoker, the work, the items that have fuel and the time left go by half the time |

## OrderTest

What to put into a furnace, or why nothing is.

| Test | What it checks |
|---|---|
| `takesJustEnoughFuel` | One coal is for 8 items, two for 9 |
| `whatTheFurnaceHasIsCountedIn` | Fuel is added for what is in the furnace and what comes in, less the fuel it has |
| `aFurnaceThatBurnsForNothingBurnsOnUntilItIsFilled` | Of a fire with nothing to smelt, a second is not counted on |
| `aLastItemThatIsNearlyDoneLeavesTheFurnaceBurningForNothing` | The same when the last item is nearly done, but not when only fuel is added |
| `anotherFuelIsTakenOutOnlyWhenMoreIsNeeded` | Another fuel in the furnace is burned if it is enough, and else taken out and not counted |
| `whatDoesNotBurnIsAlwaysTakenOut` | An empty bucket in the place of the fuel is taken out, whatever else is asked for |
| `fuelAloneIsForWhatIsInTheFurnace` | With only a fuel, just enough is added for what is in there, and none to an empty furnace |
| `takingOutNeedsNoFuel` | With only a position, a furnace without fuel is no error |
| `withoutFuelNothingIsPutIn` | Without a fuel, the error says for how many there is some, and lists those the player carries |
| `withTooLittleFuelTheChoicesAreNamed` | With too little, it says how many are needed, and for how many items each fuel is enough in one stack |
| `whatIsSmeltedCannotBurnAsWell` | Logs that are smelted are not counted as fuel |
| `fuelThatDoesNotFitIsRefused` | More fuel than one slot holds is refused |
| `aFurnaceWithSomethingElseIsLeftAlone` | Something else in the furnace is not touched; the reason says what it is, and whether it lacks fuel |
| `whatDoesNotFitIsNotPutIn` | More items than there is room for next to the same ones are refused; the hint says how many fit, if any do |
| `anEmptyFurnaceTakesNoMoreThanAStack` | Two items that do not stack are refused also by an empty furnace |
| `whatThePlayerDoesNotCarryIsRefusedAtOnce` | Too few items are refused before the furnace is opened |
| `whatDoesNotBurnIsNoFuel` | A fuel that does not burn is refused before the furnace is opened |
| `anErrorTellsWhatWasMoved` | What came out and what went in are named, each only when there was something |
| `aFasterFurnaceTakesAsManyOfAFuelThatBurnsHalfAsLong` | In a blast furnace one coal is for 8 items, too, and the errors count the same way |
| `theKindOfFurnaceIsNamed` | The reasons say `smoker` for a smoker |

## FurnaceNewsTest

When the AI hears that a furnace is done or has stopped.

| Test | What it checks |
|---|---|
| `whenEverythingIsSmeltedThatIsToldOnce` | Done after the time that all items take, told once, also when more time passes |
| `whatWasDoneAlreadyCountsAsWell` | The number includes what was done before |
| `aFurnaceThatGoesOutTooEarlyHasStopped` | Out for more than a second, it has stopped; made and left are those of when it went out |
| `aFurnaceCanBeOutForAMoment` | Out for a moment at the start or at the end is no stop |
| `whenTheFuelIsUsedUpItHasStopped` | With fuel for some only, it has stopped after those |
| `aFurnaceThatIsGoneHasStopped` | A furnace that is gone for more than a second has stopped |
| `aFurnaceThatIsGoneWhenItWouldBeDoneHasStoppedToo` | The same when the time would be up meanwhile: it does not count as done |
| `aFurnaceThatTheServerPutsBackIsNotGone` | One that is back before that has not |
| `farAwayItStandsStill` | The time that the player is far away does not count |
| `aFurnaceThatIsOutWhenThePlayerComesBackIsDone` | It can have gone on for another player, so it counts as done |
| `aFurnaceThatIsGoneWhenThePlayerComesBackHasStopped` | One that is gone does not count as done |
| `usingTheFurnaceAgainReplacesWhatThereWasToTell` | Using it again drops the event, or the reckoning before it, and begins anew |
| `whatTheAiDidNotTakeOutStaysToBeTold` | After an error the event is still told |
| `aFurnaceThatWasBusyIsFollowedToo` | After an error, one that burns is followed |
| `eachFurnaceHasItsOwnNews` | Several furnaces each have their event |
| `aFurnaceThatDoesNotBurnIsNoNews` | Without fuel, or without anything to smelt, there is no event |
| `anotherWorldBeginsWithoutNews` | Leaving the world drops the events and the furnaces |
| `aFasterFurnaceIsDoneInHalfTheTime` | A blast furnace is done after half the time |
| `aFasterFurnaceThatGoesOutHasMadeTwiceAsMany` | Out too early, it has made as many as it can in half the time each |
