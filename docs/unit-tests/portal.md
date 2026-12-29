# Going through portals (`core/portal`)

## PortalProgressTest

What happens from tick to tick once a player has got into a portal.

| Test | What it checks |
|---|---|
| `theWorldOnTheOtherSideLoadsBeforeThePlayerGoesOn` | Wait until the player is on the other side, then until the world there has loaded |
| `leavingThePortalOnThisSideEndsIt` | It ends at once when the player is not in the portal any more |
| `aPortalThatTakesNobodyAwayEndsIt` | It ends when the portal has not taken the player away within 30 seconds |
| `aWorldThatDoesNotLoadEndsIt` | It ends when the world on the other side does not load within 31 seconds |
| `theLongestCourseEndsWithinTheMostTicks` | The slowest possible course ends exactly at the most ticks it says it can take |
| `aWayThatTakesTooLongEndsSoThatTheRestFitsIntoTheLongestCall` | The way to the portal ends in time for the rest to fit into the longest call; with a short way the call takes no longer than both |
