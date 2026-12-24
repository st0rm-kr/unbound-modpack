// UNBOUND · 全包 295 Mod 重复原料/作物/水果/乳品/海鲜/肉类/金属纯标签统一（与 ItemUnification.java 同步）
// 纯粹通过「全量共享标签（含各模组私有标签）+ 配方输入/输出预重写 + 全局掉落重定向 + JEI 去重」直接互通，
// 彻底取消丑陋的工作台 1:1 转换配方——任意模组配方直接吃统一标签，无需手动转换即可跨模组无缝使用。
const UNIFY_GROUPS = [
  { tags: ['c:doughs/wheat', 'c:doughs', 'c:foods/dough', 'c:foods/doughs', 'c:foods/wheat_dough', 'c:foods/dough/wheat', 'cookingforblockheads:ingredients', 'c:dough', 'c:foods', 'refurbished_furniture:food', 'bakery:dough', 'farm_and_charm:dough'], canonical: 'farmersdelight:wheat_dough', duplicates: ['create:dough', 'refurbished_furniture:dough', 'farm_and_charm:dough'] },
  { tags: ['c:doughs/sweet', 'c:doughs'], canonical: 'bakery:sweet_dough', duplicates: ['bakeries:sweet_dough'] },
  { tags: ['c:flours/wheat', 'c:flours', 'c:flour', 'c:foods/flour', 'c:foods/wheat_flour', 'c:flour/wheat', 'bakery:flour', 'create:upright_on_belt', 'refurbished_furniture:food', 'farm_and_charm:flour'], canonical: 'create:wheat_flour', duplicates: ['hearthandharvest:flour', 'refurbished_furniture:wheat_flour', 'bakeries:flour', 'bountifulfares:flour', 'farm_and_charm:flour', 'gan_delight_reborn:flour', 'kaleidoscope_cookery:flour'] },
  { tags: ['c:salts', 'c:dusts/salt', 'c:foods/salt', 'c:salt', 'refurbished_furniture:food', 'pamhc2foodcore:saltitem'], canonical: 'hearthandharvest:salt', duplicates: ['culturaldelights:salt', 'hybrid_delights:salt', 'refurbished_furniture:sea_salt', 'bakeries:salt', 'expandeddelight:salt', 'gan_delight_reborn:salt', 'kaleidoscope_chinesefood:salt', 'ratatouille:salt', 'vintagedelight:salt', 'vintagedelight:salt_dust', 'meadow:alpine_salt'] },
  { tags: ['c:storage_blocks/salt'], canonical: 'hearthandharvest:salt_block', duplicates: ['culturaldelights:salt_block', 'vintagedelight:salt_block'] },
  { tags: ['c:buckets/salt', 'kaleidoscope_cookery:bucket_container'], canonical: 'vintagedelight:salt_bucket', duplicates: ['kaleidoscope_chinesefood:salt_bucket'] },
  { tags: ['c:foods/butter', 'c:butter', 'c:butters', 'c:foods', 'farm_and_charm:butter'], canonical: 'hearthandharvest:butter', duplicates: ['culturaldelights:butter', 'create_biotech:butter', 'farm_and_charm:butter', 'youkaishomecoming:butter', 'bakeries:butter_cube'] },
  { tags: ['c:foods/cheese', 'c:cheese', 'c:cheeses', 'c:foods/cheeses', 'brewinandchewin:foods/cheese_wedge', 'culturaldelights:cheese_wedges', 'displaydelight:small_plate_displayable', 'refurbished_furniture:food', 'diet:proteins', 'candlelight:cheeses'], canonical: 'hearthandharvest:cheese_slice', duplicates: ['culturaldelights:cheese_wedge', 'refurbished_furniture:cheese', 'expandeddelight:cheese_slice', 'meadow:cheese_slice', 'vintagedelight:cheese_slice', 'bakeries:cheese_cube'] },
  { tags: ['c:foods/cheese_wheel', 'brewinandchewin:cheese_wheels/ripe', 'c:foods/edible_when_placed', 'create:upright_on_belt', 'meadow:cheese_wheels'], canonical: 'hearthandharvest:cheese_wheel', duplicates: ['culturaldelights:cheese_wheel', 'expandeddelight:cheese_wheel', 'meadow:cheese_wheel', 'vintagedelight:cheese_wheel'] },
  { tags: ['c:foods/goat_cheese', 'c:cheese', 'c:cheeses'], canonical: 'hearthandharvest:goat_cheese_slice', duplicates: ['expandeddelight:goat_cheese_slice', 'meadow:goat_cheese_slice'] },
  { tags: ['c:foods/goat_cheese_wheel', 'c:foods/edible_when_placed', 'create:upright_on_belt', 'meadow:cheese_wheels'], canonical: 'hearthandharvest:goat_cheese_wheel', duplicates: ['expandeddelight:goat_cheese_wheel', 'meadow:goat_cheese_wheel'] },
  { tags: ['c:foods/milk_bottle', 'c:drinks/milk', 'c:milk/milk_bottle', 'c:foods/milk', 'c:milk', 'c:milks', 'bakery:milk', 'farm_and_charm:milk', 'herbalbrews:is_milk'], canonical: 'farmersdelight:milk_bottle', duplicates: ['neapolitan:milk_bottle'] },
  { tags: ['c:foods/goat_milk_bottle', 'c:foods/milk', 'create:upright_on_belt', 'toughasnails:drinks'], canonical: 'hearthandharvest:goat_milk_bottle', duplicates: ['expandeddelight:goat_milk_bottle'] },
  { tags: ['c:foods/cooking_oil', 'c:cooking_oil', 'c:cooking_oils', 'c:oils', 'create:upright_on_belt', 'rusticdelight:cooking_oil', 'c:plantoil', 'gan_delight_reborn:soyaoil'], canonical: 'hearthandharvest:cooking_oil', duplicates: ['culturaldelights:cooking_oil', 'rusticdelight:cooking_oil', 'hybrid_delights:sunflower_oil', 'bakeries:olive_oil'] },
  { tags: ['c:foods/vinegar', 'c:vinegar', 'c:vinegars', 'create:upright_on_belt'], canonical: 'culturaldelights:vinegar', duplicates: ['dumplings_delight:vinegar', 'gan_delight_reborn:vinegar', 'kaleidoscope_tavern:vinegar', 'vintagedelight:vinegar_bottle'] },
  { tags: ['c:foods/soy_sauce', 'c:soy_sauce'], canonical: 'youkaishomecoming:soy_sauce_bottle', duplicates: ['gan_delight_reborn:soy_sauce'] },
  { tags: ['c:foods/fish_sauce', 'create:upright_on_belt'], canonical: 'ubesdelight:fish_sauce_bottle', duplicates: ['muffins_thaidelight:fish_sauce_bottle'] },
  { tags: ['c:foods/chocolate', 'c:chocolates', 'c:chocolate', 'c:foods', 'c:foods/candy', 'c:foods/chocolate_bar', 'supplementaries:chocolate_bars', 'bakery:chocolate', 'candlelight:chocolate'], canonical: 'create:bar_of_chocolate', duplicates: ['hearthandharvest:chocolate_bar', 'neapolitan:chocolate_bar'] },
  { tags: ['c:foods/cocoa_powder'], canonical: 'ratatouille:cocoa_powder', duplicates: ['bakeries:cocoa_powder'] },
  { tags: ['c:foods/batter'], canonical: 'hearthandharvest:batter', duplicates: ['rusticdelight:batter'] },
  { tags: ['c:foods/cake_base', 'ratatouille:compostable_items_1to1'], canonical: 'createaddition:cake_base', duplicates: ['bakeries:cake_base', 'ratatouille:cake_base'] },
  { tags: ['c:foods/yeast'], canonical: 'farm_and_charm:yeast', duplicates: ['gan_delight_reborn:yeast'] },
  { tags: ['c:foods/ice_cubes'], canonical: 'neapolitan:ice_cubes', duplicates: ['bakeries:ice_cubes'] },
  { tags: ['c:foods/peanut_butter'], canonical: 'hearthandharvest:peanut_butter', duplicates: ['expandeddelight:peanut_butter'] },
  { tags: ['c:foods/cinnamon', 'c:dusts/cinnamon'], canonical: 'culturaldelights:cinnamon', duplicates: ['expandeddelight:cinnamon'] },
  { tags: ['c:foods/tofu', 'c:tofu', 'culturaldelights:full_meats', 'farmersdelight:cabbage_roll_ingredients'], canonical: 'youkaishomecoming:tofu', duplicates: ['culturaldelights:tofu', 'gan_delight_reborn:tofu'] },
  { tags: ['c:foods/brine'], canonical: 'hearthandharvest:brine_bottle', duplicates: ['hybrid_delights:brine_bottle'] },
  { tags: ['c:buckets/brine'], canonical: 'hearthandharvest:brine_bucket', duplicates: ['hybrid_aquatic:brine_bucket'] },
  { tags: ['c:foods/pepper_powder'], canonical: 'mynethersdelight:pepper_powder', duplicates: ['barbequesdelight:pepper_powder'] },
  { tags: ['c:foods/bread_slice', 'c:bread_slices', 'c:foods/bread_slices', 'c:bread_slices/wheat', 'someassemblyrequired:sandwich_bread', 'refurbished_furniture:food'], canonical: 'mynethersdelight:slices_of_bread', duplicates: ['refurbished_furniture:bread_slice', 'moredelight:bread_slice'] },
  { tags: ['c:foods/raw_pasta', 'c:foods', 'c:pasta', 'c:foods/pasta', 'farm_and_charm:pasta'], canonical: 'farmersdelight:raw_pasta', duplicates: ['farm_and_charm:raw_pasta'] },
  { tags: ['c:foods/cooked_rice', 'kaleidoscope_cookery:meals'], canonical: 'farmersdelight:cooked_rice', duplicates: ['kaleidoscope_cookery:cooked_rice'] },
  { tags: ['c:foods/fried_egg', 'c:foods/cooked_eggs', 'kaleidoscope_cookery:meals', 'c:foods', 'c:foods/cooked_egg', 'naturalistfeast:recipe_cooked_eggs'], canonical: 'farmersdelight:fried_egg', duplicates: ['cuisinedelight:fried_egg', 'kaleidoscope_cookery:fried_egg', 'bountifulfares:cooked_egg', 'naturalist:cooked_egg'] },
  { tags: ['c:foods/salted_egg'], canonical: 'kaleidoscope_chinesefood:salted_egg', duplicates: ['gan_delight_reborn:salted_egg'] },
  { tags: ['c:foods/century_egg', 'diet:proteins'], canonical: 'kaleidoscope_chinesefood:century_egg', duplicates: ['vintagedelight:century_egg'] },
  { tags: ['c:foods/water_cup', 'bountifulfares:fermentation_water_sources'], canonical: 'minersdelight:water_cup', duplicates: ['bountifulfares:water_cup'] },
  { tags: ['c:crops/corn', 'c:vegetables/corn', 'c:grains/corn', 'c:foods/corn', 'c:corn', 'c:crops/maize', 'c:crops', 'c:foods/vegetable', 'minecraft:cow_food', 'minecraft:goat_food', 'minecraft:horse_food', 'minecraft:pig_food', 'minecraft:sheep_food', 'c:crops/grain', 'c:foods/vegetables', 'c:grain/corn', 'minecraft:chicken_food', 'minecraft:parrot_food', 'sereneseasons:autumn_crops', 'sereneseasons:summer_crops', 'c:animal_foods', 'c:foods', 'minecraft:llama_food', 'c:grain', 'c:vegetables', 'diet:grains', 'diet:vegetables', 'farm_and_charm:corn'], canonical: 'culturaldelights:corn_cob', duplicates: ['hearthandharvest:corn', 'corn_delight:corn', 'farm_and_charm:corn', 'bountifulfares:maize'] },
  { tags: ['c:seeds/corn', 'c:seeds/maize', 'c:crops', 'c:seeds', 'minecraft:chicken_food', 'minecraft:parrot_food', 'minecraft:villager_plantable_seeds', 'minecraft:cow_food', 'minecraft:goat_food', 'minecraft:horse_food', 'minecraft:pig_food', 'minecraft:sheep_food', 'sereneseasons:autumn_crops', 'sereneseasons:summer_crops', 'c:animal_foods', 'hearthandharvest:crow_food', 'hearthandharvest:crow_tempt_items'], canonical: 'culturaldelights:corn_kernels', duplicates: ['hearthandharvest:corn_kernels', 'corn_delight:corn_seeds', 'farm_and_charm:kernels', 'bountifulfares:maize_seeds'] },
  { tags: ['c:crops/tomato', 'c:vegetables/tomato', 'c:foods/tomato', 'c:tomatoes', 'c:foods/vegetables', 'c:foods', 'c:foods/vegetable', 'c:vegetables', 'diet:vegetables', 'farm_and_charm:tomato', 'naturalistfeast:recipe_tomatoes'], canonical: 'farmersdelight:tomato', duplicates: ['bakeries:tomato', 'farm_and_charm:tomato', 'kaleidoscope_cookery:tomato'] },
  { tags: ['c:seeds/tomato', 'c:seeds', 'minecraft:villager_plantable_seeds', 'minecraft:chicken_food', 'sereneseasons:summer_crops', 'sereneseasons:autumn_crops'], canonical: 'farmersdelight:tomato_seeds', duplicates: ['farm_and_charm:tomato_seeds', 'kaleidoscope_cookery:tomato_seed'] },
  { tags: ['c:foods/rotten_tomato', 'c:foods', 'c:foods/food_poisoning'], canonical: 'farmersdelight:rotten_tomato', duplicates: ['farm_and_charm:rotten_tomato'] },
  { tags: ['c:crops/onion', 'c:vegetables/onion', 'c:foods/onion', 'c:onions', 'c:foods', 'c:foods/vegetable', 'c:seeds', 'c:vegetables', 'diet:vegetables', 'minecraft:villager_plantable_seeds', 'farm_and_charm:onion', 'naturalistfeast:recipe_onions'], canonical: 'farmersdelight:onion', duplicates: ['farm_and_charm:onion'] },
  { tags: ['c:crops/rice', 'c:grains/rice', 'c:rice', 'diet:grains', 'c:seeds/rice', 'c:grain/rice', 'c:seeds', 'minecraft:chicken_food', 'sereneseasons:summer_crops', 'sereneseasons:autumn_crops', 'kaleidoscope_chinesefood:douzhi'], canonical: 'farmersdelight:rice', duplicates: ['kaleidoscope_cookery:rice'] },
  { tags: ['c:crops/rice_panicle', 'diet:grains'], canonical: 'farmersdelight:rice_panicle', duplicates: ['kaleidoscope_cookery:rice_panicle'] },
  { tags: ['c:crops/cucumber', 'c:vegetables/cucumber', 'c:foods/cucumber', 'c:crops', 'c:foods/vegetable/cucumber', 'c:foods/vegetable', 'c:foods/vegetables/cucumber', 'c:foods/vegetables', 'c:vegetables', 'createaddition:plant_foods', 'diet:vegetables', 'culturaldelights:cucumbers'], canonical: 'culturaldelights:cucumber', duplicates: ['vintagedelight:cucumber', 'gan_delight_reborn:cucumber'] },
  { tags: ['c:seeds/cucumber', 'c:seeds', 'sereneseasons:spring_crops', 'sereneseasons:summer_crops'], canonical: 'culturaldelights:cucumber_seeds', duplicates: ['vintagedelight:cucumber_seeds'] },
  { tags: ['c:crops/eggplant', 'c:vegetables/eggplant', 'c:foods/eggplant', 'c:foods/vegetable', 'minecraft:pig_food', 'c:crops', 'c:vegetables', 'culturaldelights:all_eggplants'], canonical: 'culturaldelights:eggplant', duplicates: ['dumplings_delight:eggplant', 'kaleidoscope_chinesefood:eggplant'] },
  { tags: ['c:seeds/eggplant', 'c:seeds', 'minecraft:chicken_food', 'minecraft:villager_plantable_seeds', 'sereneseasons:summer_crops'], canonical: 'culturaldelights:eggplant_seeds', duplicates: ['dumplings_delight:eggplant_seeds', 'kaleidoscope_chinesefood:eggplant_seed'] },
  { tags: ['c:crops/lettuce', 'c:vegetables/lettuce', 'c:salad_ingredients', 'c:foods', 'c:foods/vegetable', 'c:vegetables', 'diet:vegetables'], canonical: 'kaleidoscope_cookery:lettuce', duplicates: ['farm_and_charm:lettuce'] },
  { tags: ['c:seeds/lettuce', 'c:seeds', 'minecraft:villager_plantable_seeds'], canonical: 'kaleidoscope_cookery:lettuce_seed', duplicates: ['farm_and_charm:lettuce_seeds'] },
  { tags: ['c:crops/celery'], canonical: 'dumplings_delight:celery', duplicates: ['gan_delight_reborn:celery'] },
  { tags: ['c:crops/garlic', 'unbound:whole_garlic', 'c:vegetables/garlic', 'c:foods/garlic', 'c:foods', 'minecraft:pig_food', 'minecraft:villager_plantable_seeds', 'sereneseasons:autumn_crops', 'sereneseasons:summer_crops'], canonical: 'dumplings_delight:garlic', duplicates: ['ubesdelight:garlic', 'gan_delight_reborn:garlic'] },
  { tags: ['c:crops/ginger', 'unbound:whole_ginger', 'c:vegetables/ginger', 'c:foods/ginger'], canonical: 'ubesdelight:ginger', duplicates: ['gan_delight_reborn:ginger'] },
  { tags: ['c:crops/chili_pepper', 'c:vegetables/chili', 'c:foods/chili', 'c:crops/chili', 'c:crops/pepper', 'c:foods/chili_pepper', 'minecraft:pig_food', 'c:crops/chilipepper', 'c:foods/vegetables/chili_pepper', 'c:foods/vegetable/chili_pepper'], canonical: 'kaleidoscope_cookery:red_chili', duplicates: ['expandeddelight:chili_pepper'] },
  { tags: ['c:seeds/chili_pepper', 'c:seeds', 'minecraft:chicken_food', 'minecraft:parrot_food', 'sereneseasons:summer_crops'], canonical: 'kaleidoscope_cookery:chili_seed', duplicates: ['expandeddelight:chili_pepper_seeds'] },
  { tags: ['c:crops/green_onion', 'c:vegetables/green_onion', 'c:crops/scallion', 'c:crops/greenonion'], canonical: 'dumplings_delight:greenonion', duplicates: ['gan_delight_reborn:scallion'] },
  { tags: ['c:crops/peanut', 'c:nuts/peanut', 'c:foods/peanut', 'sereneseasons:spring_crops', 'c:crops', 'c:foods/protein/peanut', 'c:foods/protein', 'c:foods/proteins', 'c:foods/vegetable/peanut', 'c:foods/vegetable', 'c:foods/vegetables/peanut', 'c:foods/vegetables', 'c:seeds/peanut', 'c:seeds', 'c:vegetables/peanut', 'c:vegetables', 'createaddition:plant_foods', 'diet:proteins', 'sereneseasons:autumn_crops', 'sereneseasons:winter_crops'], canonical: 'hearthandharvest:peanut', duplicates: ['expandeddelight:peanut', 'vintagedelight:peanut', 'gan_delight_reborn:peanut'] },
  { tags: ['c:crops/oat', 'c:grains/oat', 'c:oats', 'c:grain', 'c:grains/oats', 'diet:grains', 'farm_and_charm:oat'], canonical: 'vintagedelight:oat', duplicates: ['farm_and_charm:oat'] },
  { tags: ['c:seeds/oat', 'c:seeds', 'minecraft:villager_plantable_seeds'], canonical: 'vintagedelight:oat_seeds', duplicates: ['farm_and_charm:oat_seeds'] },
  { tags: ['c:crops/taro'], canonical: 'bakeries:taro', duplicates: ['gan_delight_reborn:taro'] },
  { tags: ['c:foods/cooked_taro'], canonical: 'bakeries:cooked_taro', duplicates: ['gan_delight_reborn:cooked_taro'] },
  { tags: ['c:crops/cotton'], canonical: 'hearthandharvest:cotton', duplicates: ['rusticdelight:cotton_boll'] },
  { tags: ['c:seeds/cotton', 'minecraft:chicken_food', 'minecraft:parrot_food', 'minecraft:villager_plantable_seeds', 'rusticdelight:cooking_oil_ingredients', 'sereneseasons:spring_crops', 'sereneseasons:summer_crops'], canonical: 'hearthandharvest:cotton_seeds', duplicates: ['rusticdelight:cotton_seeds'] },
  { tags: ['c:fruits/coconut', 'c:crops/coconut', 'c:foods/coconut', 'c:coconuts', 'sereneseasons:summer_crops', 'neoforge:crops/coconut'], canonical: 'crabbersdelight:coconut', duplicates: ['beachparty:coconut', 'bountifulfares:coconut', 'muffins_thaidelight:coconut'] },
  { tags: ['c:foods/coconut_milk', 'c:drinks/milk', 'c:drinks', 'c:foods', 'displaydelight:displayable', 'create:upright_on_belt'], canonical: 'bountifulfares:coconut_milk_bottle', duplicates: ['muffins_thaidelight:coconut_milk_bottle', 'crabbersdelight:coconut_milk'] },
  { tags: ['c:fruits/lemon', 'c:crops/lemon', 'c:foods/lemon', 'c:foods/fruit', 'c:foods/lemons', 'minecraft:horse_food', 'c:foods/fruits/lemon'], canonical: 'fruitsdelight:lemon', duplicates: ['bountifulfares:lemon', 'culturaldelights:lemon'] },
  { tags: ['c:fruits/orange', 'c:crops/orange', 'c:foods/orange', 'c:foods/fruit', 'c:foods/oranges', 'minecraft:horse_food', 'c:foods/fruits/orange', 'forge:fruits/orange'], canonical: 'fruitsdelight:orange', duplicates: ['bountifulfares:orange'] },
  { tags: ['c:fruits/mango', 'c:crops/mango', 'c:foods/mango', 'c:foods/fruits/mango'], canonical: 'fruitsdelight:mango', duplicates: ['muffins_thaidelight:mango'] },
  { tags: ['c:fruits/durian', 'c:crops/durian', 'c:foods/durian'], canonical: 'fruitsdelight:durian', duplicates: ['muffins_thaidelight:durian'] },
  { tags: ['c:fruits/cherry', 'c:crops/cherry', 'c:foods/cherry', 'c:crops', 'c:foods/berry', 'c:foods/fruit', 'c:foods'], canonical: 'vinery:cherry', duplicates: ['hearthandharvest:cherry'] },
  { tags: ['c:fruits/blueberry', 'c:crops/blueberry', 'c:foods/blueberry', 'c:berries/blueberry', 'c:crops', 'c:foods/berry', 'c:foods/fruit', 'c:foods', 'minecraft:fox_food', 'sereneseasons:spring_crops', 'sereneseasons:summer_crops', 'c:foods/fruits/blueberry', 'c:fruits/blueberries', 'c:foods/blueberries'], canonical: 'fruitsdelight:blueberry', duplicates: ['hearthandharvest:blueberries'] },
  { tags: ['c:fruits/cranberry', 'c:crops/cranberry', 'c:foods/cranberry', 'c:berries/cranberry', 'c:foods/berry', 'minecraft:fox_food', 'sereneseasons:autumn_crops', 'c:foods/fruits/cranberry'], canonical: 'fruitsdelight:cranberry', duplicates: ['expandeddelight:cranberries'] },
  { tags: ['c:fruits/strawberry', 'c:crops/strawberry', 'c:foods/strawberry', 'c:berries/strawberry', 'c:foods', 'c:foods/berry', 'c:strawberries', 'c:strawberry', 'diet:fruits', 'diet:vegetables', 'farm_and_charm:strawberry', 'c:foods/strawberries', 'c:fruits/strawberries', 'neoforge:fruits/strawberry'], canonical: 'neapolitan:strawberries', duplicates: ['farm_and_charm:strawberry'] },
  { tags: ['c:seeds/strawberry', 'c:seeds', 'minecraft:villager_plantable_seeds'], canonical: 'neapolitan:strawberry_pips', duplicates: ['farm_and_charm:strawberry_seeds'] },
  { tags: ['c:fruits/red_grape', 'c:crops/grape', 'c:fruits/grape', 'c:foods/grape', 'c:crops', 'c:foods/berry', 'c:foods/fruit', 'c:foods', 'hearthandharvest:trellis_plantable', 'minecraft:villager_plantable_seeds', 'sereneseasons:autumn_crops', 'sereneseasons:summer_crops', 'c:fruits/grapes', 'diet:fruits', 'c:foods/grapes'], canonical: 'vinery:red_grape', duplicates: ['hearthandharvest:red_grapes', 'kaleidoscope_tavern:grape'] },
  { tags: ['c:crops/coffee_beans', 'c:coffee_beans', 'c:foods/coffee_beans', 'c:seeds/coffeebean', 'c:seeds', 'c:crops/coffee', 'c:seeds/coffee', 'c:seeds/coffee_beans', 'minecraft:villager_plantable_seeds', 'rusticdelight:coffee_ingredients', 'sereneseasons:autumn_crops', 'sereneseasons:summer_crops'], canonical: 'farmersrespite:coffee_beans', duplicates: ['createcafe:coffee_beans', 'herbalbrews:coffee_beans', 'rusticdelight:coffee_beans', 'youkaishomecoming:coffee_beans'] },
  { tags: ['c:crops/coffee_berries', 'c:fruits/coffee'], canonical: 'farmersrespite:coffee_berries', duplicates: ['youkaishomecoming:coffee_berries'] },
  { tags: ['c:foods/roasted_coffee_beans'], canonical: 'rusticdelight:roasted_coffee_beans', duplicates: ['createcafe:roasted_coffee_beans'] },
  { tags: ['c:seeds/tea', 'c:seeds'], canonical: 'farmersrespite:tea_seeds', duplicates: ['youkaishomecoming:tea_seeds'] },
  { tags: ['c:foods/raw_bacon', 'c:foods/raw_pork', 'c:foods/bacon', 'minecraft:meat', 'c:foods', 'c:foods/raw_meat', 'c:raw_bacon', 'diet:proteins', 'origins:meat', 'farm_and_charm:raw_bacon'], canonical: 'farmersdelight:bacon', duplicates: ['farm_and_charm:bacon', 'gan_delight_reborn:bacon'] },
  // FarmAndCharmJEIPlugin hides every member of campfire_meats and its campfire recipes.
  { tags: ['c:foods/cooked_bacon'], canonical: 'farmersdelight:cooked_bacon', duplicates: ['farm_and_charm:cooked_bacon'] },
  { tags: ['c:foods/minced_beef', 'c:foods', 'c:foods/raw_meat', 'c:raw_beef', 'diet:proteins', 'origins:meat'], canonical: 'farmersdelight:minced_beef', duplicates: ['farm_and_charm:minced_beef'] },
  { tags: ['c:foods/raw_sausage', 'c:sausage/raw', 'ratatouille:compostable_items_1to1'], canonical: 'hearthandharvest:raw_sausage', duplicates: ['culturaldelights:raw_sausage', 'ratatouille:raw_sausage', 'butchercraft:sausage'] },
  { tags: ['c:foods/cooked_sausage', 'c:sausage/cooked', 'ratatouille:compostable_items_1to1'], canonical: 'hearthandharvest:cooked_sausage', duplicates: ['culturaldelights:cooked_sausage', 'butchercraft:cooked_sausage', 'ratatouille:sausage'] },
  { tags: ['c:foods/jerky', 'c:foods', 'origins:meat'], canonical: 'hearthandharvest:jerky', duplicates: ['brewinandchewin:jerky'] },
  { tags: ['c:foods/cooked_duck', 'minecraft:meat'], canonical: 'naturalist:cooked_duck', duplicates: ['gan_delight_reborn:cooked_duck'] },
  { tags: ['c:foods/fat'], canonical: 'butchercraft:fat', duplicates: ['naturalist:fat'] },
  { tags: ['c:foods/lard', 'c:lard', 'c:oils/lard', 'kaleidoscope_cookery:oil', 'kaleidoscope_cookery:cookery_mod_items'], canonical: 'butchercraft:lard', duplicates: ['kaleidoscope_cookery:oil'] },
  { tags: ['c:foods/tripe', 'minecraft:meat'], canonical: 'butchercraft:tripe', duplicates: ['gan_delight_reborn:tripe'] },
  { tags: ['c:foods/raw_crab', 'c:foods/raw_fish', 'c:foods/raw_fishes', 'hybrid_aquatic:crustacean_meat', 'c:foods/raw_meat', 'minecraft:meat', 'naturalistfeast:alfredo_seafood'], canonical: 'crabbersdelight:crab', duplicates: ['hybrid_aquatic:raw_crab', 'naturalist:crab', 'naturalist:crab_meat'] },
  { tags: ['c:foods/cooked_crab', 'c:foods/cooked_fish', 'c:foods/cooked_fishes', 'hybrid_aquatic:crustacean_meat', 'c:foods/cooked_meat', 'minecraft:meat'], canonical: 'crabbersdelight:cooked_crab', duplicates: ['hybrid_aquatic:cooked_crab', 'naturalist:cooked_crab_meat'] },
  { tags: ['c:foods/raw_shrimp', 'minecraft:meat', 'c:foods/raw_fish', 'c:foods/raw_fishes', 'hybrid_aquatic:crustacean_meat'], canonical: 'crabbersdelight:shrimp', duplicates: ['hybrid_aquatic:raw_shrimp', 'gan_delight_reborn:shrimp'] },
  { tags: ['c:foods/cooked_shrimp', 'c:foods/cooked_fish', 'c:foods/cooked_fishes', 'hybrid_aquatic:crustacean_meat'], canonical: 'crabbersdelight:cooked_shrimp', duplicates: ['hybrid_aquatic:cooked_shrimp'] },
  { tags: ['c:foods/raw_clam', 'c:foods/raw_meat', 'minecraft:meat', 'naturalistfeast:alfredo_seafood'], canonical: 'crabbersdelight:raw_clam_meat', duplicates: ['naturalist:clam_meat'] },
  { tags: ['c:foods/cooked_clam', 'c:foods/cooked_meat', 'minecraft:meat'], canonical: 'crabbersdelight:cooked_clam_meat', duplicates: ['naturalist:cooked_clam_meat', 'hybrid_aquatic:cooked_clam'] },
  { tags: ['c:foods/raw_pufferfish_slice'], canonical: 'crabbersdelight:pufferfish_slice', duplicates: ['hybrid_delights:pufferfish_slice'] },
  { tags: ['c:foods/cooked_pufferfish_slice'], canonical: 'crabbersdelight:cooked_pufferfish_slice', duplicates: ['hybrid_delights:cooked_pufferfish_slice'] },
  { tags: ['c:foods/raw_squid_tentacles', 'c:foods/raw_fish', 'c:foods/raw_fishes', 'c:foods/tentacles', 'c:foods', 'diet:proteins', 'c:foods/squid'], canonical: 'crabbersdelight:raw_squid_tentacles', duplicates: ['hybrid_aquatic:raw_tentacle', 'oceansdelight:tentacles', 'minersdelight:tentacles'] },
  { tags: ['c:foods/cooked_squid_tentacles', 'c:foods/cooked_fish', 'c:foods/cooked_fishes'], canonical: 'crabbersdelight:cooked_squid_tentacles', duplicates: ['hybrid_aquatic:cooked_tentacle'] },
  { tags: ['c:foods/calamari', 'c:foods/raw_calamari', 'unbound:whole_calamari', 'forge:tentacles', 'frycooks_delight:has_fish_slice', 'minecraft:cat_food', 'minecraft:fishes', 'minecraft:ocelot_food', 'rusticdelight:calamari_roll_ingredients'], canonical: 'culturaldelights:raw_calamari', duplicates: ['rusticdelight:calamari', 'dumplings_delight:calamari'] },
  { tags: ['c:foods/cooked_calamari', 'unbound:whole_cooked_calamari', 'forge:tentacles', 'minecraft:fishes'], canonical: 'culturaldelights:cooked_calamari', duplicates: ['rusticdelight:cooked_calamari'] },
  { tags: ['c:gems/pearl', 'c:pearls', 'minecraft:trim_materials'], canonical: 'hybrid_aquatic:pearl', duplicates: ['crabbersdelight:pearl', 'crittersandcompanions:pearl'] },
  { tags: ['c:storage_blocks/pearl'], canonical: 'hybrid_aquatic:pearl_block', duplicates: ['crabbersdelight:pearl_block'] },
  { tags: ['c:plates/zinc', 'c:plates'], canonical: 'createaddition:zinc_sheet', duplicates: ['create_biotech:zinc_sheet', 'createcasing:zinc_sheet'] },
  { tags: ['c:plates/copper', 'c:plates'], canonical: 'create:copper_sheet', duplicates: ['superbwarfare:copper_plate'] },
  { tags: ['c:ingots/steel', 'c:ingots'], canonical: 'superbwarfare:steel_ingot', duplicates: ['createbigcannons:steel_ingot'] },
  { tags: ['c:storage_blocks/steel', 'c:storage_blocks'], canonical: 'superbwarfare:steel_block', duplicates: ['createbigcannons:steel_block'] },
  { tags: ['c:ingots/bronze', 'c:ingots'], canonical: 'createbigcannons:bronze_ingot', duplicates: ['silentgear:bronze_ingot'] },
  { tags: ['c:foods/cheese', 'c:cheese', 'c:cheeses', 'c:foods/cheeses'], tagOnly: ['brewinandchewin:flaxen_cheese_wedge'] },
  { tags: ['c:foods/tortilla', 'c:tortillas'], tagOnly: ['culturaldelights:tortilla', 'hearthandharvest:tortilla', 'corn_delight:tortilla'] },
  { tags: ['c:crops/chili_pepper', 'c:vegetables/chili', 'c:foods/chili', 'c:crops/chili', 'c:crops/pepper', 'c:crops/chilipepper', 'c:foods/chili_pepper', 'c:foods/vegetables/chili_pepper', 'c:foods/vegetable/chili_pepper'], tagOnly: ['kaleidoscope_cookery:green_chili'] },
  { tags: ['c:seeds/flax'], tagOnly: ['supplementaries:flax_seeds', 'silentgear:flax_seeds'] },
  { tags: ['c:ropes'], tagOnly: ['farmersdelight:rope', 'supplementaries:rope', 'farm_and_charm:rope'] },
  { tags: ['c:foods/clam'], tagOnly: ['crabbersdelight:clam', 'crittersandcompanions:clam', 'hybrid_aquatic:clam'] },
  { tags: ['c:foods/raw_squid'], tagOnly: ['culturaldelights:squid', 'minersdelight:squid'] },
  { tags: ['c:foods/glow_squid'], tagOnly: ['culturaldelights:glow_squid', 'minersdelight:glow_squid'] },
  { tags: ['c:foods/cooked_squid'], tagOnly: ['culturaldelights:cooked_squid'] },
  { tags: ['c:foods/calamari'], tagOnly: ['oceansdelight:squid_rings'] },
  { tags: ['c:foods/cooked_lobster'], tagOnly: ['hybrid_aquatic:cooked_lobster', 'crabbersdelight:cooked_clawster'] },
  { tags: ['c:foods/anglerfish'], tagOnly: ['hybrid_aquatic:anglerfish', 'naturalist:anglerfish'] },
  { tags: ['c:foods/piranha'], tagOnly: ['hybrid_aquatic:piranha', 'naturalist:piranha'] },
  { tags: ['c:foods/blobfish'], tagOnly: ['hybrid_aquatic:blobfish', 'naturalist:blobfish'] },
  { tags: ['c:rods/iron', 'c:rods'], tagOnly: ['createaddition:iron_rod', 'silentgear:iron_rod'] },
  { tags: ['c:leather_scraps'], tagOnly: ['butchercraft:leather_scrap', 'silentgear:leather_scrap'] },
  { tags: ['c:sinews'], tagOnly: ['butchercraft:sinew', 'silentgear:sinew'] },
]

ServerEvents.tags('item', event => {
  let added = 0
  UNIFY_GROUPS.forEach(group => {
    const allItems = []
    if (group.canonical && Item.exists(group.canonical)) allItems.push(group.canonical)
    if (group.duplicates) group.duplicates.forEach(id => { if (Item.exists(id)) allItems.push(id) })
    if (group.tagOnly) group.tagOnly.forEach(id => { if (Item.exists(id)) allItems.push(id) })
    group.tags.forEach(tag => {
      allItems.forEach(id => {
        event.add(tag, id)
        added++
      })
    })
  })
  // Upstream tags also include prepared ingredients. Keep them out of whole-input recipes.
  const exclude = (tag, ids) => ids.forEach(id => {
    if (Item.exists(id)) event.remove(tag, id)
  })
  exclude('c:foods/bread', ['mynethersdelight:slices_of_bread', 'refurbished_furniture:bread_slice',
    'moredelight:bread_slice', 'culturaldelights:rustic_loaf_slice', 'mynethersdelight:toasts', 'refurbished_furniture:toast'])
  exclude('c:eggs', ['farmersdelight:fried_egg', 'cuisinedelight:fried_egg', 'kaleidoscope_cookery:fried_egg',
    'bountifulfares:cooked_egg', 'naturalist:cooked_egg'])
  exclude('c:crops/cabbage', ['kaleidoscope_cookery:lettuce', 'farm_and_charm:lettuce'])
  exclude('kaleidoscope_cookery:meals', ['farmersdelight:tomato', 'kaleidoscope_cookery:tomato',
    'farm_and_charm:tomato', 'bakeries:tomato'])
  exclude('c:foods/raw_squid', ['culturaldelights:raw_calamari', 'rusticdelight:calamari', 'rusticdelight:calamari_slice',
    'dumplings_delight:calamari', 'oceansdelight:squid_rings', 'oceansdelight:tentacles', 'minersdelight:tentacles',
    'crabbersdelight:raw_squid_tentacles', 'hybrid_aquatic:raw_tentacle'])
  exclude('c:foods/cooked_squid', ['culturaldelights:cooked_calamari', 'rusticdelight:cooked_calamari',
    'rusticdelight:cooked_calamari_slice', 'crabbersdelight:cooked_squid_tentacles', 'hybrid_aquatic:cooked_tentacle'])
  exclude('c:crops/garlic', ['ubesdelight:garlic_chop', 'dumplings_delight:garlic_clove'])
  exclude('c:crops/ginger', ['ubesdelight:ginger_chop'])

  // Keep the two native squid drops distinct on the board so knife recipes do not compete.
  const whole = (tag, ids) => ids.forEach(id => {
    if (Item.exists(id)) event.add('unbound:whole_' + tag, id)
  })
  whole('raw_squid', ['culturaldelights:squid'])
  whole('miners_squid', ['minersdelight:squid'])
  whole('glow_squid', ['culturaldelights:glow_squid'])
  whole('miners_glow_squid', ['minersdelight:glow_squid'])
  whole('bread', ['minecraft:bread', 'corn_delight:cornbread', 'bountifulfares:maize_bread',
    'hearthandharvest:corn_bread', 'farm_and_charm:farmers_bread', 'neapolitan:banana_bread', 'neapolitan:adzuki_bun'])

  // 1. 扩充森罗物语菜刀标签，使所有厨刀/屠夫刀/农夫乐事刀均可杀猪掉油脂
  event.add('kaleidoscope_cookery:kitchen_knife', '#c:tools/knife')
  event.add('kaleidoscope_cookery:kitchen_knife', '#c:tools/knives')
  event.add('kaleidoscope_cookery:kitchen_knife', '#farmersdelight:tools/knives')
  ;['butchercraft:butcher_knife', 'butchercraft:skinning_knife', 'butchercraft:gut_knife', 'butchercraft:bone_saw'].forEach(id => {
    if (Item.exists(id)) event.add('kaleidoscope_cookery:kitchen_knife', id)
  })

  // 2. 允许全部 Relics / RAR-Compat 饰品放入 6 个通用额外饰品栏（curios:curio）并即插即生效
  try {
    var relicItemReg = Java.loadClass('net.minecraft.core.registries.BuiltInRegistries').ITEM
    var relicIface = Java.loadClass('it.hurts.sskirillss.relics.items.relics.base.IRelicItem')
    var relicCurioCount = 0
    relicItemReg.keySet().forEach(rl => {
      var it = relicItemReg.get(rl)
      if (it && (it instanceof relicIface)) {
        event.add('curios:curio', rl.toString())
        relicCurioCount++
      }
    })
    console.info('[UnboundUnify] Bound ' + relicCurioCount + ' Relics/Artifacts items to universal curios:curio slots')
  } catch (err) {
    console.warn('[UnboundUnify] Skipped Relics curios:curio tag expansion: ' + err)
  }

  console.info('[UnboundUnify] Pure tag unification applied across ' + UNIFY_GROUPS.length + ' groups (' + added + ' item-tag bindings, 0 crafting-table convert recipes)')
})
