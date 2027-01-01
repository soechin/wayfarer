# Designer（`designer/tests`）

在專案根目錄執行 `python3 -B -m unittest discover -s designer/tests -t designer`。

| 測試 | 檢查什麼 |
|---|---|
| `test_school` | 產生學園全部施工檔，核對段數、放置次數和專案說明 |
| `test_perimeter_follows_wall_from_gate` | 學校圍牆的各段從校門開始，一段接一段繞過四個角回到校門，沒有一行重複 |
| `test_route_keeps_whole_runs_within_limits` | 沿著路線交付的部分，只在完整的一小段之間切開，不超過方塊數和最長跨距的限制；一小段本身就太大，或有方塊不在路線上時會拒絕 |
| `test_route_includes_bed_head_in_span` | 床頭也算進一段的跨距 |
| `test_comment_reader` | 能讀註解、帶說明的標題與單段檔案，並拒絕跳號 |
| `test_translation` | 平移全部方塊、門洞與注水位置，比較單段和整批匯出 |
| `test_hole_survives_compression` | 座標壓縮成範圍再展開，門洞仍保留 |
| `test_unsupported` | 拒絕施工段內未連到支撐的方塊 |
| `test_plants_need_soil` | 拒絕種在木板上的花，接受種在苔蘚上的 |
| `test_cactus_stands_alone_on_sand` | 接受沙子上開花的仙人掌，拒絕種在石頭上的、旁邊有方塊的，以及底下懸空的沙子 |
| `test_lamps_stand_on_a_whole_block` | 接受放在木板上的燈籠、蠟燭和壓力板，拒絕放在半磚上的 |
| `test_text_of_signs_travels_in_comments` | 牌子的文字寫在每段前面後能讀回來，方塊不受影響 |
| `test_changed_text_of_a_sign_is_stale` | 施工檔裡牌子的文字和原始碼不同時會被拒絕 |
| `test_signs_fit_and_hang_on_a_wall` | 拒絕後面沒有牆的、放在方塊裡的、沒有文字的、有空行或太寬的行，以及有五行的牌子 |
| `test_signs_are_in_nobodys_way` | 穿過牌子的路算是走得通 |
| `test_what_lies_in_containers_travels_in_comments` | 容器裡的東西寫在每段前面後能讀回來，包括名字和關閉的格子，沒寫完整的會被拒絕 |
| `test_changed_contents_of_a_container_are_stale` | 施工檔裡容器的內容和原始碼不同時會被拒絕 |
| `test_contents_fit_into_the_container` | 拒絕沒有容器的、沒有寫任何格子的、容器沒有的格子、重複的格子、0 個或 65 個一疊的，以及合成器以外的關閉格子 |
| `test_redstone_needs_a_floor_or_a_wall` | 拒絕放在半磚上的紅石粉、火把、中繼器和比較器，以及後面沒有牆的火把和按鈕 |
| `test_bed_head` | 跨段保留床的另一半 |
| `test_opening` | 其他方塊不會占用預留門洞 |
| `test_bad_directions_and_ranges` | 拒絕漏填方向、空氣、顛倒範圍與重複格位 |
| `test_multiple_projects` | 找到兩個主題，各自產生施工資料和圖面，互不覆蓋 |
| `test_generation_failure_keeps_prior_files` | 生成失敗仍保留原先的檔案 |
| `test_city_delivery` | 重新產生折城，核對三軸範圍、施工檔說明、每段跨度並解析六張 SVG 圖面 |
| `test_needle_gap_and_streets` | 沿連續街面走過折彎，核對雙塔針間距、小屋床數、夾層和頂端標記 |
| `test_long_ascent_walkable_after_each_section` | 長坡道的四段每蓋好一段，就能從已經蓋好的街道沿階梯走到那一段頂端的平台 |
| `test_checkpoint_sequence` | 核對三站實測配置、紅石燈作為拉桿的唯一支撐、雙壓力板與最後安裝的預留門 |
| `test_dry_watercourse` | 檢查手動注水排、河床、落水淨空、兩岸與末端擋水牆，並將水域視為障礙再檢查通路 |
| `test_unseated_plate` | 石製壓力板只有側面接觸、腳下沒有地板時拒絕 |
| `test_rooms_are_not_copies` | 本館、教室大樓、社團大樓、科學館、藝術館和宿舍裡每種房間只出現一次，同一層同一側不會有兩間普通教室 |
| `test_homerooms_differ_in_their_furniture` | 12 間普通教室任兩間相比，至少一半的方塊不同 |
| `test_bedrooms_differ_in_their_furniture` | 宿舍的寢室任兩間相比，至少一半的方塊不同 |
| `test_rooms_of_clubs_science_and_arts_differ_in_their_furniture` | 社團大樓、科學館和藝術館的房間任兩間相比，至少一半的方塊不同 |
| `test_rooms_of_the_main_building_differ_in_their_furniture` | 本館的房間任兩間相比，至少一半的方塊不同 |
| `test_empty_sides_lie_above_a_hall` | 教學大樓某層空的一側，樓下一定是獨占同一側的一間房間 |
| `test_sides_of_the_main_building_are_full` | 本館每層每側的房間剛好填滿四個開間，空的一側樓下一定是填滿四個開間的大廳 |
| `test_beds_are_free_above` | 每間寢室都有床，而且床的兩半上方都是空的 |
| `test_floors_of_the_library_differ` | 圖書館任兩層樓相比，至少一半的方塊不同 |
| `test_models_in_the_exhibition_differ` | 展示館任兩座模型相比，至少一半的方塊不同 |
| `test_every_room_has_a_sign_on_its_floor` | 本館、教室大樓、社團大樓、科學館、藝術館和宿舍的每間房間，在它的樓層都有寫著名稱的牌子，挑高大廳的看台也有 |
| `test_marked_places_have_a_sign_with_their_name` | 圖書館、展示館和溫室裡每個標出的地方，在它的樓層都有寫著名稱的牌子 |
| `test_buildings_have_their_name_on_both_sides` | 每棟建築南北兩側都有名稱，棒球場在南側，庭園、步道和連通橋沒有牌子 |
| `test_settings` | 存檔帶有名稱、版本、玩家起點，以及 128 層的平坦地面 |
| `test_ground_continues_below_the_design` | 存檔裡設計的地板下方是草、泥土、石頭和基岩，上方是空氣 |
| `test_states_of_furniture` | 床有床頭，樹葉沒有樹幹也不會枯掉，箱子連同位置都有列出 |
| `test_sign_has_its_text_in_the_middle` | 存檔裡的牌子上了蠟，兩行字在兩個空行中間 |
| `test_containers_hold_what_the_design_says` | 存檔裡的漏斗裝著有名字的東西並先等一秒，合成器有關閉的格子 |
| `test_redstone_wakes_with_the_chunk` | 存檔裡的火把是熄的，遊戲載入時火把和比較器會各動一次 |
| `test_project_chooses_survival` | 主題可以是創造模式加和平，或生存模式加普通難度 |
| `test_game_completes_shapes_and_water` | 存檔請遊戲補完柵欄、樓梯、紅石粉和水，其他的不用 |
| `test_double_doors_open_from_the_middle` | 並排的兩扇門在四個方向都把鉸鏈放在外側，上下半都一樣 |
| `test_numbers_do_not_cross_words` | 把 5 位元的方塊編號打包，沒有編號跨越 64 位元的字組 |
| `test_player_starts_outside_the_entrance` | 不論入口在哪一側，玩家都從入口外面開始並面向入口 |
| `test_version_comes_from_the_checkout` | 從 gradle.properties 指定的遊戲讀出版本，沒有時說明該執行什麼 |
