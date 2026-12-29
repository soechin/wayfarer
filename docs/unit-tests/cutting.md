# Cutting stone (`core/cutting`)

## CutRulesTest

What a stonecutter makes of a block, why nothing is cut, and what the replies say.

| Test | What it checks |
|---|---|
| `whatAStonecutterDoesNotCutIsRefused` | Dirt is refused, with and without a result |
| `whatItDoesNotMakeOfTheBlockIsRefused` | An oak slab out of stone is refused; a stone slab and the list are not |
| `theListIsInOrderAndTellsHowManyComeOutOfOne` | What can be made is listed by id, with how many come out of one block |
| `fewerBlocksThanOrderedAreRefused` | The reason says how many of them there are; exactly enough is no problem |
| `everythingThatComesOutNeedsRoom` | The reason says for how many there is room; exactly enough is no problem |
| `theReplyTellsWhatWasMadeAndWhatIsLeft` | The reply after ten slabs out of five stone |
| `whatTheServerHasNotCutIsTold` | The reason when nothing is cut, and when it is only a part |
| `whatFellOnTheGroundIsTold` | What came out and the player has not got is counted, and is none when they have as many or more; the reason says how many fell |
| `anErrorAfterTakingItSaysWhatIsKnown` | The reason says that it may be done and how to tell that it is not, or once it is confirmed, what was cut and what of it fell on the ground |
