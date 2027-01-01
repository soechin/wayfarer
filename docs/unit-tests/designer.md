# Designer (`designer/tests`)

Run `python3 -B -m unittest discover -s designer/tests -t designer` from the checkout root.

| Test | What it checks |
|---|---|
| `test_school` | Generates all school files and verifies the section count, placement count and project descriptions |
| `test_perimeter_follows_wall_from_gate` | The sections of the wall around the school follow each other from the gate around all four corners back to it, and no column comes twice |
| `test_route_keeps_whole_runs_within_limits` | A part that is delivered along a route is cut only between whole pieces of it, before the limit of blocks or the longest span; a piece that is too large and a block without a place on the route are rejected |
| `test_route_includes_bed_head_in_span` | The head of a bed counts for the span of a section |
| `test_comment_reader` | Reads comments, annotated headings and single sections and rejects skipped numbers |
| `test_translation` | Translates every block and opening to a new origin, including manual water locations, and compares single and bulk exports |
| `test_hole_survives_compression` | Preserves a door opening when packing and unpacking ranges |
| `test_unsupported` | Rejects disconnected blocks in a section |
| `test_plants_need_soil` | Rejects a flower on planks and accepts one on moss |
| `test_cactus_stands_alone_on_sand` | Accepts a cactus with a flower on sand, and rejects one on stone, one beside a block and sand over nothing |
| `test_lamps_stand_on_a_whole_block` | Accepts a lantern, a candle and a pressure plate on planks and rejects them on a slab |
| `test_text_of_signs_travels_in_comments` | The texts of signs are written in front of a section and read back, and the blocks are the same with them |
| `test_changed_text_of_a_sign_is_stale` | A design file whose text of a sign differs from the source is rejected |
| `test_signs_fit_and_hang_on_a_wall` | Rejects a sign without a wall, in a block, without a text, with an empty or too wide line or with five lines |
| `test_signs_are_in_nobodys_way` | A way that leads through signs counts as open |
| `test_what_lies_in_containers_travels_in_comments` | What lies in containers is written in front of a section and read back, with names and closed slots, and an incomplete slot is rejected |
| `test_changed_contents_of_a_container_are_stale` | A design file whose container holds something else than in the source is rejected |
| `test_contents_fit_into_the_container` | Rejects contents without a container, without a slot, in a slot that the container does not have or twice in one, stacks of 0 or 65, and closed slots outside a crafter |
| `test_redstone_needs_a_floor_or_a_wall` | Rejects wire, torches, repeaters and comparators on a slab, and torches and buttons without a wall behind them |
| `test_bed_head` | Reserves the second half of a bed across sections |
| `test_opening` | Protects reserved door openings from other blocks |
| `test_bad_directions_and_ranges` | Rejects missing directions, air, inverted ranges and repeated cells |
| `test_multiple_projects` | Discovers two themes, generates and draws each, and keeps their files separate |
| `test_generation_failure_keeps_prior_files` | A failed generation leaves the previous files intact |
| `test_city_delivery` | Regenerates the city, checks the bounds in three axes, project descriptions and section spans, and parses the six SVG sheets |
| `test_needle_gap_and_streets` | Follows the continuous street around the fold and checks the gap between the spires, cabin beds, mezzanines and summit marker |
| `test_long_ascent_walkable_after_each_section` | After each of the four sections of the long ascent, its steps lead from the streets that are there already to the landing at the top of the section |
| `test_checkpoint_sequence` | Checks all three checkpoints for the tested layout, independent lamp support, two plates and a reserved door installed last |
| `test_dry_watercourse` | Checks the manual water rows and the channel bed, drop clearance, banks and end wall, then rechecks walking with water blocking the channel |
| `test_unseated_plate` | Rejects a stone pressure plate with side contact and no floor |
| `test_rooms_are_not_copies` | Every kind of room appears once in the main building, the class buildings, the clubs, science, arts and the residences, and no two homerooms share one side of a floor |
| `test_homerooms_differ_in_their_furniture` | Any two of the twelve homerooms differ in at least half of their blocks |
| `test_bedrooms_differ_in_their_furniture` | Any two of the bedrooms in the residences differ in at least half of their blocks |
| `test_rooms_of_clubs_science_and_arts_differ_in_their_furniture` | Any two rooms of the clubs, science and arts buildings differ in at least half of their blocks |
| `test_rooms_of_the_main_building_differ_in_their_furniture` | Any two rooms of the main building differ in at least half of their blocks |
| `test_empty_sides_lie_above_a_hall` | An empty side of a floor in the teaching buildings lies above a single room that fills the same side |
| `test_sides_of_the_main_building_are_full` | The rooms on each side of a floor of the main building fill its four bays, and an empty side lies above a hall that fills them |
| `test_beds_are_free_above` | Every bedroom has a bed, and nothing stands above either half of it |
| `test_floors_of_the_library_differ` | Any two floors of the library differ in at least half of their blocks |
| `test_models_in_the_exhibition_differ` | Any two models in the exhibition hall differ in at least half of their blocks |
| `test_every_room_has_a_sign_on_its_floor` | Every room of the main building, the class buildings, the clubs, science, arts and the residences has a sign with its name on its floor, and so has every balcony of a high hall |
| `test_marked_places_have_a_sign_with_their_name` | Every marked place in the library, the exhibition hall and the greenhouse has a sign with its name on its floor |
| `test_buildings_have_their_name_on_both_sides` | Every building has its name in the north and in the south, the baseball field in the south, and gardens, paths and bridges have no sign |
| `test_settings` | The save carries the name, the version, the start of the player and flat ground of 128 layers |
| `test_ground_continues_below_the_design` | Grass, dirt, stone and bedrock lie below the floor of a design in the save, and air above it |
| `test_states_of_furniture` | A bed gets its head, leaves stay without a trunk, and a chest is listed with its position |
| `test_sign_has_its_text_in_the_middle` | A sign in the save is waxed and has its two lines between two empty ones |
| `test_containers_hold_what_the_design_says` | A hopper in the save holds its items with their name and waits a second, and a crafter has its closed slots |
| `test_redstone_wakes_with_the_chunk` | Torches are unlit in the save, and torches and comparators get a tick when the game loads them |
| `test_project_chooses_survival` | A project gets creative mode and peaceful, or survival mode and normal difficulty |
| `test_game_completes_shapes_and_water` | The save asks the game to complete fences, stairs, redstone wire and water, and nothing else |
| `test_double_doors_open_from_the_middle` | Two doors side by side get their hinges on the outside in all four directions, on both halves |
| `test_numbers_do_not_cross_words` | Packs block numbers of 5 bits so that none crosses a word of 64 bits |
| `test_player_starts_outside_the_entrance` | The player starts in front of the entrance and looks at it, whichever side it is on |
| `test_version_comes_from_the_checkout` | Reads the version from the game that gradle.properties names, and says what to run when it is missing |
