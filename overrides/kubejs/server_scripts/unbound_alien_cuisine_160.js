// UNBOUND · 160 道异星料理混合工艺配方（方案 A：农夫乐事厨锅/切菜板 + 机械动力搅拌/压制/注液 + 工作台）
// 全部地球基础料使用 #c:... 统一标签，并带 Item.exists(id) 安全守卫
ServerEvents.recipes(event => {
  const toIng = (s) => s.startsWith('#') ? { tag: s.slice(1) } : { item: s }
  const allItemsExist = (list) => list.every(s => s.startsWith('#') || Item.exists(s))
  let registered = 0
  let skipped = 0

  const RECIPES = [
    { id: 'rose_salt_woolhorn_chop', t: 'cooking', ings: ['unbound:woolhorn_mutton','unbound:rose_salt_crystal','#c:foods/butter','#c:crops/garlic'], cont: 'minecraft:bowl', cnt: 1, fl: '', heat: '', ct: 180, xp: 0.8 },
    { id: 'mist_mutton_herb_roast', t: 'cooking', ings: ['unbound:mist_mutton','unbound:rock_salt','#c:crops/onion','#c:foods/cooking_oil'], cont: 'minecraft:bowl', cnt: 1, fl: '', heat: '', ct: 180, xp: 0.8 },
    { id: 'whale_salt_mangrove_brisket', t: 'cooking', ings: ['unbound:mangrove_brisket','unbound:whale_salt','#c:foods/soy_sauce','#c:crops/garlic'], cont: 'minecraft:bowl', cnt: 1, fl: '', heat: '', ct: 180, xp: 1.2 },
    { id: 'firefruit_gnawer_ribs', t: 'cooking', ings: ['unbound:gnawer_ribs','unbound:firefruit','minecraft:sugar','#c:salts'], cont: 'minecraft:bowl', cnt: 1, fl: '', heat: '', ct: 180, xp: 1.2 },
    { id: 'tholin_seared_frost_breast', t: 'cooking', ings: ['unbound:frost_breast','unbound:tholin_tallow','unbound:rose_salt_crystal','#c:crops/green_onion'], cont: 'minecraft:bowl', cnt: 1, fl: '', heat: '', ct: 180, xp: 1.2 },
    { id: 'prowler_loin_pepper_steak', t: 'cooking', ings: ['unbound:prowler_loin','#c:crops/chili_pepper','unbound:occator_salt','#c:foods/butter'], cont: 'minecraft:bowl', cnt: 1, fl: '', heat: '', ct: 180, xp: 1.2 },
    { id: 'fanback_shank_braised_grill', t: 'cooking', ings: ['unbound:fanback_shank','unbound:warmroot_tuber','unbound:hollow_salt','#c:foods/cooking_oil'], cont: 'minecraft:bowl', cnt: 1, fl: '', heat: '', ct: 180, xp: 1.2 },
    { id: 'grazer_flank_garlic_sizzle', t: 'cooking', ings: ['unbound:grazer_flank','#c:crops/garlic','#c:crops/onion','unbound:sea_salt'], cont: 'minecraft:bowl', cnt: 1, fl: '', heat: '', ct: 180, xp: 0.8 },
    { id: 'hopper_haunch_honey_roast', t: 'cooking', ings: ['unbound:hopper_haunch','unbound:chorus_honey','unbound:rose_salt_crystal','#c:crops/ginger'], cont: 'minecraft:bowl', cnt: 1, fl: '', heat: '', ct: 180, xp: 1.2 },
    { id: 'belt_slice_iron_plate', t: 'cooking', ings: ['unbound:belt_slice','unbound:alien_dust','#c:crops/chili_pepper','#c:foods/cooking_oil'], cont: 'minecraft:bowl', cnt: 1, fl: '', heat: '', ct: 180, xp: 0.8 },
    { id: 'beetle_belly_crispy_roast', t: 'cooking', ings: ['unbound:beetle_belly','unbound:rock_salt','#c:foods/cooking_oil','#c:crops/garlic'], cont: 'minecraft:bowl', cnt: 1, fl: '', heat: '', ct: 180, xp: 0.8 },
    { id: 'grub_meat_amber_skewer', t: 'shapeless', ings: ['unbound:grub_meat','unbound:amberberries','minecraft:stick','#c:salts'], cont: '', cnt: 2, fl: '', heat: '', ct: 180, xp: 0.8 },
    { id: 'spicy_croaker_leg_skewer', t: 'shapeless', ings: ['unbound:croaker_legs','#c:crops/chili_pepper','unbound:sea_salt','minecraft:stick'], cont: '', cnt: 2, fl: '', heat: '', ct: 180, xp: 0.8 },
    { id: 'garlic_toad_leg_skewer', t: 'shapeless', ings: ['unbound:toad_leg','#c:foods/butter','#c:crops/garlic','minecraft:stick'], cont: '', cnt: 2, fl: '', heat: '', ct: 180, xp: 0.8 },
    { id: 'blazing_scorpion_tail_skewer', t: 'shapeless', ings: ['unbound:scorpion_tail','unbound:firefruit','unbound:rose_salt_crystal','minecraft:stick'], cont: '', cnt: 2, fl: '', heat: '', ct: 180, xp: 1.2 },
    { id: 'salt_baked_crab_claw', t: 'cooking', ings: ['unbound:crab_claw','unbound:whale_salt','#c:crops/ginger','#c:foods/butter'], cont: 'minecraft:bowl', cnt: 1, fl: '', heat: '', ct: 180, xp: 1.2 },
    { id: 'corona_char_mutton_skewer', t: 'shapeless', ings: ['unbound:woolhorn_mutton','unbound_mega:corona_pepper','unbound:rose_salt_crystal','minecraft:stick'], cont: '', cnt: 2, fl: '', heat: '', ct: 220, xp: 1.8 },
    { id: 'smouldering_steak_combo', t: 'cooking', ings: ['unbound:mangrove_brisket','unbound:smouldering_tuber','unbound:tholin_tallow','#c:salts'], cont: 'minecraft:bowl', cnt: 1, fl: '', heat: '', ct: 180, xp: 1.2 },
    { id: 'alien_mixed_bbq_skewer', t: 'shapeless', ings: ['unbound:woolhorn_mutton','unbound:prowler_loin','unbound:frost_breast','unbound:rose_salt_crystal','minecraft:stick'], cont: '', cnt: 2, fl: '', heat: '', ct: 180, xp: 1.2 },
    { id: 'starship_grand_grill_platter', t: 'cooking', ings: ['unbound:fanback_shank','unbound:gnawer_ribs','unbound:crab_claw','unbound:firefruit','unbound:whale_salt'], cont: 'minecraft:bowl', cnt: 1, fl: '', heat: '', ct: 220, xp: 1.8 },
    { id: 'giant_clam_sashimi', t: 'cutting', ings: ['unbound:giant_clam'], cont: '', cnt: 2, fl: '', heat: '', ct: 180, xp: 0.8 },
    { id: 'storm_fillet_sashimi', t: 'cutting', ings: ['unbound:storm_fillet'], cont: '', cnt: 2, fl: '', heat: '', ct: 180, xp: 0.8 },
    { id: 'ray_fillet_carpaccio', t: 'cutting', ings: ['unbound:ray_fillet'], cont: '', cnt: 2, fl: '', heat: '', ct: 180, xp: 0.8 },
    { id: 'reef_fillet_sashimi', t: 'cutting', ings: ['unbound:reef_fillet'], cont: '', cnt: 2, fl: '', heat: '', ct: 180, xp: 0.8 },
    { id: 'eel_cut_sashimi_slices', t: 'cutting', ings: ['unbound:eel_cut'], cont: '', cnt: 2, fl: '', heat: '', ct: 180, xp: 0.8 },
    { id: 'alien_fugu_sashimi', t: 'cutting', ings: ['unbound:fugu'], cont: '', cnt: 2, fl: '', heat: '', ct: 180, xp: 1.2 },
    { id: 'glow_roe_gunkan_sushi', t: 'shapeless', ings: ['unbound:glow_roe','unbound:amber_kelp','#c:foods/cooked_rice','#c:foods/vinegar'], cont: '', cnt: 2, fl: '', heat: '', ct: 180, xp: 1.2 },
    { id: 'sprat_roe_gunkan_sushi', t: 'shapeless', ings: ['unbound:sprat_roe','unbound:amber_kelp','#c:foods/cooked_rice','#c:foods/vinegar'], cont: '', cnt: 2, fl: '', heat: '', ct: 180, xp: 0.8 },
    { id: 'reef_roe_handroll', t: 'shapeless', ings: ['unbound:reef_roe','unbound:amber_kelp','#c:foods/cooked_rice','#c:foods/soy_sauce'], cont: '', cnt: 2, fl: '', heat: '', ct: 180, xp: 0.8 },
    { id: 'sea_grapes_crab_handroll', t: 'shapeless', ings: ['unbound:sea_grapes','unbound:crab_meat','unbound:amber_kelp','#c:foods/cooked_rice'], cont: '', cnt: 2, fl: '', heat: '', ct: 180, xp: 1.2 },
    { id: 'lantern_jelly_nigiri', t: 'shapeless', ings: ['unbound:lantern_jelly','#c:foods/cooked_rice','#c:foods/vinegar','unbound:sea_salt'], cont: '', cnt: 2, fl: '', heat: '', ct: 180, xp: 1.2 },
    { id: 'ribbontail_amber_roll', t: 'shapeless', ings: ['unbound:raw_ribbontail','unbound:amber_kelp','#c:foods/cooked_rice','#c:crops/cucumber'], cont: '', cnt: 2, fl: '', heat: '', ct: 180, xp: 0.8 },
    { id: 'eel_kabayaki_donburi', t: 'cooking', ings: ['unbound:eel_cut','#c:foods/cooked_rice','#c:foods/soy_sauce','minecraft:sugar','unbound:amber_kelp'], cont: 'minecraft:bowl', cnt: 1, fl: '', heat: '', ct: 180, xp: 1.2 },
    { id: 'giant_clam_garlic_steamer', t: 'cooking', ings: ['unbound:giant_clam','#c:crops/garlic','#c:crops/green_onion','#c:foods/soy_sauce','unbound:sea_salt'], cont: 'minecraft:bowl', cnt: 1, fl: '', heat: '', ct: 180, xp: 1.2 },
    { id: 'crab_roe_jade_donburi', t: 'cooking', ings: ['unbound:crab_meat','unbound:glow_roe','unbound:jade_grain','#c:foods/cooked_rice','#c:foods/soy_sauce'], cont: 'minecraft:bowl', cnt: 1, fl: '', heat: '', ct: 220, xp: 1.8 },
    { id: 'europa_ice_sashimi_boat', t: 'shapeless', ings: ['unbound:europa_ice','unbound:giant_clam','unbound:storm_fillet','unbound:ray_fillet','unbound:glow_roe','unbound:sea_grapes'], cont: '', cnt: 1, fl: '', heat: '', ct: 220, xp: 1.8 },
    { id: 'deep_jelly_sea_grape_salad', t: 'shapeless', ings: ['unbound:deep_jelly','unbound:sea_grapes','#c:foods/vinegar','#c:crops/garlic','minecraft:bowl'], cont: '', cnt: 1, fl: '', heat: '', ct: 180, xp: 0.8 },
    { id: 'storm_fillet_tempura_bowl', t: 'cooking', ings: ['unbound:storm_fillet','#c:foods/batter','#c:foods/cooking_oil','#c:foods/cooked_rice','#c:foods/soy_sauce'], cont: 'minecraft:bowl', cnt: 1, fl: '', heat: '', ct: 180, xp: 1.2 },
    { id: 'jade_grain_seafood_paella', t: 'cooking', ings: ['unbound:jade_grain','unbound:crab_meat','unbound:giant_clam','unbound:sea_salt','#c:foods/cooking_oil'], cont: 'minecraft:bowl', cnt: 1, fl: '', heat: '', ct: 180, xp: 1.2 },
    { id: 'opal_cauliflower_cheese_gratin', t: 'cooking', ings: ['unbound:opal_cauliflower','#c:foods/cheese','#c:foods/cooked_rice','#c:foods/butter','unbound:rose_salt_crystal'], cont: 'minecraft:bowl', cnt: 1, fl: '', heat: '', ct: 180, xp: 1.2 },
    { id: 'smouldering_tuber_curry_rice', t: 'cooking', ings: ['unbound:smouldering_tuber','#c:foods/cooked_rice','#c:crops/onion','#c:crops/chili_pepper','unbound:tholin_tallow'], cont: 'minecraft:bowl', cnt: 1, fl: '', heat: '', ct: 180, xp: 1.2 },
    { id: 'warmroot_tuber_mashed_bowl', t: 'cooking', ings: ['unbound:warmroot_tuber','#c:foods/butter','unbound:mangrove_milk','unbound:rock_salt'], cont: 'minecraft:bowl', cnt: 1, fl: '', heat: '', ct: 180, xp: 0.8 },
    { id: 'dusk_millet_star_ramen', t: 'cooking', ings: ['unbound:dusk_millet_grains','#c:foods/raw_pasta','unbound:shellhen_egg','#c:crops/green_onion','#c:foods/soy_sauce'], cont: 'minecraft:bowl', cnt: 1, fl: '', heat: '', ct: 180, xp: 1.2 },
    { id: 'barley_grain_mutton_pilaf', t: 'cooking', ings: ['unbound:barley_grains','unbound:woolhorn_mutton','minecraft:carrot','#c:crops/onion','unbound:rock_salt'], cont: 'minecraft:bowl', cnt: 1, fl: '', heat: '', ct: 180, xp: 1.2 },
    { id: 'tassel_grain_risotto', t: 'cooking', ings: ['unbound:tassel_grain','unbound:jupiter_cloud_cream','#c:foods/cheese','#c:foods/butter','unbound:rose_salt_crystal'], cont: 'minecraft:bowl', cnt: 1, fl: '', heat: '', ct: 180, xp: 1.2 },
    { id: 'shellhen_egg_tamago_sandwich', t: 'shapeless', ings: ['unbound:shellhen_egg','#c:foods/bread_slice','#c:foods/bread_slice','#c:foods/butter','unbound:sea_salt'], cont: '', cnt: 2, fl: '', heat: '', ct: 180, xp: 0.8 },
    { id: 'sunbaked_pod_burrito', t: 'shapeless', ings: ['unbound:sunbaked_pod','#c:foods/tortilla','unbound:grazer_flank','#c:foods/cheese','#c:crops/tomato'], cont: '', cnt: 2, fl: '', heat: '', ct: 180, xp: 0.8 },
    { id: 'earthshine_bulb_pasta', t: 'cooking', ings: ['unbound:earthshine_bulb','#c:foods/raw_pasta','#c:crops/garlic','#c:foods/butter','unbound:sea_salt'], cont: 'minecraft:bowl', cnt: 1, fl: '', heat: '', ct: 180, xp: 1.2 },
    { id: 'alien_fungus_cheese_pizza', t: 'cooking', ings: ['#c:doughs/wheat','unbound:glow_cap','#c:foods/cheese','#c:crops/tomato','unbound:sea_salt'], cont: '', cnt: 1, fl: '', heat: '', ct: 180, xp: 1.2 },
    { id: 'firefruit_sausage_pizza', t: 'cooking', ings: ['#c:doughs/wheat','unbound:firefruit','unbound:prowler_loin','#c:foods/cheese','#c:crops/tomato'], cont: '', cnt: 1, fl: '', heat: '', ct: 180, xp: 1.2 },
    { id: 'truffle_cream_fettuccine', t: 'cooking', ings: ['unbound_mega:mantle_truffle','unbound:jupiter_cloud_cream','#c:foods/raw_pasta','#c:foods/cheese','unbound:rose_salt_crystal'], cont: 'minecraft:bowl', cnt: 1, fl: '', heat: '', ct: 220, xp: 1.8 },
    { id: 'jade_grain_omurice', t: 'cooking', ings: ['unbound:jade_grain','unbound:shellhen_egg','#c:foods/cooked_rice','#c:crops/tomato','#c:foods/butter'], cont: 'minecraft:bowl', cnt: 1, fl: '', heat: '', ct: 180, xp: 1.2 },
    { id: 'barley_flatbread_kebab_wrap', t: 'shapeless', ings: ['unbound:barley_grains','#c:doughs/wheat','unbound:woolhorn_mutton','#c:crops/lettuce','#c:crops/onion'], cont: '', cnt: 2, fl: '', heat: '', ct: 180, xp: 0.8 },
    { id: 'mushball_cheese_baked_noodles', t: 'cooking', ings: ['unbound:mushball','#c:foods/raw_pasta','#c:foods/cheese','unbound:mangrove_milk'], cont: 'minecraft:bowl', cnt: 1, fl: '', heat: '', ct: 180, xp: 0.8 },
    { id: 'dusk_millet_porridge_bowl', t: 'cooking', ings: ['unbound:dusk_millet_grains','unbound:golden_drop','unbound:mangrove_milk','minecraft:sugar'], cont: 'minecraft:bowl', cnt: 1, fl: '', heat: '', ct: 180, xp: 0.8 },
    { id: 'warmroot_gnocchi_butter', t: 'cooking', ings: ['unbound:warmroot_tuber','#c:flours/wheat','#c:foods/butter','unbound:rose_salt_crystal'], cont: 'minecraft:bowl', cnt: 1, fl: '', heat: '', ct: 180, xp: 1.2 },
    { id: 'tassel_grain_pancake_stack', t: 'cooking', ings: ['unbound:tassel_grain','#c:foods/batter','unbound:chorus_honey','#c:foods/butter'], cont: 'minecraft:bowl', cnt: 1, fl: '', heat: '', ct: 180, xp: 1.2 },
    { id: 'opal_cauliflower_steak_rice', t: 'cooking', ings: ['unbound:opal_cauliflower','#c:foods/cooked_rice','#c:foods/soy_sauce','unbound:tholin_tallow','#c:crops/garlic'], cont: 'minecraft:bowl', cnt: 1, fl: '', heat: '', ct: 180, xp: 1.2 },
    { id: 'furnace_cap_spicy_hotpot', t: 'cooking', ings: ['unbound:furnace_cap','unbound:mangrove_brisket','#c:crops/chili_pepper','unbound:tholin_tallow','#c:crops/garlic'], cont: 'minecraft:bowl', cnt: 1, fl: '', heat: '', ct: 180, xp: 1.2 },
    { id: 'glow_cap_emperor_stew', t: 'cooking', ings: ['unbound:glow_cap','unbound:pulpcap_cluster','unbound:mushball','unbound:sea_salt','#c:crops/green_onion'], cont: 'minecraft:bowl', cnt: 1, fl: '', heat: '', ct: 180, xp: 1.2 },
    { id: 'hive_cap_honey_braise', t: 'cooking', ings: ['unbound:hive_cap','unbound:woolhorn_mutton','unbound:chorus_honey','unbound:warmroot_tuber'], cont: 'minecraft:bowl', cnt: 1, fl: '', heat: '', ct: 180, xp: 1.2 },
    { id: 'inkcap_bells_black_bisque', t: 'cooking', ings: ['unbound:inkcap_bells','unbound:giant_clam','unbound:crab_meat','unbound:mangrove_milk','unbound:whale_salt'], cont: 'minecraft:bowl', cnt: 1, fl: '', heat: '', ct: 180, xp: 1.2 },
    { id: 'pale_cap_velvet_soup', t: 'cooking', ings: ['unbound:pale_cap','unbound:jupiter_cloud_cream','#c:crops/onion','#c:foods/butter','unbound:rock_salt'], cont: 'minecraft:bowl', cnt: 1, fl: '', heat: '', ct: 180, xp: 1.2 },
    { id: 'pulpcap_crab_hotpot', t: 'cooking', ings: ['unbound:pulpcap_cluster','unbound:crab_claw','unbound:amber_kelp','unbound:sea_salt','#c:crops/ginger'], cont: 'minecraft:bowl', cnt: 1, fl: '', heat: '', ct: 180, xp: 1.2 },
    { id: 'mangrove_milk_opal_chowder', t: 'cooking', ings: ['unbound:mangrove_milk','unbound:opal_cauliflower','unbound:warmroot_tuber','#c:foods/butter'], cont: 'minecraft:bowl', cnt: 1, fl: '', heat: '', ct: 180, xp: 0.8 },
    { id: 'mushball_tofu_miso_soup', t: 'cooking', ings: ['unbound:mushball','unbound:amber_kelp','#c:foods/tofu','#c:foods/soy_sauce'], cont: 'minecraft:bowl', cnt: 1, fl: '', heat: '', ct: 180, xp: 0.8 },
    { id: 'mist_mutton_bone_broth', t: 'cooking', ings: ['unbound:mist_mutton','unbound:earthshine_bulb','#c:crops/ginger','#c:crops/green_onion','unbound:hollow_salt'], cont: 'minecraft:bowl', cnt: 1, fl: '', heat: '', ct: 180, xp: 1.2 },
    { id: 'lantern_jelly_luminous_soup', t: 'cooking', ings: ['unbound:lantern_jelly','unbound:glow_roe','unbound:golden_drop','unbound:sea_salt'], cont: 'minecraft:bowl', cnt: 1, fl: '', heat: '', ct: 180, xp: 1.2 },
    { id: 'fanback_smouldering_pot', t: 'cooking', ings: ['unbound:fanback_shank','unbound:smouldering_tuber','unbound:furnace_cap','#c:crops/onion','unbound:rock_salt'], cont: 'minecraft:bowl', cnt: 1, fl: '', heat: '', ct: 180, xp: 1.2 },
    { id: 'deep_jelly_sour_spicy_soup', t: 'cooking', ings: ['unbound:deep_jelly','unbound:reef_fillet','#c:foods/vinegar','#c:crops/chili_pepper','#c:foods/soy_sauce'], cont: 'minecraft:bowl', cnt: 1, fl: '', heat: '', ct: 180, xp: 1.2 },
    { id: 'corona_pepper_inferno_hotpot', t: 'cooking', ings: ['unbound_mega:corona_pepper','unbound:tholin_tallow','unbound:prowler_loin','unbound:furnace_cap','#c:crops/garlic'], cont: 'minecraft:bowl', cnt: 1, fl: '', heat: '', ct: 220, xp: 1.8 },
    { id: 'mantle_truffle_mushroom_pot', t: 'cooking', ings: ['unbound_mega:mantle_truffle','unbound:glow_cap','unbound:pale_cap','unbound:hive_cap','unbound:rose_salt_crystal'], cont: 'minecraft:bowl', cnt: 1, fl: '', heat: '', ct: 220, xp: 1.8 },
    { id: 'queen_jelly_golden_consomme', t: 'cooking', ings: ['unbound:queen_jelly','unbound:golden_drop','unbound:opal_cauliflower','unbound:whale_salt'], cont: 'minecraft:bowl', cnt: 1, fl: '', heat: '', ct: 220, xp: 1.8 },
    { id: 'frost_breast_ginseng_soup', t: 'cooking', ings: ['unbound:frost_breast','unbound:warmroot_tuber','#c:crops/ginger','unbound:sea_salt'], cont: 'minecraft:bowl', cnt: 1, fl: '', heat: '', ct: 180, xp: 1.2 },
    { id: 'sunbaked_pod_lentil_stew', t: 'cooking', ings: ['unbound:sunbaked_pod','#c:crops/tomato','#c:crops/onion','unbound:rock_salt'], cont: 'minecraft:bowl', cnt: 1, fl: '', heat: '', ct: 180, xp: 0.8 },
    { id: 'void_frost_hotpot_duo', t: 'cooking', ings: ['unbound_mega:void_frostberry','unbound_mega:corona_pepper','unbound_mega:mantle_truffle','unbound:woolhorn_mutton','unbound:crab_meat'], cont: 'minecraft:bowl', cnt: 1, fl: '', heat: '', ct: 240, xp: 2.5 },
    { id: 'jupiter_cream_mille_crepe', t: 'mixing', ings: ['unbound:jupiter_cloud_cream','unbound:hesperid_gold_fruit','#c:flours/wheat','minecraft:sugar'], cont: '', cnt: 2, fl: '', heat: '', ct: 220, xp: 1.8 },
    { id: 'amberberry_cheesecake', t: 'cooking', ings: ['unbound:amberberries','#c:foods/cheese','#c:doughs/wheat','minecraft:sugar','unbound:shellhen_egg'], cont: '', cnt: 2, fl: '', heat: '', ct: 180, xp: 1.2 },
    { id: 'queen_jelly_caramel_pudding', t: 'mixing', ings: ['unbound:queen_jelly','unbound:mangrove_milk','minecraft:sugar','unbound:shellhen_egg'], cont: '', cnt: 2, fl: '', heat: 'heated', ct: 180, xp: 1.2 },
    { id: 'faceted_berry_souffle', t: 'mixing', ings: ['unbound:faceted_berries','unbound:jupiter_cloud_cream','unbound:shellhen_egg','minecraft:sugar'], cont: '', cnt: 2, fl: '', heat: 'heated', ct: 180, xp: 1.2 },
    { id: 'puff_fruit_cream_puff', t: 'shapeless', ings: ['unbound:puff_fruit','unbound:jupiter_cloud_cream','#c:doughs/wheat','minecraft:sugar'], cont: '', cnt: 2, fl: '', heat: '', ct: 180, xp: 0.8 },
    { id: 'sorrowberry_dark_mousse', t: 'mixing', ings: ['unbound:sorrowberries','#c:foods/chocolate','unbound:jupiter_cloud_cream','minecraft:sugar'], cont: '', cnt: 2, fl: '', heat: '', ct: 180, xp: 1.2 },
    { id: 'hesperid_apple_galette', t: 'cooking', ings: ['unbound:hesperid_apple','farmersdelight:pie_crust','#c:foods/butter','minecraft:sugar'], cont: '', cnt: 2, fl: '', heat: '', ct: 180, xp: 1.2 },
    { id: 'hesperid_gold_egg_tart', t: 'cooking', ings: ['unbound:hesperid_gold_fruit','unbound:shellhen_egg','unbound:mangrove_milk','#c:doughs/wheat','minecraft:sugar'], cont: '', cnt: 2, fl: '', heat: '', ct: 180, xp: 1.2 },
    { id: 'hematite_berry_red_velvet', t: 'cooking', ings: ['unbound:hematite_berries','#c:foods/cake_base','unbound:jupiter_cloud_cream','minecraft:sugar'], cont: '', cnt: 2, fl: '', heat: '', ct: 180, xp: 1.2 },
    { id: 'sour_berry_lemon_tart', t: 'shapeless', ings: ['unbound:sour_berries','#c:fruits/lemon','farmersdelight:pie_crust','minecraft:sugar'], cont: '', cnt: 2, fl: '', heat: '', ct: 180, xp: 0.8 },
    { id: 'honeydew_melon_parfait', t: 'shapeless', ings: ['unbound:honeydew','unbound:floater_gel','unbound:jupiter_cloud_cream','minecraft:glass_bottle'], cont: '', cnt: 2, fl: '', heat: '', ct: 180, xp: 0.8 },
    { id: 'chorus_honey_waffle', t: 'compacting', ings: ['unbound:chorus_honey','#c:foods/batter','#c:foods/butter','minecraft:sugar'], cont: '', cnt: 2, fl: '', heat: '', ct: 180, xp: 1.2 },
    { id: 'choco_dipped_puff_fruit', t: 'filling', ings: ['unbound:puff_fruit'], cont: '', cnt: 1, fl: 'create:chocolate', heat: '', ct: 180, xp: 1.2 },
    { id: 'honey_glazed_amberberries', t: 'filling', ings: ['unbound:amberberries'], cont: '', cnt: 1, fl: '#c:honey', heat: '', ct: 180, xp: 0.8 },
    { id: 'choco_glazed_bubble_fruit', t: 'filling', ings: ['unbound:bubble_fruit'], cont: '', cnt: 1, fl: 'create:chocolate', heat: '', ct: 180, xp: 1.2 },
    { id: 'zero_g_starfruit_souffle', t: 'mixing', ings: ['unbound_mega:zero_g_starfruit','unbound:jupiter_cloud_cream','unbound:shellhen_egg','minecraft:sugar'], cont: '', cnt: 2, fl: '', heat: 'heated', ct: 220, xp: 1.8 },
    { id: 'void_frostberry_macaron', t: 'compacting', ings: ['unbound_mega:void_frostberry','unbound:jupiter_cloud_cream','#c:flours/wheat','minecraft:sugar'], cont: '', cnt: 3, fl: '', heat: '', ct: 220, xp: 1.8 },
    { id: 'star_crystal_sugar_donut', t: 'shapeless', ings: ['unbound:alien_dust','#c:doughs/sweet','minecraft:sugar','#c:foods/butter'], cont: '', cnt: 2, fl: '', heat: '', ct: 180, xp: 0.8 },
    { id: 'golden_drop_tiramisu', t: 'mixing', ings: ['unbound:golden_drop','#c:foods/roasted_coffee_beans','unbound:jupiter_cloud_cream','#c:foods/cake_base'], cont: '', cnt: 2, fl: '', heat: '', ct: 180, xp: 1.2 },
    { id: 'cold_slime_mint_gelato', t: 'mixing', ings: ['unbound:cold_slime','unbound:dry_ice','unbound:mangrove_milk','minecraft:sugar'], cont: '', cnt: 2, fl: '', heat: '', ct: 180, xp: 1.2 },
    { id: 'dry_ice_bubble_mojito', t: 'mixing', ings: ['unbound:dry_ice','unbound:bubble_fruit','#c:fruits/lemon','minecraft:sugar','minecraft:glass_bottle'], cont: '', cnt: 2, fl: '', heat: '', ct: 180, xp: 1.2 },
    { id: 'europa_iced_green_tea', t: 'mixing', ings: ['unbound:europa_ice','farmersrespite:green_tea_leaves','minecraft:sugar','minecraft:glass_bottle'], cont: '', cnt: 2, fl: '', heat: '', ct: 180, xp: 0.8 },
    { id: 'mangrove_chorus_boba_tea', t: 'mixing', ings: ['unbound:mangrove_milk','unbound:chorus_honey','unbound:sea_grapes','farmersrespite:green_tea_leaves','minecraft:glass_bottle'], cont: '', cnt: 2, fl: '', heat: '', ct: 180, xp: 1.2 },
    { id: 'comet_ice_sourberry_slush', t: 'mixing', ings: ['unbound:comet_ice','unbound:sour_berries','minecraft:sugar','minecraft:glass_bottle'], cont: '', cnt: 2, fl: '', heat: '', ct: 180, xp: 1.2 },
    { id: 'heart_ice_honeydew_fizz', t: 'mixing', ings: ['unbound:heart_ice','unbound:honeydew','unbound:air_bladder','minecraft:glass_bottle'], cont: '', cnt: 2, fl: '', heat: '', ct: 180, xp: 1.2 },
    { id: 'titan_ice_amber_milk_tea', t: 'mixing', ings: ['unbound:titan_ice','unbound:amberberries','unbound:mangrove_milk','farmersrespite:green_tea_leaves','minecraft:glass_bottle'], cont: '', cnt: 2, fl: '', heat: '', ct: 180, xp: 1.2 },
    { id: 'ammonia_mint_star_soda', t: 'mixing', ings: ['unbound:ammonia_crystal','unbound:cold_slime','minecraft:sugar','minecraft:glass_bottle'], cont: '', cnt: 2, fl: '', heat: '', ct: 180, xp: 1.2 },
    { id: 'jupiter_cloud_cheese_tea', t: 'mixing', ings: ['unbound:jupiter_cloud_cream','#c:foods/cheese','farmersrespite:green_tea_leaves','minecraft:sugar','minecraft:glass_bottle'], cont: '', cnt: 2, fl: '', heat: '', ct: 180, xp: 1.2 },
    { id: 'golden_drop_iced_latte', t: 'mixing', ings: ['unbound:golden_drop','#c:foods/roasted_coffee_beans','unbound:mangrove_milk','unbound:dry_ice','minecraft:glass_bottle'], cont: '', cnt: 2, fl: '', heat: '', ct: 180, xp: 1.2 },
    { id: 'crystalline_lens_prism_punch', t: 'mixing', ings: ['unbound:crystalline_lens','unbound:faceted_berries','unbound:comet_ice','minecraft:sugar','minecraft:glass_bottle'], cont: '', cnt: 2, fl: '', heat: '', ct: 180, xp: 1.2 },
    { id: 'firefruit_ginger_hot_cider', t: 'cooking', ings: ['unbound:firefruit','unbound:hesperid_apple','#c:crops/ginger','minecraft:sugar'], cont: 'minecraft:glass_bottle', cnt: 1, fl: '', heat: '', ct: 180, xp: 1.2 },
    { id: 'sorrowberry_midnight_tea', t: 'filling', ings: ['unbound:sorrowberries'], cont: '', cnt: 1, fl: 'create:tea', heat: '', ct: 180, xp: 1.2 },
    { id: 'faceted_berry_sparkling_tea', t: 'filling', ings: ['unbound:faceted_berries'], cont: '', cnt: 1, fl: 'create:tea', heat: '', ct: 180, xp: 1.2 },
    { id: 'void_frostberry_cold_brew', t: 'mixing', ings: ['unbound_mega:void_frostberry','unbound:dry_ice','farmersrespite:green_tea_leaves','unbound:chorus_honey','minecraft:glass_bottle'], cont: '', cnt: 2, fl: '', heat: '', ct: 220, xp: 1.8 },
    { id: 'zero_g_starfruit_pomelo_sago', t: 'mixing', ings: ['unbound_mega:zero_g_starfruit','#c:fruits/mango','unbound:mangrove_milk','unbound:sea_grapes','minecraft:glass_bottle'], cont: '', cnt: 2, fl: '', heat: '', ct: 220, xp: 1.8 },
    { id: 'hematite_berry_blood_punch', t: 'mixing', ings: ['unbound:hematite_berries','unbound:dry_ice','minecraft:sugar','minecraft:glass_bottle'], cont: '', cnt: 2, fl: '', heat: '', ct: 180, xp: 0.8 },
    { id: 'queen_jelly_nectar_elixir', t: 'mixing', ings: ['unbound:queen_jelly','unbound:honeydew','unbound:comet_ice','minecraft:glass_bottle'], cont: '', cnt: 2, fl: '', heat: '', ct: 220, xp: 1.8 },
    { id: 'rose_salt_lychee_soda', t: 'mixing', ings: ['unbound:rose_salt_crystal','unbound:bubble_fruit','#c:fruits/lemon','unbound:dry_ice','minecraft:glass_bottle'], cont: '', cnt: 2, fl: '', heat: '', ct: 180, xp: 0.8 },
    { id: 'truffle_crab_xiaolongbao', t: 'cooking', ings: ['unbound_mega:mantle_truffle','unbound:crab_meat','unbound:glow_roe','#c:doughs/wheat','#c:crops/ginger'], cont: '', cnt: 2, fl: '', heat: '', ct: 220, xp: 1.8 },
    { id: 'corona_beef_board_noodles', t: 'cooking', ings: ['kubejs:board_noodles','unbound_mega:corona_pepper','unbound:mangrove_brisket','#c:crops/green_onion','#c:foods/soy_sauce'], cont: 'minecraft:bowl', cnt: 1, fl: '', heat: '', ct: 220, xp: 1.8 },
    { id: 'smouldering_mapo_tofu', t: 'cooking', ings: ['#c:foods/tofu','unbound:smouldering_tuber','unbound:prowler_loin','#c:crops/chili_pepper','#c:foods/soy_sauce'], cont: 'minecraft:bowl', cnt: 1, fl: '', heat: '', ct: 180, xp: 1.2 },
    { id: 'rose_salt_mouthwatering_fowl', t: 'cooking', ings: ['unbound:frost_breast','unbound:rose_salt_crystal','#c:crops/chili_pepper','#c:crops/peanut','#c:foods/soy_sauce'], cont: 'minecraft:bowl', cnt: 1, fl: '', heat: '', ct: 180, xp: 1.2 },
    { id: 'sea_grape_suancai_fish', t: 'cooking', ings: ['unbound:storm_fillet','unbound:sea_grapes','farmersdelight:cabbage','#c:crops/chili_pepper','#c:foods/vinegar'], cont: 'minecraft:bowl', cnt: 1, fl: '', heat: '', ct: 180, xp: 1.2 },
    { id: 'amber_kelp_braised_pork', t: 'cooking', ings: ['unbound:beetle_belly','unbound:amber_kelp','#c:foods/soy_sauce','minecraft:sugar','#c:crops/ginger'], cont: 'minecraft:bowl', cnt: 1, fl: '', heat: '', ct: 180, xp: 1.2 },
    { id: 'jupiter_double_skin_milk', t: 'cooking', ings: ['unbound:jupiter_cloud_cream','unbound:mangrove_milk','unbound:shellhen_egg','minecraft:sugar'], cont: 'minecraft:bowl', cnt: 1, fl: '', heat: '', ct: 180, xp: 1.2 },
    { id: 'void_frostberry_tanghulu', t: 'shapeless', ings: ['unbound_mega:void_frostberry','unbound_mega:void_frostberry','minecraft:sugar','minecraft:stick'], cont: '', cnt: 2, fl: '', heat: '', ct: 220, xp: 1.8 },
    { id: 'woolhorn_paomo_bowl', t: 'cooking', ings: ['unbound:woolhorn_mutton','unbound:barley_grains','#c:doughs/wheat','#c:crops/green_onion','unbound:rock_salt'], cont: 'minecraft:bowl', cnt: 1, fl: '', heat: '', ct: 180, xp: 1.2 },
    { id: 'jade_grain_yangzhou_rice', t: 'cooking', ings: ['unbound:jade_grain','unbound:glow_roe','unbound:shellhen_egg','unbound:crab_meat','#c:crops/green_onion'], cont: 'minecraft:bowl', cnt: 1, fl: '', heat: '', ct: 180, xp: 1.2 },
    { id: 'chorus_honey_char_siu_bao', t: 'cooking', ings: ['#c:doughs/wheat','unbound:gnawer_ribs','unbound:chorus_honey','#c:foods/soy_sauce'], cont: '', cnt: 2, fl: '', heat: '', ct: 180, xp: 1.2 },
    { id: 'firefruit_gongbao_haunch', t: 'cooking', ings: ['unbound:hopper_haunch','unbound:firefruit','#c:crops/peanut','#c:crops/cucumber','#c:foods/vinegar'], cont: 'minecraft:bowl', cnt: 1, fl: '', heat: '', ct: 180, xp: 1.2 },
    { id: 'giant_clam_shrimp_dumplings', t: 'cooking', ings: ['unbound:giant_clam','#c:foods/raw_shrimp','#c:flours/wheat','unbound:sea_salt'], cont: '', cnt: 2, fl: '', heat: '', ct: 180, xp: 1.2 },
    { id: 'croaker_hot_dry_noodles', t: 'cooking', ings: ['#c:foods/raw_pasta','unbound:croaker_legs','#c:foods/peanut_butter','#c:crops/green_onion','#c:foods/soy_sauce'], cont: 'minecraft:bowl', cnt: 1, fl: '', heat: '', ct: 180, xp: 1.2 },
    { id: 'hive_cap_dongpo_brisket', t: 'cooking', ings: ['unbound:mangrove_brisket','unbound:hive_cap','unbound:chorus_honey','#c:foods/soy_sauce','#c:crops/ginger'], cont: 'minecraft:bowl', cnt: 1, fl: '', heat: '', ct: 180, xp: 1.2 },
    { id: 'hesperid_gold_buddha_jumps', t: 'cooking', ings: ['unbound:hesperid_gold_fruit','unbound:giant_clam','unbound:crab_claw','unbound:queen_jelly','unbound:glow_cap'], cont: 'minecraft:bowl', cnt: 1, fl: '', heat: '', ct: 220, xp: 1.8 },
    { id: 'compressed_jade_energy_bar', t: 'compacting', ings: ['unbound:jade_grain','unbound:barley_grains','unbound:chorus_honey','#c:crops/peanut'], cont: '', cnt: 2, fl: '', heat: '', ct: 180, xp: 1.2 },
    { id: 'freeze_dried_jovian_icecream', t: 'compacting', ings: ['unbound:jupiter_cloud_cream','unbound:dry_ice','unbound:amberberries','minecraft:sugar'], cont: '', cnt: 2, fl: '', heat: '', ct: 180, xp: 1.2 },
    { id: 'self_heating_fungi_ration', t: 'compacting', ings: ['unbound:furnace_cap','unbound:smouldering_tuber','unbound:belt_slice','unbound:rock_salt','minecraft:bowl'], cont: '', cnt: 1, fl: '', heat: 'heated', ct: 220, xp: 1.8 },
    { id: 'vacuum_salted_jerky_pack', t: 'compacting', ings: ['unbound:prowler_loin','unbound:rose_salt_crystal','unbound:firefruit'], cont: '', cnt: 2, fl: '', heat: 'heated', ct: 180, xp: 1.2 },
    { id: 'zero_g_fruit_squeeze_tube', t: 'mixing', ings: ['unbound:bubble_fruit','unbound:puff_fruit','unbound:honeydew','minecraft:glass_bottle'], cont: '', cnt: 2, fl: '', heat: '', ct: 180, xp: 1.2 },
    { id: 'orbital_electrolyte_gel', t: 'mixing', ings: ['unbound:golden_drop','unbound:whale_salt','unbound:ammonia_crystal','unbound:floater_gel'], cont: '', cnt: 2, fl: '', heat: '', ct: 180, xp: 1.2 },
    { id: 'starship_tactical_bento', t: 'shapeless', ings: ['unbound:jade_grain','unbound:woolhorn_mutton','unbound:shellhen_egg','unbound:opal_cauliflower','unbound:amber_kelp','minecraft:bowl'], cont: '', cnt: 1, fl: '', heat: '', ct: 220, xp: 1.8 },
    { id: 'cryo_nutrient_cube', t: 'compacting', ings: ['unbound:europa_ice','unbound:dusk_millet_grains','unbound:queen_jelly'], cont: '', cnt: 3, fl: '', heat: '', ct: 180, xp: 1.2 },
    { id: 'choco_protein_astro_bar', t: 'filling', ings: ['unbound:grub_meat'], cont: '', cnt: 2, fl: 'create:chocolate', heat: '', ct: 180, xp: 1.2 },
    { id: 'honey_dusk_millet_brick', t: 'filling', ings: ['unbound:dusk_millet_grains'], cont: '', cnt: 2, fl: '#c:honey', heat: '', ct: 180, xp: 1.2 },
    { id: 'corona_thermal_ration', t: 'compacting', ings: ['unbound_mega:corona_pepper','unbound:tassel_grain','unbound:mangrove_brisket','unbound:rose_salt_crystal'], cont: '', cnt: 2, fl: '', heat: 'heated', ct: 220, xp: 1.8 },
    { id: 'starfruit_zero_g_capsule', t: 'mixing', ings: ['unbound_mega:zero_g_starfruit','unbound:floater_gel','unbound:golden_drop','unbound:crystalline_lens'], cont: '', cnt: 2, fl: '', heat: '', ct: 220, xp: 1.8 },
    { id: 'smouldering_tuber_fries', t: 'cooking', ings: ['unbound:smouldering_tuber','unbound:rose_salt_crystal','#c:foods/cooking_oil'], cont: '', cnt: 3, fl: '', heat: '', ct: 180, xp: 0.8 },
    { id: 'rose_salt_star_popcorn', t: 'cooking', ings: ['#c:crops/corn','unbound:rose_salt_crystal','#c:foods/butter'], cont: '', cnt: 3, fl: '', heat: '', ct: 180, xp: 0.8 },
    { id: 'sea_grape_crispy_chips', t: 'shapeless', ings: ['unbound:sea_grapes','unbound:whale_salt','#c:flours/wheat'], cont: '', cnt: 3, fl: '', heat: '', ct: 180, xp: 0.8 },
    { id: 'amber_kelp_crispy_roll', t: 'shapeless', ings: ['unbound:amber_kelp','unbound:sea_salt','minecraft:sugar'], cont: '', cnt: 3, fl: '', heat: '', ct: 180, xp: 0.8 },
    { id: 'shellhen_egg_crispy_roll', t: 'cooking', ings: ['unbound:shellhen_egg','#c:flours/wheat','#c:foods/butter','minecraft:sugar'], cont: '', cnt: 3, fl: '', heat: '', ct: 180, xp: 0.8 },
    { id: 'sprat_roe_prawn_crackers', t: 'cooking', ings: ['unbound:sprat_roe','#c:flours/wheat','#c:foods/cooking_oil','unbound:sea_salt'], cont: '', cnt: 3, fl: '', heat: '', ct: 180, xp: 0.8 },
    { id: 'sour_berry_fruit_leather', t: 'compacting', ings: ['unbound:sour_berries','unbound:sour_berries','minecraft:sugar'], cont: '', cnt: 3, fl: '', heat: '', ct: 180, xp: 0.8 },
    { id: 'roasted_mushball_skewer', t: 'shapeless', ings: ['unbound:mushball','unbound:mushball','unbound:rock_salt','minecraft:stick'], cont: '', cnt: 2, fl: '', heat: '', ct: 180, xp: 0.8 },
    { id: 'honeydew_puff_balls', t: 'shapeless', ings: ['unbound:puff_fruit','unbound:honeydew','minecraft:sugar'], cont: '', cnt: 3, fl: '', heat: '', ct: 180, xp: 0.8 },
    { id: 'warmroot_sweet_chips', t: 'cooking', ings: ['unbound:warmroot_tuber','unbound:chorus_honey','unbound:sea_salt'], cont: '', cnt: 3, fl: '', heat: '', ct: 180, xp: 0.8 },
    { id: 'dyson_flare_buddha_pot', t: 'cooking', ings: ['unbound_mega:corona_pepper','unbound_mega:mantle_truffle','unbound:hesperid_gold_fruit','unbound:giant_clam','unbound:queen_jelly'], cont: 'minecraft:bowl', cnt: 1, fl: '', heat: '', ct: 240, xp: 2.5 },
    { id: 'mantle_truffle_galaxy_sashimi', t: 'shapeless', ings: ['unbound_mega:mantle_truffle','unbound:europa_ice','unbound:fugu','unbound:giant_clam','unbound:glow_roe','unbound:whale_amber'], cont: '', cnt: 1, fl: '', heat: '', ct: 240, xp: 2.5 },
    { id: 'void_frost_celestial_tower', t: 'shapeless', ings: ['unbound_mega:void_frostberry','unbound_mega:zero_g_starfruit','unbound:jupiter_cloud_cream','unbound:queen_jelly','unbound:chorus_honey','unbound:condensed_void'], cont: '', cnt: 1, fl: '', heat: '', ct: 240, xp: 2.5 },
    { id: 'zero_g_starfruit_cold_feast', t: 'shapeless', ings: ['unbound_mega:zero_g_starfruit','unbound:comet_ice','unbound:hesperid_gold_fruit','unbound:sea_grapes','unbound:honeydew','unbound:sky_ambergris'], cont: '', cnt: 1, fl: '', heat: '', ct: 240, xp: 2.5 },
    { id: 'star_core_ambergris_elixir', t: 'cooking', ings: ['unbound:fallen_star_core','unbound:sky_ambergris','unbound:jupiter_cloud_amber','unbound_mega:void_frostberry','unbound:golden_drop'], cont: 'minecraft:bowl', cnt: 1, fl: '', heat: '', ct: 240, xp: 2.5 },
    { id: 'ringworld_century_banquet', t: 'shapeless', ings: ['unbound_mega:zero_g_starfruit','unbound_mega:mantle_truffle','unbound:woolhorn_mutton','unbound:jade_grain','unbound:opal_cauliflower','unbound:hesperid_gold_fruit'], cont: '', cnt: 1, fl: '', heat: '', ct: 240, xp: 2.5 },
    { id: 'milky_way_nine_grid_bento', t: 'shapeless', ings: ['unbound_mega:zero_g_starfruit','unbound_mega:corona_pepper','unbound_mega:mantle_truffle','unbound_mega:void_frostberry','unbound:crab_claw','unbound:glow_roe','unbound:prowler_loin','unbound:jade_grain','minecraft:bowl'], cont: '', cnt: 1, fl: '', heat: '', ct: 240, xp: 2.5 },
    { id: 'unbound_cosmos_ultimate_feast', t: 'shapeless', ings: ['unbound_mega:zero_g_starfruit','unbound_mega:corona_pepper','unbound_mega:mantle_truffle','unbound_mega:void_frostberry','unbound:fallen_star_core','unbound:condensed_void','unbound:hesperid_gold_fruit','unbound:sky_ambergris','unbound:queen_jelly'], cont: '', cnt: 1, fl: '', heat: '', ct: 240, xp: 2.5 },
  ]

  RECIPES.forEach(r => {
    const outId = 'kubejs:' + r.id
    if (!Item.exists(outId) || !allItemsExist(r.ings) || (r.cont && !Item.exists(r.cont))) {
      console.warn('[UnboundAlienCuisine] Skipped missing item in recipe: ' + r.id)
      skipped++
      return
    }
    const rid = 'unbound:alien_cuisine/' + r.id
    if (r.t === 'cooking') {
      const obj = {
        type: 'farmersdelight:cooking',
        cookingtime: r.ct,
        experience: r.xp,
        ingredients: r.ings.map(toIng),
        result: { id: outId, count: r.cnt }
      }
      if (r.cont) obj.container = { id: r.cont, count: 1 }
      event.custom(obj).id(rid)
    } else if (r.t === 'cutting') {
      event.custom({
        type: 'farmersdelight:cutting',
        ingredients: [toIng(r.ings[0])],
        result: [{ item: { id: outId, count: r.cnt } }],
        tool: [{ type: 'farmersdelight:item_ability', action: 'knife_dig' }, { tag: 'c:tools/knife' }]
      }).id(rid)
    } else if (r.t === 'mixing' || r.t === 'compacting') {
      const obj = {
        type: 'create:' + r.t,
        ingredients: r.ings.map(toIng),
        results: [{ id: outId, count: r.cnt }]
      }
      if (r.heat) obj.heat_requirement = r.heat
      event.custom(obj).id(rid)
    } else if (r.t === 'filling') {
      const fluidIng = r.fl.startsWith('#') ? { type: 'neoforge:tag', amount: 250, tag: r.fl.slice(1) } : { type: 'neoforge:single', amount: 250, fluid: r.fl }
      event.custom({
        type: 'create:filling',
        ingredients: [toIng(r.ings[0]), fluidIng],
        results: [{ id: outId, count: r.cnt }]
      }).id(rid)
    } else {
      event.shapeless(r.cnt + 'x ' + outId, r.ings).id(rid)
    }
    registered++
  })
  console.info('[UnboundAlienCuisine] Registered ' + registered + ' alien cuisine recipes (skipped: ' + skipped + ')')
})
