# Placing (`core/placing`)

## PlaceRulesTest

Where a block may be placed, and the reason when it may not.

| Test | What it checks |
|---|---|
| `aBlockThatFitsMayBePlaced` | A block that vanilla would place may be placed |
| `aPlaceThatIsTakenIsRefused` | Not where another block is; the reason names it |
| `aPlaceOutsideTheWorldIsRefused` | Not outside the world |
| `aBlockGoesWhereThePlayerStandsOnceTheyJump` | A place with the player in it is allowed when a jump gets them out |
| `aPlaceThatThePlayerIsOnlyPartlyInIsRefused` | It is refused when the middle of the body is not over the place |
| `theHintLeadsOutOfAPlaceThatThePlayerIsPartlyInAndElseToAnother` | The hint for that is to step out of it with goto; for any other reason it is another place |
| `aJumpThatIsTooLowIsRefused` | So is a jump that does not get them out |
| `aJumpIntoSomethingIsRefused` | So is a jump into something above; the reason names it |
| `aJumpOntoABlockThatIsNoFloorIsRefused` | So is one with a block to come down on that the player must not stand on |
| `aBlockThatDoesNotHoldIsRefused` | Not where it does not hold |
| `whatIsInTheWayOfTheOtherHalfIsNamedWithWhatToDo` | Nor where something is in the place of the other half of a bed or door; the reason names it, and the hint says how to turn the bed, or what room a door takes |
| `theHintIsAboutTheReasonThatIsTold` | When another reason comes first, the hint is the one for that |
| `aChestThatCannotJoinTheOneBesideItIsToldHowItStaysSingle` | When the side of the chest beside it is not in sight, the reason says where that one is, and the hint keeps what was asked for and adds `type=single` |
| `aBlockThatWouldHurtThePlayerIsRefused` | Not where the player is in it and it hurts them; the reason names it |
| `aMobInThePlaceMayGoAway` | A mob in the place is no reason to refuse |
| `aBlockGoesWhereThePlayerSeesItsPlaceFromTheEdge` | A place that is seen from the edge only is allowed |
| `leaningOutIntoSomethingIsRefused` | It is refused when the body would get into something there; the reason names it |
| `aBlockThatThePlayerWouldLeanIntoIsRefused` | So is a block that the body would be in the way of |
| `aFloorThatWouldGiveWayIsRefused` | Not when the floor would come down because of the block; the reason names it, also when something would fall on the player as well |
| `whatWouldFallOnThePlayerIsRefused` | Not when something would fall on the player; the reason names it |
| `aJumpAndLeaningOutAreNoReasonToLetSomethingFall` | They hold for a block below the player and for one over the edge as well |
| `theFirstRuleThatAppliesIsTheReason` | When several rules apply, the reason is the first, in the order above |

## CarriedBlocksTest

What the AI is told when the player does not carry the block.

| Test | What it checks |
|---|---|
| `namesWhatThereIsInstead` | The blocks there are instead, with how many of each |
| `saysWhenThereIsNoBlockAtAll` | Or that there are none |
| `pointsToUseForWhatNoItemPlaces` | For water, lava and fire, or the items for them, the next step is `use`; for other blocks it is the usual one |
| `whoCanTakeEveryBlockIsToldThatThereIsNoneOfThatName` | In creative mode a wrong id is an invalid argument, and for water the next step is `use` |
| `aFullInventoryIsToldWithTheNextStep` | Without room for a new block, the next step is to drop something |
| `asManyAsOneLikesIsNoNumber` | `unlimited` from the limit on, and a number below it |

## WantedBlockTest

How the AI says which way a block has to stand, and what it is told when that does not work.

| Test | What it checks |
|---|---|
| `readsABlockAsInCommands` | An id alone or with properties, with or without `minecraft:`, spaces and capitals |
| `doesNotReadWhatIsWrittenInAnotherWay` | Anything else is no block |
| `matchesOnlyByWhatItNames` | Only the properties that were named have to be right |
| `tellsOnlyWhatItNames` | The reply gives only those, with their real values |
| `saysThatABlockHasNoSuchProperty` | A property that the block does not have is named, with those it has |
| `aPropertyThatTheBlockHasIsKnown` | A property that the block has is not named |
| `listsWhatThereIsToChooseFrom` | The ways the block can stand are listed, each once |
| `saysWhenThereIsNothingToChooseFrom` | When it has the property only in other places, such as a torch on a wall, the reason says so |
| `saysWhatTheItemWouldBecomeInstead` | When one of the blocks that an item places was named, and it would become another one there, the reason names both |
