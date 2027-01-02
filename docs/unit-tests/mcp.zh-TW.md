# MCP 伺服器（`mcp`）

## ToolRegistryTest

註冊和執行工具。

| 測試 | 檢查什麼 |
|---|---|
| `pausedRefusesWithoutRunningTheHandler` | 暫停時工具完全不會執行 |
| `listsToolsInRegistrationOrder` | 工具照註冊的順序列出 |
| `theClientIsToldWhatAToolTakesAndWhetherItOnlyReads` | 只讀取的工具和會取代東西的工具，列出的完整內容：名稱、說明、參數和標示 |
| `rejectsBadOrDuplicateNames` | 名稱重複，或有大寫和連字號時會拒絕 |
| `rejectsADescriptionThatTheClientWouldCutOff` | 4,096 個字元的說明可以用，更長的會拒絕 |
| `callPassesTheArguments` | 工具會收到參數 |
| `anArgumentThatTheToolDoesNotKnowIsRefusedWithoutRunningTheHandler` | 把 `count` 寫成 `cout`：原因會指出它並列出有哪些參數，工具不會執行 |
| `badArgumentsAreInvalidArguments` | 參數錯誤變成 `INVALID_ARGUMENT` |
| `thePlayerIsToldOfAFailureUnlessTheAiCancelledTheCall` | 錯誤會顯示給玩家看；成功的呼叫，以及 AI 自己取消的呼叫，都不會 |
| `theNewsHearsWhenACallBeginsAndEndsWhateverComesOfIt` | 呼叫開始和結束時都會通知，被拒絕的也一樣 |
| `newsWaitsForASuccessAndEndsIt` | 錯誤不附事件；下一次成功最後會附上，再下一次就沒有 |
| `newsLeavesThePictureOfASuccess` | 帶著照片的成功，文字附上事件後照片還在 |
| `newsWaitsWhenNobodyReadsTheSuccess` | AI 已經取消的呼叫，成功了也不附事件；下一次成功最後會附上 |
| `timeoutsBecomeTimeoutErrors` | 逾時變成 `TIMEOUT`，附上原本的訊息或預設訊息 |
| `otherExceptionsBecomeInternalErrors` | 其他例外變成 `INTERNAL`，並附上類型 |

## ArgsTest

讀取工具參數。

| 測試 | 檢查什麼 |
|---|---|
| `readsWholeNumbers` | 讀得出整數，寫成 `2.0` 也可以 |
| `refusesWhatIsNotAWholeNumber` | 2.5、文字、太大的數字和物件都拒絕 |
| `namesTheMissingArgument` | 缺少參數或參數是 null 時，訊息會寫出是哪一個 |
| `readsText` | 讀得出文字，前後的空白會去掉 |
| `refusesWhatIsNotAText` | 數字、物件和空白文字都拒絕；缺少參數或參數是 null 時會寫出是哪一個 |
| `readsTextsSeparatedByCommas` | 讀得出用逗號分開的文字，前後的空白會去掉，重複的只算一次；沒有給時是空的 |
| `refusesACommaWithNothingBesideIt` | 逗號在開頭或結尾，或兩個逗號之間沒有東西時都拒絕 |
| `readsYesOrNo` | 讀得出 `true` 和 `false`；null 當成 `false` |
| `refusesWhatIsNeitherYesNorNo` | 數字、文字和物件都拒絕 |
| `anOptionalArgumentMayBeLeftOut` | 選填參數沒有給時，得到 null；是非參數得到 `false` |
| `schemaRequiresEveryPropertyThatIsNotOptional` | schema 裡的參數都是必填，標成選填的除外 |

## McpServerTest

HTTP 和 JSON-RPC 的部分，用真的本機連線測試。

| 測試 | 檢查什麼 |
|---|---|
| `rejectsMissingOrWrongToken` | 沒有 token、token 錯誤，或不是用 Bearer 送出時回傳 401 |
| `rejectsForeignOrigins` | 其他網站回 403，`localhost.evil.example` 也一樣；接受 `localhost`、`127.0.0.1` 和 `[::1]` |
| `initializeDescribesTheServer` | `initialize` 會回傳伺服器名稱和版本，並說明工具清單不會變 |
| `unknownOrMissingProtocolFallsBackToTheNewest` | 協定版本不認識或沒寫時，用最新的 |
| `malformedRequestsAreClientErrors` | JSON 壞掉、批次請求、欄位類型錯誤回傳 400；內容超過 1 MiB 回傳 413 |
| `requestsNeedTheCurrentSession` | 沒有 session 回傳 400；重新 `initialize` 會取代舊的 session，舊的之後回傳 404 |
| `theProtocolVersionHeaderMustBeSupported` | `MCP-Protocol-Version` 標頭接受所有支援的版本，其他版本回傳 400 |
| `deleteEndsTheSession` | DELETE 只會結束它指定的 session |
| `otherMethodsAreNotAllowed` | PUT 回傳 405，並附上可用的方法 |
| `theAiIsThereForAsLongAsItListens` | GET 會打開一條只有註解、沒有訊息的串流；用戶端關掉之前，AI 都算在玩 |
| `aNewSessionEndsTheStreamOfTheOldOne` | 重新 `initialize` 之後，舊 session 的串流會結束 |
| `whenTheClientHasGoneItsCallsStop` | 用戶端關掉串流後不久，它的呼叫就會取消 |
| `aClientThatListensAnewKeepsItsCalls` | 用戶端在 3 秒內又打開一條串流時，呼叫會繼續 |
| `listeningNeedsTheCurrentSession` | GET 沒有 session 時回傳 400，用舊的回傳 404 |
| `notificationsAndClientResponsesAreAccepted` | 不需要回應的訊息回傳 202 |
| `repliesAreJsonRpcWithTheIdOfTheRequest` | `ping` 的空結果和不認識的方法得到的錯誤 -32601，都帶有 JSON-RPC 版本、請求的 id 和 JSON 的 Content-Type |
| `listsAndCallsTools` | 列出工具、帶參數呼叫工具；回傳的是文字，工具失敗時會標成錯誤 |
| `aPictureComesAfterTheText` | 帶照片的回傳先是文字，再來是照片和它的格式 |
| `badToolCallsAreJsonRpcErrors` | 呼叫不認識的工具或沒給工具名稱，會回傳 JSON-RPC 錯誤 |
| `aBugInTheServerIsAnswered` | 處理呼叫時遇到程式錯誤，會回傳 500 和錯誤 -32603，不會完全沒有回應 |
| `aLongCallDoesNotBlockOthers` | 一個呼叫還在執行時，另一個呼叫照樣得到結果 |
| `cancellingStopsTheCallWithThatIdOnly` | 取消會送到編號相符、還在執行的呼叫；編號不明的取消會被忽略 |
| `aCallWithTheIdOfARunningOneIsRefused` | id 和執行中的呼叫相同時，回傳錯誤 -32600；原本的呼叫仍可取消，結束後 id 可以再用 |
| `anAiThatConnectsHearsOfTheNotes` | 每次 `initialize` 之後，第一次成功最後有筆記的事件，第二次就沒有 |
| `aNewSessionStopsTheCallsOfTheOldOne` | 新的 `initialize` 會取消還在執行的呼叫 |
| `aNewSessionStopsACallThatIsJustStarting` | 新的 `initialize` 之前剛通過 session 檢查的呼叫，也會取消 |
| `endingTheSessionStopsItsCalls` | DELETE 會取消還在執行的呼叫 |
| `otherComputersCannotConnect` | 用這台電腦在網路上的位址連線會失敗；電腦沒有連上網路時略過 |
| `startsOnTheNextFreePortAndOnlyOnce` | 連接埠被占用時改用後面的；不能啟動兩次 |
| `failsWhenEveryPortIsTaken` | 能試的連接埠都被占用時，啟動會失敗 |
| `tokensAreLongAndRandom` | 不接受太短或沒有的 token；新產生的有 64 個字元，而且每次不同 |
| `closeStopsTheServer` | 關閉後連不上 |

## RuntimeFileTest

告訴 AI 端怎麼連線的 `runtime.json`。

| 測試 | 檢查什麼 |
|---|---|
| `writesPortTokenAndUrlReadableOnlyByTheOwner` | 檔案裡有連接埠、token、網址和程序編號，而且只有擁有者能讀 |
| `deleteOnlyRemovesTheFileItStillOwns` | token 不同或屬於其他程序的檔案不會刪 |
| `theGameFromBeforeIsFoundAgainIfItStillRuns` | 較新的遊戲關掉後，較早開的那個還在執行就放回它的檔案；當掉的（就算它的編號現在屬於別的程序）或讀不懂的不放回 |
| `deleteIgnoresBrokenFiles` | 檔案讀不懂時不會出錯，會留著 |
| `homeComesOnlyFromTheSystemProperty` | 資料夾只由 `wayfarer.home` 決定；沒設定就沒有 |
