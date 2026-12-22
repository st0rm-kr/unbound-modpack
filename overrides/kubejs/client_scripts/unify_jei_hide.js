// UNBOUND · 在 JEI 中隐藏已被统一合并的旧版重复物品（仅隐藏重复项，保留全部标准项与成品菜肴）
// 旧存档中已存在的重复物品仍可在工作台 1:1 无序合成为对应标准物品。

const HIDDEN_DUPLICATES = [
  // 1. 烘焙与核心烹饪原料
  'create:dough',
  'refurbished_furniture:dough',
  'hearthandharvest:flour',
  'refurbished_furniture:wheat_flour',
  'culturaldelights:salt',
  'hybrid_delights:salt',
  'refurbished_furniture:sea_salt',
  'culturaldelights:salt_block',
  'culturaldelights:butter',
  'create_biotech:butter',
  'culturaldelights:cheese_wedge',
  'refurbished_furniture:cheese',
  'culturaldelights:cheese_wheel',
  'culturaldelights:cooking_oil',
  'hearthandharvest:chocolate_bar',
  'hybrid_delights:brine_bottle',
  'hybrid_aquatic:brine_bucket',
  'barbequesdelight:pepper_powder',
  'refurbished_furniture:bread_slice',

  // 2. 作物与种子（玉米统一至 Cultural Delights）
  'hearthandharvest:corn',
  'hearthandharvest:corn_kernels',

  // 3. 海鲜与肉类原料
  'hybrid_aquatic:raw_crab',
  'naturalist:crab',
  'naturalist:crab_meat',
  'hybrid_aquatic:cooked_crab',
  'naturalist:cooked_crab_meat',
  'hybrid_aquatic:raw_shrimp',
  'hybrid_aquatic:cooked_shrimp',
  'naturalist:clam_meat',
  'naturalist:cooked_clam_meat',
  'hybrid_aquatic:cooked_clam',
  'hybrid_delights:pufferfish_slice',
  'hybrid_delights:cooked_pufferfish_slice',
  'hybrid_aquatic:raw_tentacle',
  'hybrid_aquatic:cooked_tentacle',
  'culturaldelights:raw_sausage',
  'culturaldelights:cooked_sausage',
  'brewinandchewin:jerky',
  'crabbersdelight:pearl',
  'crittersandcompanions:pearl',
  'crabbersdelight:pearl_block',

  // 4. 工业金属与板材
  'create_biotech:zinc_sheet',
  'createcasing:zinc_sheet',
  'superbwarfare:copper_plate',
  'createbigcannons:steel_ingot',
  'createbigcannons:steel_block',
  'silentgear:bronze_ingot'
]

RecipeViewerEvents.removeEntries('item', event => {
  HIDDEN_DUPLICATES.forEach(id => {
    if (Item.exists(id)) {
      event.remove(id)
    }
  })
})
