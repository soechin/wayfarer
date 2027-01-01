# Breaking (`core/breaking`)

## BreakRulesTest

Which blocks may be broken, and the reason when one must stay.

| Test | What it checks |
|---|---|
| `blocksWithNothingAroundMayBeBroken` | A block with nothing special around it may be broken |
| `blocksWithoutWhichThePlayerWouldFallWithOthersStay` | A block stays when gravel or the like would fall with the player without it; the reason names it |
| `blocksWithoutWhichThePlayerWouldFallBadlyStay` | So does one without which the player would fall badly; the reason says how |
| `blocksThatHoldBackAFluidStay` | So does a block with water or lava in or beside it; the reason says which |
| `blocksThatKeepSomethingFromFallingOnThePlayerStay` | So does a block that keeps something from falling on the player; the reason names it |
| `whoIsBuriedMayDigAlthoughMoreFalls` | Except when the player is stuck in the block: then it may be broken although more falls |
| `theFirstRuleThatAppliesIsTheReason` | When several rules apply, the reason is the first, in the order above |
| `theHintIsAnotherPlaceToStandWhereThatHelps` | The hint for a bad fall is goto to the place below, then make_path, or a place beside the block, for something that falls on the player a place that is not below it, and for water or lava the usual one |

## ToolChoiceTest

Which of the items the player carries to break a block with.

| Test | What it checks |
|---|---|
| `theFastestIsTaken` | Of tools of one kind, the fastest |
| `theWrongToolIsNotTakenHoweverFast` | A tool that is not good enough for the block is not taken when there is one that is, and does not keep a slower one from being used |
| `theWrongToolIsTakenWhenThereIsNoRightOne` | Without one that is good enough, it is taken after all |
| `aToolThatIsNoFasterThanTheHandIsSpared` | A tool is not used when something that does not wear out is as fast |
| `anOrdinaryToolIsTakenAlthoughAPreciousOneIsFaster` | Ordinary tools before precious ones |
| `silkTouchAndNearlyBrokenToolsAreTakenOnlyWhenNotEvenTheHandWillDo` | The hand before silk touch, and that before a good tool that is about to break |
| `aWeaponIsTakenOnlyWhenNotEvenTheHandWillDo` | The hand before a weapon, an ordinary one before a precious one, and both before silk touch |
| `aBetterToolIsTakenWhenTheOthersWouldTakeTooLong` | A tool that would be over the time limit comes after all others |
| `ofEqualSlotsTheOneInHandIsKept` | Of equal slots, the one in hand |
| `ofEqualSlotsNotInHandTheFirstIsTaken` | Otherwise the first; one that cannot break the block does not count |
| `ofThoseThatTheAiHasChosenThePlainestIsTaken` | When the AI has chosen, the tool whose turn it is goes before a faster one, and one that cannot break the block is still not taken |
| `ofThoseThatTheAiHasChosenAPlainOneIsSparedAsWell` | But a good tool that is about to break is spared before that |
| `noSlotWillDo` | -1 when no slot will do |
| `aToolIsSparedForItsMaterialAndForSilkTouch` | Silk touch counts more than a precious material; other enchantments do not count |
| `whatLosesMoreThanOneUseForABlockIsAWeapon` | Two uses for a block make it a weapon, precious or not; silk touch counts more |
| `aToolIsSparedMostOfAllWhenItIsToBeRepaired` | Few uses left of a good tool count more than silk touch and its material |
| `theBlockDropsSomethingOnlyWithTheRightTool` | Whether the block drops anything depends on whether a tool that is good enough is carried |
| `aGoodToolThatIsAboutToBreakIsToldOnlyWhenNothingElseWillDo` | That only a tool is left that is worth a repair is told when there is no other that is good enough |

## ToolWishTest

Which tool the AI has chosen, by its kind, its enchantments or both.

| Test | What it checks |
|---|---|
| `leftOutItIsAnyTool` | Without a kind and an enchantment, every item fits |
| `theKindHasToBeTheSame` | With a kind, only that one fits, whether the id has `minecraft:` in front or not |
| `theEnchantmentAloneWillDo` | With an enchantment alone, a tool of any kind that has it fits |
| `bothHaveToFit` | With both, a tool has to have both |
| `ofThoseThatItIsForThePlainestGoesFirst` | For the blocks that it is for, the tool with the fewest enchantments goes first; without a wish, none does |
| `whatIsInTheWayIsDugWithAPlainOneAndNotWithAnEnchantedOne` | For other blocks every tool may be taken, a chosen one before the others when it is plain, and after them when it is enchanted |
| `itIsToldAsItWasAskedFor` | How the errors name it, such as `tool with silk_touch` |

## ToolRulesTest

What the errors say when the tool that the AI has chosen will not do, and what the reply says when a block was broken without one that is good enough.

| Test | What it checks |
|---|---|
| `whatIsNoToolIsRefused` | A stick is no tool |
| `forAToolThatIsNotCarriedThoseAreNamedThatAre` | For a tool that is not carried, the tools that are carried are listed with uses and enchantments |
| `whoCarriesNoToolAtAllIsToldSo` | Without any tool, that is what it says |
| `aToolThatGetsNothingOutOfTheBlockIsRefusedWithTheOneItTakes` | For a tool that is not good enough, the simplest one that is is named, if one is known |
| `whatABlockThatIsGoneWouldHaveTakenIsTold` | For a block that is gone and dropped nothing, the simplest tool that is good enough is named, if one is known |
| `aToolThatBreaksNothingIsRefused` | A tool that cannot break the block is refused |

## BreakProgressTest

What to do in each tick while breaking a block, from what the last tick brought.

| Test | What it checks |
|---|---|
| `aBlockTakesAsManyTicksAsItsPartsRoundedUp` | How many ticks a block takes, from how much of it breaks in one |
| `blocksThatTakeLongerThanTheLimitAreTooSlow` | A block over the time limit is not started on |
| `aBlockIsBrokenOnceTheServerConfirmsIt` | Hit it until it is gone, then wait for the server; broken only once the server has answered |
| `laterChangesDoNotDelayTheConfirmation` | Only the change that broke the block has to be answered, not later ones |
| `hitsThatKeepMissingEndIt` | Hits that miss the block for too long end it |
| `oneHitStartsTheWaitForMissesAgain` | One hit starts that wait from the beginning |
| `remembersThatThePlayerHadToLeaveOff` | It remembers that the player had to stop hitting for a moment |
| `toLeaveOffAfterTheLastHitChangesNothing` | After the last hit that does not matter any more |
| `hittingForTooLongEndsIt` | It ends when the block is not broken within the time limit |
| `aServerThatDoesNotAnswerEndsIt` | It ends when the server does not answer |
| `aBlockTheServerBreaksLaterIsBroken` | A block that comes back and then goes away is broken |
| `aBlockTheServerPutsBackForGoodIsNotBroken` | A block that comes back and stays is not |
| `aServerMayPutTheBlockBackBeforeTheNextTick` | A block that is back before the next tick is waited for in the same way, not hit again |
| `anEarlyEndTellsOfALastHitWithoutAnAnswer` | When something ends the action early, the reply tells of a last hit that the server has not answered yet |
| `theLongestCourseEndsWithinTheMostTicks` | The slowest possible course ends exactly at the most ticks it says it can take |

## DropsTest

What an action made drop, from the items around it before and after.

| Test | What it checks |
|---|---|
| `aNewItemIsADrop` | A new item gets a line with the place where it is now |
| `whatLayThereBeforeIsNoDrop` | Items that were there before count neither in the amount nor in the places |
| `countsADropThatWentIntoAnItemLyingThereBefore` | Of an older item that has grown, only what came on top counts |
| `whatIsPickedUpIsNotListed` | What the player has picked up is not among what still lies there |
| `namesEveryPlaceOfAKindOnce` | Several items of a kind share a line, with each block named once |
| `aLineOfItsOwnTellsKindNumberAndPlaces` | The line that `mine` and others use has the kind, the number and the places |
| `thoseWithDifferentReasonsAreInDifferentLines` | Items of a kind that stayed for different reasons have a line for each reason |
| `whatHasBurntIsToldApartFromWhatWasPickedUp` | What was in lava or fire when it was last seen gets a line of its own with the reason, once the inventory could have told that the player has it |
| `whatIsGoneMayBeInTheInventoryALittleLater` | After an item is gone, it waits a few ticks for the inventory to tell that the player has it |
| `whatThePlayerCatchesOverLavaHasNotBurnt` | What is gone over lava but has come into the inventory was picked up; only the rest has burnt |
| `whatIsAboutToBurnButStillThereHasNotBurnt` | It has a place as long as it is there |

## AftermathTest

How long to wait for what comes off or down after a block is gone.

| Test | What it checks |
|---|---|
| `itIsOverWhenNothingHasComeForAWhile` | It waits a few ticks for something that comes late |
| `waitsWhileThereIsMoreToCome` | It is not over while something else still comes off, and then waits for a late item again |
| `waitsUntilThePlayerHasLanded` | It is not over while the player still falls |
| `doesNotWaitLongerForWhatNeverEnds` | But not longer than the time limit |
