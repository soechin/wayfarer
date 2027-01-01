# Repairing (`core/repairing`)

## AnvilRulesTest

What goes into an anvil, why nothing does, why the player does not take what comes out, and what the replies say.

| Test | What it checks |
|---|---|
| `anOrderNeedsSomethingToDo` | Neither something to use up nor a name is refused; one of them is enough |
| `aCountBelowOneIsRefused` | 0 is refused, and 1 is not |
| `onlyABookIsChosenByAnEnchantment` | An enchantment is refused without an enchanted book |
| `aNameThatTheGameDoesNotAllowIsRefused` | A name with a character that the game leaves out, and one with a character too many, are refused |
| `whatIsNotInTheInventoryIsRefused` | The hint tells what to do with something that is worn |
| `theMostEnchantedAndThenTheMostWornIsRepairedOutOfTheLargestStack` | A new sword with more enchantments is left alone, and so are renamed ingots |
| `whatIsNotMeantStaysInTheInventory` | A pickaxe that is worn more is not repaired, dirt is not used up, and dirt is not named |
| `noMoreIsUsedThanItTakesOrIsThereOrIsAllowed` | As many ingots as quarters are missing, but no more than the stack or `count` has |
| `whatIsChangedGoesInFirst` | The sword goes in before the ingots, and a name tag alone |
| `somethingThatLastsLessThanFourUsesIsRepairedOneByOne` | Such a thing gets one use for each ingot |
| `whatIsNotWornIsNotRepaired` | A sword with all its uses is refused |
| `whatDoesNotFitIsRefused` | Dirt for a sword is refused, and so are two of something that does not wear out |
| `whatIsNotCarriedCannotBeUsedUp` | The reason names the ingots, the second sword or the enchantment that is missing; those with a name do not count |
| `theBetterOfTwoIsKeptAndThePlainestIsUsedUp` | Of three swords the enchanted one is kept, and the most worn plain one goes; different enchantments need no choice |
| `theOneWithANameIsKept` | A renamed sword is kept even if the other one is better, and two renamed ones are not joined |
| `theOnlyKindOfBookIsUsed` | Two equal books need no choice, and a renamed one does not count |
| `ofSeveralKindsOfBooksTheAiHasToSayWhich` | The reason lists the books, and the hint names the first as an example; with the enchantment, also with `minecraft:` in front, the right one goes in |
| `ofBooksWithTheEnchantmentThePlainestIsUsed` | Of three books with the enchantment the one that holds nothing else goes in |
| `ofBooksThatAreAsPlainTheAiHasToSayWhich` | Two levels of one enchantment are refused and listed; with the level the right one goes in, and a level that no book has is refused |
| `aBookCanBeNamedByAllThatItHolds` | When no single enchantment tells the books apart, several with commas in between do |
| `ofTwoBooksBothHaveTheEnchantment` | When two books are joined, the enchantment chooses both |
| `whatHasNoNameYetIsNamedFirst` | One without a name goes first, and then one with another name; the number of those with the name is told |
| `whatHasTheNameAlreadyIsRefused` | It is refused when all of them have the name |
| `theNameThatItHasStaysWithoutAnotherOne` | The game is told the new name, or else the one that the item has, or an empty one for none |
| `whatIsTooExpensiveIsRefusedWithItsCost` | The reason says how many levels it would cost, and the hint how to go on with another item of the kind |
| `aNameThatChangesNothingIsRefused` | The name that the item has by itself is refused, and another one is not |
| `onlyMoreUsesOrOtherEnchantmentsAreAChange` | A book that does not fit is refused, also when the item gets a name, and so is a second sword for a new one; an enchantment or more uses are a change |
| `twoBooksMakeABetterOneOrNothing` | The same for two books, which do not wear out |
| `aLevelThatIsTooLowIsRefused` | Exactly the level it costs is enough, and one less is refused; not in creative mode. The hint names `count` only when several are used up |
| `theOfferTellsWhatComesOutAndWhatItTakes` | The reply without `apply`, for a repair and for a name |
| `theReplyTellsWhatWasDoneAndHowTheAnvilIs` | The reply after it, with an anvil that is as before, worse, or broken |
| `whatComesOutNeedsRoom` | The reason when there is no room |
| `anErrorAfterTakingItSaysWhatIsKnown` | The reason says that it may be done and with which number it is not, or once it is confirmed, what came out |

## GrindstoneRulesTest

What goes into a grindstone, why nothing does, why the player does not take what comes out, and what the replies say.

| Test | What it checks |
|---|---|
| `whatIsNotInTheInventoryIsRefused` | The hint tells what to do with something that is worn |
| `theOneThatIsMissedLeastLosesItsEnchantments` | Of several enchanted swords the one with the fewest enchantments and the most wear goes in; a plain, a renamed and a cursed one and another tool stay |
| `betweenEqualOnesTheLowerLevelsAreMissedLess` | Of three that differ in nothing else, the one whose enchantment has the lowest level goes in |
| `oneWithANameLosesThemOnlyWhenThereIsNoOther` | A renamed sword goes in when only that has enchantments |
| `withoutEnchantmentsThereIsNothingToTakeOff` | The reason says whether there are no enchantments or only curses |
| `theTwoMostWornPlainOnesAreJoined` | The better one of the two is kept; an enchanted and a renamed one and another tool stay |
| `joiningNeedsTwoPlainOnes` | An enchanted and a renamed one do not count, and the hint names the anvil, which keeps the enchantments |
| `whatDoesNotWearOutIsNotJoined` | Two stacks of dirt are refused |
| `joiningHasToGiveMoreUsesThanTheBetterOneHas` | One more use is enough; as many as before, or nothing at all, is refused |
| `anEnchantmentHasToBeGone` | It is refused when all of them stay, or when nothing comes out |
| `theReplyListsWhatIsTakenOffAndWhatStays` | The reply without and with `apply`, for a sword that keeps a curse |
| `theExperienceIsAtLeastHalfOfWhatTheyAreWorth` | The least and the most experience, rounded as in vanilla, and a single number when they are the same |
| `theReplyTellsWhatBecomesOfTwo` | The reply without and with `apply`, for two swords |

## MendingTest

When the player holds something damaged in the off hand so that experience repairs it, and what.

| Test | What it checks |
|---|---|
| `nothingComesWithoutExperience` | Without an orb near, and when the player does nothing that gives experience, none comes |
| `itWaitsAMomentForMore` | It still counts for a second after the last orb, and not longer |
| `whatThePlayerDoesCanBringItUnseen` | While the player does something that gives experience, it counts without an orb, however long that takes |
| `whatDoesNotGetToThePlayerCountsNoMore` | An orb that stays near for 5 seconds counts no more, but a new one beside it does |
| `whatComesBackCountsAgain` | One that was away in between counts anew |
| `theOneThatHasLostTheLargestPartComesFirst` | A sword that has lost most of its few uses goes before a pickaxe that has lost more uses but has many left; of two that are the same the first one goes |
| `anotherSlotHasToBeFreeForTheWayBack` | With an empty off hand two slots have to be free, before and while the thing is there |

## SmithRulesTest

What goes into a smithing table, why nothing does, why the player does not take what comes out, and what the replies say.

| Test | What it checks |
|---|---|
| `whatTheTableDoesNotTakeIsNamed` | The reason names the item, the template and the material that do not fit their place, and the hint what goes together |
| `whatIsNotInTheInventoryIsRefused` | The hint tells what to do with something that is worn |
| `whatIsNotCarriedCannotBeUsedUp` | The reason names the template, the material or both; those with a name do not count |
| `oneOfEachGoesInOutOfTheSmallestStacks` | The item goes in first, then the material and the template; renamed ones stay, and the number of templates is told |
| `whatIsInTheFirstSlotIsUsedUpToo` | The template and the material also count in the first slot |
| `theBestOneIsChanged` | Of several the most enchanted one is changed, and then the least worn; another trim does not matter |
| `oneThatHasTheTrimAlreadyIsChangedLast` | A better one that has this trim already comes after a plain one |
| `whatChangesNothingIsRefused` | It is refused when nothing comes out, or the same as before; the reason says when the trim is there already |
| `theReplyTellsWhatBecomesOfTheTrim` | The reply without and with `apply` for armor with another trim, and the reason after it is confirmed |
| `theReplyTellsWhatBecomesOfDiamondGear` | The reply without and with `apply` for a sword that becomes netherite |
