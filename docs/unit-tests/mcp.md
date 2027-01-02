# MCP server (`mcp`)

## ToolRegistryTest

Registering tools and running them.

| Test | What it checks |
|---|---|
| `pausedRefusesWithoutRunningTheHandler` | While paused the tool does not run at all |
| `listsToolsInRegistrationOrder` | Tools are listed in the order they were registered |
| `theClientIsToldWhatAToolTakesAndWhetherItOnlyReads` | The whole entry of a tool that only reads and of one that replaces something: name, description, arguments and hints |
| `rejectsBadOrDuplicateNames` | A name used twice, or with capitals and dashes, is refused |
| `rejectsADescriptionThatTheClientWouldCutOff` | A description of 4,096 characters is taken, one that is longer is refused |
| `callPassesTheArguments` | The tool gets its arguments |
| `anArgumentThatTheToolDoesNotKnowIsRefusedWithoutRunningTheHandler` | `cout` instead of `count`: the reason names it and those that there are, and the tool does not run |
| `badArgumentsAreInvalidArguments` | A bad argument becomes `INVALID_ARGUMENT` |
| `thePlayerIsToldOfAFailureUnlessTheAiCancelledTheCall` | An error is shown to the player, but neither a success nor the error of a call that the AI cancelled |
| `theNewsHearsWhenACallBeginsAndEndsWhateverComesOfIt` | The news hears when a call begins and ends, also when it is refused |
| `newsWaitsForASuccessAndEndsIt` | An error has no events; the next success ends with them, and the one after has none |
| `newsLeavesThePictureOfASuccess` | A success with a picture still has it when events are added to its text |
| `newsWaitsWhenNobodyReadsTheSuccess` | A success of a call that the AI has cancelled has no events; the next success ends with them |
| `timeoutsBecomeTimeoutErrors` | A timeout becomes `TIMEOUT`, with its message or a standard one |
| `otherExceptionsBecomeInternalErrors` | Any other exception becomes `INTERNAL` with its type |

## ArgsTest

Reading tool arguments.

| Test | What it checks |
|---|---|
| `readsWholeNumbers` | Whole numbers are read, also when written as `2.0` |
| `refusesWhatIsNotAWholeNumber` | 2.5, text, numbers too large and objects are refused |
| `namesTheMissingArgument` | A missing or null argument is named in the message |
| `readsText` | Text is read without the spaces around it |
| `refusesWhatIsNotAText` | Numbers, objects and blank text are refused, and a missing or null argument is named |
| `readsTextsSeparatedByCommas` | Texts between commas are read without the spaces around them and each once; none when the argument is missing |
| `refusesACommaWithNothingBesideIt` | A comma at either end, or two with nothing in between, are refused |
| `readsYesOrNo` | `true` and `false` are read; null reads as `false` |
| `refusesWhatIsNeitherYesNorNo` | Numbers, text and objects are refused |
| `anOptionalArgumentMayBeLeftOut` | An optional argument that is missing reads as null, or as `false` for yes or no |
| `schemaRequiresEveryPropertyThatIsNotOptional` | Every property of a schema is required, except those named as optional |

## McpServerTest

The HTTP and JSON-RPC side, over real local connections.

| Test | What it checks |
|---|---|
| `rejectsMissingOrWrongToken` | 401 without a token, with a wrong one, or with one not sent as Bearer |
| `rejectsForeignOrigins` | 403 for other sites, also `localhost.evil.example`; `localhost`, `127.0.0.1` and `[::1]` are accepted |
| `initializeDescribesTheServer` | The reply to `initialize` has the server name and version, and says the tool list does not change |
| `unknownOrMissingProtocolFallsBackToTheNewest` | An unknown or missing protocol version gets the newest one |
| `malformedRequestsAreClientErrors` | 400 for broken JSON, batches and fields of the wrong type; 413 for a body over 1 MiB |
| `requestsNeedTheCurrentSession` | 400 without a session; a new `initialize` replaces the old session, which then gets 404 |
| `theProtocolVersionHeaderMustBeSupported` | Every supported version in the `MCP-Protocol-Version` header is accepted; another one gets 400 |
| `deleteEndsTheSession` | DELETE ends the session it names and no other |
| `otherMethodsAreNotAllowed` | PUT gets 405 and the methods that are allowed |
| `theAiIsThereForAsLongAsItListens` | GET opens a stream with comments and no messages; the AI counts as playing until the client closes it |
| `aNewSessionEndsTheStreamOfTheOldOne` | After a new `initialize`, the stream of the old session ends |
| `whenTheClientHasGoneItsCallsStop` | A call is cancelled soon after the client has closed its stream |
| `aClientThatListensAnewKeepsItsCalls` | It goes on when the client opens another stream within 3 seconds |
| `listeningNeedsTheCurrentSession` | GET gets 400 without a session and 404 with an old one |
| `notificationsAndClientResponsesAreAccepted` | Messages that need no answer get 202 |
| `repliesAreJsonRpcWithTheIdOfTheRequest` | The empty result of `ping` and the error -32601 for an unknown method both carry the JSON-RPC version, the id of the request and the JSON content type |
| `listsAndCallsTools` | Tools are listed and called with their arguments; the reply is text, and a failed tool is marked as an error |
| `aPictureComesAfterTheText` | A reply with a picture has the text first, and then the picture with its type |
| `badToolCallsAreJsonRpcErrors` | Calling an unknown tool, or giving no tool name, is a JSON-RPC error |
| `aBugInTheServerIsAnswered` | A bug while a call is answered gives 500 and error -32603 instead of no reply |
| `aLongCallDoesNotBlockOthers` | While one call is running, another one is answered |
| `cancellingStopsTheCallWithThatIdOnly` | A cancellation reaches the running call with that id; one with an unknown id is ignored |
| `aCallWithTheIdOfARunningOneIsRefused` | A second call with the id of a running one gets error -32600; the first can still be cancelled, and its id is free once it is over |
| `anAiThatConnectsHearsOfTheNotes` | After each `initialize`, the first success ends with the event about notes, and the second one does not |
| `aNewSessionStopsTheCallsOfTheOldOne` | A new `initialize` cancels a call that is still running |
| `aNewSessionStopsACallThatIsJustStarting` | A call that passed the session check just before a new `initialize` is cancelled as well |
| `endingTheSessionStopsItsCalls` | DELETE cancels a call that is still running |
| `otherComputersCannotConnect` | Connecting through this computer's address in its network fails; skipped when it is in no network |
| `startsOnTheNextFreePortAndOnlyOnce` | When the port is taken it uses a later one; starting twice is refused |
| `failsWhenEveryPortIsTaken` | Starting fails when every port left to try is taken |
| `tokensAreLongAndRandom` | A short or missing token is refused; new tokens have 64 characters and differ |
| `closeStopsTheServer` | After closing, connections are refused |

## RuntimeFileTest

`runtime.json`, which tells the AI side how to connect.

| Test | What it checks |
|---|---|
| `writesPortTokenAndUrlReadableOnlyByTheOwner` | The file holds the port, token, URL and process id, and only its owner can read it |
| `deleteOnlyRemovesTheFileItStillOwns` | A file with another token or from another process is left alone |
| `theGameFromBeforeIsFoundAgainIfItStillRuns` | After a newer game has closed, the file of the one from before comes back if that still runs, and not when it has crashed, also when another process has its number now, or cannot be read |
| `deleteIgnoresBrokenFiles` | A file that cannot be read is no error and stays |
| `homeComesOnlyFromTheSystemProperty` | The folder is the one set by `wayfarer.home`; without it there is none |
