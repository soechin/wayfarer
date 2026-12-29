# Switching blocks (`core/switching`)

## SwitchRulesTest

Which state a click brings a door, a lever, a repeater or the like into, when the player does not click, and what the replies say.

| Test | What it checks |
|---|---|
| `eachKindHasItsOwnWords` | A door is open or closed, a lever and a button are on or off, and so on for the others |
| `aClickGoesToTheNextState` | A click makes the delay of a repeater one longer, and after 4 comes 1 |
| `aRepeaterTakesUpToThreeClicks` | How many clicks it takes at most, which the time limit depends on |
| `eachClickHasItsTimeAndWhatComesOffInTheEnd` | How long it can take to switch a door and a repeater |
| `onlyWhatIsSetNeedsBuilding` | Adventure mode rules out repeaters, comparators and daylight detectors, and not doors, levers and buttons |
| `allButAButtonStaysAsAClickLeavesIt` | A button comes out again by itself, and nothing else does |
| `aRepeaterHasToBeTold` | A repeater without a delay, or with one that there is not, is refused |
| `aDoorHasToBeTold` | A door without a state is refused, and the error says what it is now |
| `aLeverAndAButtonNeedNotBeTold` | Levers and buttons work with a state and without |
| `theStateHasToFitTheBlock` | A state of another kind of block is refused, and the hint says which ones there are |
| `aButtonCannotBeSwitchedOff` | A button does not take `off`, because it goes off by itself |
| `whatTheAiWantsIsTheTarget` | A state that is given is the one to get |
| `withoutAWishALeverChangesAndAButtonGoesOn` | Without one, a lever changes, and a button is to be on, also when it is already |
| `saysWhatThePlayerDoes` | What errors and the HUD call it |
| `clicksWhenTheStateIsAnotherOne` | Nothing keeps the player from clicking on a door in another state |
| `doesNotClickWhenTheStateIsRight` | In the right state nothing is clicked, also on an iron door |
| `anIronDoorDoesNotOpenByHand` | An iron door is refused, and the hint says what opens it |
| `nothingOpensUnderAPlayerWhoWouldGetHurt` | A trapdoor stays closed under a player who would fall too far |
| `nothingIsSwitchedThatLetsGravelFallWhereThePlayerIs` | A block is not opened or closed when gravel would then fall on the player or give way under them |
| `tellsTheStateThatTheServerHasConfirmed` | The reply after a click |
| `anErrorAfterTheFirstClicksTellsWhatTheyHaveDone` | An error says how far a repeater has got when not all clicks were made |
| `onlyAClickThatHasWorkedTellsOfAChange` | A reply after a click tells of a change; one that nothing was clicked, and an error, do not |
