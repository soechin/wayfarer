# Equipping (`core/equipping`)

## EquipRulesTest

Which piece is put on or into the off hand, and what may not be put on or taken off.

| Test | What it checks |
|---|---|
| `whatIsAskedForIsPutOn` | The piece of that item is taken, not another one |
| `itChangesPlacesWithWhatIsWorn` | It is put on although the player wears something else there, even something better |
| `ofSeveralTheOneWithTheMostEnchantmentsIsPutOn` | The number of enchantments counts more than the uses left |
| `ofThoseTheOneThatLastsLongestIsPutOn` | Then the one with the most uses left is taken, then the first; one that does not wear out lasts longest |
| `whatIsToBeRepairedIsPutOnOnlyWhenThereIsNoOther` | A good piece that is about to break comes last, but is taken when there is no other |
| `whatIsWornIsChangedOnlyForABetterOne` | With one as good as the one worn, nothing is changed |
| `whatIsWornNeedNotBeCarried` | When it is worn already and no other one is carried, that is a success |
| `whatIsNotCarriedCannotBePutOn` | It is refused, and the reason names each item to wear once |
| `whatCannotBeTakenOffAgainIsNotPutOn` | One with the curse of binding is refused, or another one is taken |
| `whatIsCursedStaysOn` | With the curse, what is worn can be neither changed nor taken off |
| `aStackCannotChangePlacesWithWhatIsWorn` | One of a stack is put on only where nothing is worn |
| `itIsOnOnceWhatIsWornHasChanged` | Another item is worn than before, even a worse one; of the same item, a better one |
| `whatIsWornCanBeTakenOff` | What is worn may be taken off |
| `whatIsNotWornCannotBeTakenOff` | It is refused, and the reason names what is worn |
| `theReplyNamesWhatWasTakenOffForIt` | The reply has what is worn, its uses and what was taken off, and of a stack how many there are |
| `theReplyToTakingOffTellsHowManyThereAre` | The reply to taking something off has its uses, or how many there are |
| `anythingGoesIntoTheOffHand` | What cannot be worn goes there as well, also a stack, and also in place of something else |
| `ofSeveralStacksTheLargestGoesIntoTheOffHand` | Of several stacks the largest is taken, and then the first; but a better piece goes before a larger stack |
| `whatIsInTheOffHandIsChangedOnlyForABetterOne` | Of an item that is there already, neither a larger stack nor one as good is taken, and it need not be carried |
| `whatIsNotCarriedDoesNotGetIntoTheOffHand` | It is refused |
| `whatIsInTheOffHandCanBeTakenBack` | What is there may be taken back, with and without naming the off hand |
| `whatIsNotInTheOffHandCannotBeTakenBack` | It is refused, and the reason says what is there, or that nothing is |
