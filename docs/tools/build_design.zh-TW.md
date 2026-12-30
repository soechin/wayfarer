# build_design

照檔案裡的設計蓋東西，一次蓋一段。檔案是使用者放在[設計資料夾](read_design.zh-TW.md#資料夾)裡的，或 AI 自己用 [write_design](write_design.zh-TW.md) 存的。AI 只說哪一份、第幾段、放在哪裡，方塊由模組從檔案裡讀。所以不用把設計貼到聊天裡，AI 也不用再寫一遍。

蓋法和 [build](build.zh-TW.md) 一樣；`build` 的方塊是直接寫在呼叫裡的。

## 參數

| 名稱 | 意思 |
|---|---|
| `design` | 檔案的名稱，照 [read_design](read_design.zh-TW.md) 寫的填，例如 `school/24-tea-house.txt` |
| `part` | 第幾段。檔案只有一段時可以省略 |
| `x`、`y`、`z` | 檔案裡的 `0,0,0` 要放在世界的哪裡。檔案裡的每個座標都會加上這三個數字 |
| `only_count` | 可省略：`true` 表示什麼都不放，只問這一段要用多少方塊 |

同一個資料夾的檔案都用一樣的 `x`、`y`、`z`，每一棟就會蓋在該在的位置。只要把一棟蓋在某個地方時，AI 用減的：`read_design` 說 `at=235..265,0..12,19..41`，而西北邊最低的角要放在 `100,64,200`，就填 `x=-135 y=64 z=181`。

## 回傳內容

跟 [build](build.zh-TW.md#回傳內容) 一樣，最後多一行：

```
OK built=310 left=605 stopped=time_up pos=104,65,190 hint="call build_design again with the same arguments"
left
- ...
design file="school/24-tea-house.txt" part=1 parts=4
```

這一段的方塊全都放好時，那一行會提示下一段：

```
OK built=295 pos=104,69,190
design file="school/24-tea-house.txt" part=1 parts=4 hint="this part is finished; for the next one, call build_design with part=2 and the same design, x, y and z"
```

- 最後一段蓋完就沒有這個提示。
- 回傳裡的座標都是世界的座標。
- 用 `only_count=true` 問已經蓋好的那一段，也會有這個提示。
- `build` 有些提示是給寫設計的人看的，這裡會換個說法，因為 AI 改不了使用者的檔案：要補的方塊另外用 `build` 放，擋在那裡的東西可以留著。

## 沒蓋完的建築

沒蓋完的那一段會和其他建築一樣[記住](build.zh-TW.md#沒蓋完的建築)，記的是世界的座標。[get_status](get_status.zh-TW.md#沒蓋完的建築) 會顯示它，不帶參數的 `build` 也能接著蓋。不過只有 `build_design` 的回傳會說接下來是哪一段，所以用同樣的參數再呼叫一次也可以。

設計放在哪裡、哪幾段蓋好了，模組不會記。工具的說明會請 AI 用 [write_note](write_note.zh-TW.md) 寫下來。

## 錯誤

除了 [build](build.zh-TW.md#錯誤) 的那些，還有：

- `INVALID_ARGUMENT`
  - 沒有這個名稱的設計，或它是資料夾。提示會列出有哪些名稱。
  - 檔案有好幾段卻沒寫 `part`，或沒有這一段。
  - 設計會超出世界的範圍。提示說的是 `x`、`y`、`z`。
  - 遊戲裡沒有這種方塊，或設計沒寫方塊要朝哪邊。原因會寫出那一段是第幾行到第幾行，提示會請 AI 告訴使用者；是 AI 自己存的，就請它用 `write_design` 重寫。
- `NOT_READ`：這一段讀不懂，原因會寫出是哪一行。一段寫錯不影響其他段，除非錯在標題。

## 測試

規則由 `DesignFolderTest`、`DesignFileTest`、`DesignsTest` 和 `DesignReplyTest` 檢查，設計能不能移動由 `BlueprintTest` 檢查。

### BuildDesignGameTest

一間小屋，檔案分兩段，座標在 100,0,50 附近，蓋在 0,251,4 附近。

- 模組建好了資料夾。不在世界裡時：`read_design` 在沒有設計時、列出全部、看資料夾和看其中一段的回傳內容；`build_design` 會說不在世界裡。
- 每種拒絕的完整內容：沒有的名稱、沒寫 `part`、沒寫 `y`、高過世界、離太遠、沒有的方塊，以及檔案寫錯。什麼都沒有放。
- 先蓋牆和屋頂，再裝門：兩段都蓋完，第一段會提示第二段；最後地板上的東西和檔案寫的一樣，沒有多的。蓋之前和之後都用 `only_count` 問過。
- 方塊不夠：下一步寫的是 `build_design`，`get_status` 有這棟建築和它在世界裡的位置。同樣的呼叫會接著蓋，不帶參數的 `build` 也會，並把它蓋完。之後就不再記住。
- 紅石機關分三段施工。先蓋框架和紅石燈，再裝拉桿與兩塊石製壓力板，最後裝鐵門。確認拉桿能讓紅石燈亮起和熄滅，玩家站上任一側的壓力板時鐵門會開啟，離開後會關閉。
- AI 存一份跟使用者同名的設計：沒有的方塊會請它回去用 `write_design`；同一個名稱再存一次，沒有寫 `replace=true` 就會拒絕；`read_design` 會標上 `saved=true`。裡面的牆在兩個地方各蓋一次。只是沒寫 `blocks` 不會刪除；寫 `remove=true` 才會刪掉，之後就再用使用者的那份。
