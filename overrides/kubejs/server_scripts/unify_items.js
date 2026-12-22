// UNBOUND · 全包重复原料/作物/海鲜/金属统一（标签互通 + 旧存档 1:1 转换）
// 与 unbound_integration 中 ItemUnification.java 保持严格一致。
// 保留 15 组同名成品菜肴/饮品，不影响 Spice of Life: Carrot Edition 吃新食物叠血上限。

const UNIFY_GROUPS = [
  // ===== 1. 烘焙与核心烹饪原料 =====
  {
    tags: ['c:doughs/wheat', 'c:doughs', 'c:foods/dough', 'c:foods/doughs', 'c:foods/wheat_dough'],
    canonical: 'farmersdelight:wheat_dough',
    duplicates: ['create:dough', 'refurbished_furniture:dough']
  },
  {
    tags: ['c:flours/wheat', 'c:flours', 'c:foods/flour', 'c:foods/wheat_flour', 'c:flour/wheat'],
    canonical: 'create:wheat_flour',
    duplicates: ['hearthandharvest:flour', 'refurbished_furniture:wheat_flour']
  },
  {
    tags: ['c:salts', 'c:dusts/salt', 'c:foods/salt', 'c:salt'],
    canonical: 'hearthandharvest:salt',
    duplicates: ['culturaldelights:salt', 'hybrid_delights:salt', 'refurbished_furniture:sea_salt']
  },
  {
    tags: ['c:storage_blocks/salt'],
    canonical: 'hearthandharvest:salt_block',
    duplicates: ['culturaldelights:salt_block']
  },
  {
    tags: ['c:foods/butter', 'c:butter', 'c:butters'],
    canonical: 'hearthandharvest:butter',
    duplicates: ['culturaldelights:butter', 'create_biotech:butter']
  },
  {
    tags: ['c:foods/cheese', 'c:cheese', 'c:cheeses', 'c:foods/cheeses'],
    canonical: 'hearthandharvest:cheese_slice',
    duplicates: ['culturaldelights:cheese_wedge', 'refurbished_furniture:cheese'],
    tagOnly: ['brewinandchewin:flaxen_cheese_wedge']
  },
  {
    tags: ['c:foods/cheese_wheel'],
    canonical: 'hearthandharvest:cheese_wheel',
    duplicates: ['culturaldelights:cheese_wheel']
  },
  {
    tags: ['c:foods/cooking_oil', 'c:cooking_oil', 'c:cooking_oils'],
    canonical: 'hearthandharvest:cooking_oil',
    duplicates: ['culturaldelights:cooking_oil']
  },
  {
    tags: ['c:foods/chocolate', 'c:chocolates', 'c:chocolate'],
    canonical: 'create:bar_of_chocolate',
    duplicates: ['hearthandharvest:chocolate_bar']
  },
  {
    tags: ['c:foods/brine'],
    canonical: 'hearthandharvest:brine_bottle',
    duplicates: ['hybrid_delights:brine_bottle']
  },
  {
    tags: ['c:buckets/brine'],
    canonical: 'hearthandharvest:brine_bucket',
    duplicates: ['hybrid_aquatic:brine_bucket']
  },
  {
    tags: ['c:foods/pepper_powder'],
    canonical: 'mynethersdelight:pepper_powder',
    duplicates: ['barbequesdelight:pepper_powder']
  },
  {
    tags: ['c:foods/bread_slice', 'c:bread_slices', 'c:foods/bread_slices'],
    canonical: 'mynethersdelight:slices_of_bread',
    duplicates: ['refurbished_furniture:bread_slice']
  },

  // ===== 2. 作物与种子（玉米统一至 Cultural Delights）=====
  {
    tags: ['c:crops/corn', 'c:vegetables/corn', 'c:grains/corn', 'c:foods/corn', 'c:corn'],
    canonical: 'culturaldelights:corn_cob',
    duplicates: ['hearthandharvest:corn']
  },
  {
    tags: ['c:seeds/corn'],
    canonical: 'culturaldelights:corn_kernels',
    duplicates: ['hearthandharvest:corn_kernels']
  },
  {
    tags: ['c:foods/tortilla', 'c:tortillas'],
    tagOnly: ['culturaldelights:tortilla', 'hearthandharvest:tortilla']
  },
  {
    tags: ['c:seeds/flax'],
    tagOnly: ['supplementaries:flax_seeds', 'silentgear:flax_seeds']
  },
  {
    tags: ['c:ropes'],
    tagOnly: ['farmersdelight:rope', 'supplementaries:rope']
  },

  // ===== 3. 海鲜与肉类原料 =====
  {
    tags: ['c:foods/raw_crab'],
    canonical: 'crabbersdelight:crab',
    duplicates: ['hybrid_aquatic:raw_crab', 'naturalist:crab', 'naturalist:crab_meat']
  },
  {
    tags: ['c:foods/cooked_crab'],
    canonical: 'crabbersdelight:cooked_crab',
    duplicates: ['hybrid_aquatic:cooked_crab', 'naturalist:cooked_crab_meat']
  },
  {
    tags: ['c:foods/raw_shrimp'],
    canonical: 'crabbersdelight:shrimp',
    duplicates: ['hybrid_aquatic:raw_shrimp']
  },
  {
    tags: ['c:foods/cooked_shrimp'],
    canonical: 'crabbersdelight:cooked_shrimp',
    duplicates: ['hybrid_aquatic:cooked_shrimp']
  },
  {
    tags: ['c:foods/clam'],
    tagOnly: ['crabbersdelight:clam', 'crittersandcompanions:clam']
  },
  {
    tags: ['c:foods/raw_clam'],
    canonical: 'crabbersdelight:raw_clam_meat',
    duplicates: ['naturalist:clam_meat']
  },
  {
    tags: ['c:foods/cooked_clam'],
    canonical: 'crabbersdelight:cooked_clam_meat',
    duplicates: ['naturalist:cooked_clam_meat', 'hybrid_aquatic:cooked_clam']
  },
  {
    tags: ['c:foods/raw_pufferfish_slice'],
    canonical: 'crabbersdelight:pufferfish_slice',
    duplicates: ['hybrid_delights:pufferfish_slice']
  },
  {
    tags: ['c:foods/cooked_pufferfish_slice'],
    canonical: 'crabbersdelight:cooked_pufferfish_slice',
    duplicates: ['hybrid_delights:cooked_pufferfish_slice']
  },
  {
    tags: ['c:foods/raw_squid'],
    canonical: 'crabbersdelight:raw_squid_tentacles',
    duplicates: ['hybrid_aquatic:raw_tentacle'],
    tagOnly: ['culturaldelights:squid']
  },
  {
    tags: ['c:foods/cooked_squid'],
    canonical: 'crabbersdelight:cooked_squid_tentacles',
    duplicates: ['hybrid_aquatic:cooked_tentacle'],
    tagOnly: ['culturaldelights:cooked_squid']
  },
  {
    tags: ['c:foods/calamari'],
    tagOnly: ['culturaldelights:raw_calamari', 'oceansdelight:squid_rings']
  },
  {
    tags: ['c:foods/cooked_lobster'],
    tagOnly: ['hybrid_aquatic:cooked_lobster', 'crabbersdelight:cooked_clawster']
  },
  {
    tags: ['c:foods/raw_sausage'],
    canonical: 'hearthandharvest:raw_sausage',
    duplicates: ['culturaldelights:raw_sausage']
  },
  {
    tags: ['c:foods/cooked_sausage'],
    canonical: 'hearthandharvest:cooked_sausage',
    duplicates: ['culturaldelights:cooked_sausage']
  },
  {
    tags: ['c:foods/jerky'],
    canonical: 'hearthandharvest:jerky',
    duplicates: ['brewinandchewin:jerky']
  },
  {
    tags: ['c:gems/pearl', 'c:pearls'],
    canonical: 'hybrid_aquatic:pearl',
    duplicates: ['crabbersdelight:pearl', 'crittersandcompanions:pearl']
  },
  {
    tags: ['c:storage_blocks/pearl'],
    canonical: 'hybrid_aquatic:pearl_block',
    duplicates: ['crabbersdelight:pearl_block']
  },
  {
    tags: ['c:foods/anglerfish'],
    tagOnly: ['hybrid_aquatic:anglerfish', 'naturalist:anglerfish']
  },
  {
    tags: ['c:foods/piranha'],
    tagOnly: ['hybrid_aquatic:piranha', 'naturalist:piranha']
  },
  {
    tags: ['c:foods/blobfish'],
    tagOnly: ['hybrid_aquatic:blobfish', 'naturalist:blobfish']
  },

  // ===== 4. 工业金属、板材与棒材 =====
  {
    tags: ['c:plates/zinc', 'c:plates'],
    canonical: 'createaddition:zinc_sheet',
    duplicates: ['create_biotech:zinc_sheet', 'createcasing:zinc_sheet']
  },
  {
    tags: ['c:plates/copper', 'c:plates'],
    canonical: 'create:copper_sheet',
    duplicates: ['superbwarfare:copper_plate']
  },
  {
    tags: ['c:ingots/steel', 'c:ingots'],
    canonical: 'superbwarfare:steel_ingot',
    duplicates: ['createbigcannons:steel_ingot']
  },
  {
    tags: ['c:storage_blocks/steel', 'c:storage_blocks'],
    canonical: 'superbwarfare:steel_block',
    duplicates: ['createbigcannons:steel_block']
  },
  {
    tags: ['c:ingots/bronze', 'c:ingots'],
    canonical: 'createbigcannons:bronze_ingot',
    duplicates: ['silentgear:bronze_ingot']
  },
  {
    tags: ['c:rods/iron', 'c:rods'],
    tagOnly: ['createaddition:iron_rod', 'silentgear:iron_rod']
  }
]

ServerEvents.tags('item', event => {
  UNIFY_GROUPS.forEach(group => {
    const allItems = []
    if (group.canonical && Item.exists(group.canonical)) allItems.push(group.canonical)
    if (group.duplicates) group.duplicates.forEach(id => { if (Item.exists(id)) allItems.push(id) })
    if (group.tagOnly) group.tagOnly.forEach(id => { if (Item.exists(id)) allItems.push(id) })

    group.tags.forEach(tag => {
      allItems.forEach(id => event.add(tag, id))
    })
  })
})

ServerEvents.recipes(event => {
  // 旧存档兼容：任意已废弃的重复物品可直接 1:1 无序合成转换为标准物品
  UNIFY_GROUPS.forEach(group => {
    if (!group.canonical || !group.duplicates || !Item.exists(group.canonical)) return
    group.duplicates.forEach(dup => {
      if (!Item.exists(dup)) return
      const safeName = dup.replace(':', '_')
      event.shapeless(group.canonical, [dup]).id('unbound_unify:convert_' + safeName)
    })
  })
})
