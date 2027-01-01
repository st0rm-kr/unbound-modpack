// 无垠星海 · 村民交易专属物品可合成配方补充
// 为原本必须通过村民交易才能获取的调料、食材与原版经典道具补齐直观合理的手工/烹饪配方（全量复用整合包 #c:... 统一标签）

ServerEvents.recipes(event => {
  let added = 0

  const addShapeless = (id, output, ingredients) => {
    const outId = String(output).replace(/^\d+x\s+/, '')
    if (!Item.exists(outId)) return
    for (const ing of ingredients) {
      if (typeof ing === 'string' && !ing.startsWith('#') && !Item.exists(ing)) return
    }
    event.shapeless(output, ingredients).id('unbound:villager_trade/' + id)
    added++
  }

  const addShaped = (id, output, pattern, key) => {
    const outId = String(output).replace(/^\d+x\s+/, '')
    if (!Item.exists(outId)) return
    for (const k of Object.keys(key)) {
      const val = key[k]
      if (typeof val === 'string' && !val.startsWith('#') && !Item.exists(val)) return
    }
    event.shaped(output, pattern, key).id('unbound:villager_trade/' + id)
    added++
  }

  // =========================================================================
  // 1. 烧烤乐事（Barbeque's Delight）原本仅限 1 级屠夫村民 12 绿宝石购买的调料
  //    （注：barbequesdelight:pepper_powder 已统一至 mynethersdelight:pepper_powder，已有配方）
  // =========================================================================
  // 孜然粉：玻璃瓶 + 2× 小麦种子 + 胡椒粉 + 盐
  addShapeless('bbq_cumin_powder', 'barbequesdelight:cumin_powder', [
    'minecraft:glass_bottle',
    'minecraft:wheat_seeds',
    'minecraft:wheat_seeds',
    '#c:foods/pepper_powder',
    '#c:salts'
  ])

  // 辣椒粉：玻璃瓶 + 2× 辣椒 + 盐
  addShapeless('bbq_chili_powder', 'barbequesdelight:chili_powder', [
    'minecraft:glass_bottle',
    '#c:crops/chili_pepper',
    '#c:crops/chili_pepper',
    '#c:salts'
  ])

  // 蜂蜜芥末酱：蜂蜜瓶 + 醋 + 小麦种子 + 盐
  addShapeless('bbq_honey_mustard_sauce', 'barbequesdelight:honey_mustard_sauce', [
    'minecraft:honey_bottle',
    '#c:foods/vinegar',
    'minecraft:wheat_seeds',
    '#c:salts'
  ])

  // 布法罗酱：玻璃瓶 + 辣椒 + 黄油 + 醋 + 大蒜
  addShapeless('bbq_buffalo_sauce', 'barbequesdelight:buffalo_sauce', [
    'minecraft:glass_bottle',
    '#c:crops/chili_pepper',
    '#c:foods/butter',
    '#c:foods/vinegar',
    '#c:crops/garlic'
  ])

  // 烤肉酱：玻璃瓶 + 番茄 + 醋 + 糖 + 洋葱
  addShapeless('bbq_barbeque_sauce', 'barbequesdelight:barbeque_sauce', [
    'minecraft:glass_bottle',
    '#c:crops/tomato',
    '#c:foods/vinegar',
    'minecraft:sugar',
    '#c:crops/onion'
  ])

  // =========================================================================
  // 2. 赣味乐事（Gan Delight Reborn）原本仅限村民购买且无有效 1.21.1 配方的调料与食材
  // =========================================================================
  // 五香粉：肉桂 + 胡椒粉 + 辣椒 + 姜 + 盐 → 2× 五香粉
  addShapeless('gan_five_spice_powder', '2x gan_delight_reborn:five_spice_powder', [
    '#c:foods/cinnamon',
    '#c:foods/pepper_powder',
    '#c:crops/chili_pepper',
    '#c:foods/ginger',
    '#c:salts'
  ])

  // 椒盐：盐 + 胡椒粉 → 2× 椒盐
  addShapeless('gan_salt_and_pepper', '2x gan_delight_reborn:salt_and_pepper', [
    '#c:salts',
    '#c:foods/pepper_powder'
  ])

  // 芝麻：小麦种子 + 甜菜种子 + 骨粉 → 4× 芝麻
  addShapeless('gan_sesame', '4x gan_delight_reborn:sesame', [
    'minecraft:wheat_seeds',
    'minecraft:beetroot_seeds',
    'minecraft:bone_meal'
  ])

  // 香油：玻璃瓶 + 2× 芝麻 + 食用油 → 1× 香油
  addShapeless('gan_sesame_oil', 'gan_delight_reborn:sesame_oil', [
    'minecraft:glass_bottle',
    'gan_delight_reborn:sesame',
    'gan_delight_reborn:sesame',
    '#c:foods/cooking_oil'
  ])

  // 陈皮：烘烤橙子（熔炉 / 烟熏炉 / 营火）→ 2× 陈皮
  if (Item.exists('gan_delight_reborn:orange_peel')) {
    event.smelting('2x gan_delight_reborn:orange_peel', '#c:fruits/orange', 0.2, 200)
      .id('unbound:villager_trade/gan_orange_peel_smelting')
    event.smoking('2x gan_delight_reborn:orange_peel', '#c:fruits/orange', 0.2, 100)
      .id('unbound:villager_trade/gan_orange_peel_smoking')
    event.campfireCooking('2x gan_delight_reborn:orange_peel', '#c:fruits/orange', 0.2, 300)
      .id('unbound:villager_trade/gan_orange_peel_campfire')
    added += 3
  }

  // 莲藕：睡莲 + 泥巴 + 骨粉 → 2× 莲藕
  addShapeless('gan_lotus_root', '2x gan_delight_reborn:lotus_root', [
    'minecraft:lily_pad',
    'minecraft:mud',
    'minecraft:bone_meal'
  ])

  // 蒜苗：大蒜 + 骨粉 → 2× 蒜苗
  addShapeless('gan_garlic_sprout', '2x gan_delight_reborn:garlic_sprout', [
    '#c:crops/garlic',
    'minecraft:bone_meal'
  ])

  // --- 赣味乐事遗留在 1.20.1 旧目录 recipes/ 导致 1.21.1 失效的核心原料/基础菜配方修复 ---
  // 米酒（甘酒）：8× 稻米 + 1× 水桶 → 4× 米酒（还原原作者 making_rice_wine_2.json，且与饮酒作乐米酒共享 #c:drinks/rice_wine）
  addShaped('gan_sweet_wine', '4x gan_delight_reborn:sweet_wine', [
    'RRR',
    'RWR',
    'RRR'
  ], {
    R: '#c:crops/rice',
    W: 'minecraft:water_bucket'
  })

  // 米粉：2× 稻米 + 水桶 → 4× 米粉（还原 making_rice_noodles_2.json）
  addShapeless('gan_rice_noodles', '4x gan_delight_reborn:rice_noodles', [
    '#c:crops/rice',
    '#c:crops/rice',
    'minecraft:water_bucket'
  ])

  // 米面团：3× 稻米 + 水桶 → 3× 米面团（还原 making_rice_dough_2.json）
  addShapeless('gan_rice_dough', '3x gan_delight_reborn:rice_dough', [
    '#c:crops/rice',
    '#c:crops/rice',
    '#c:crops/rice',
    'minecraft:water_bucket'
  ])

  // 豆浆：2× 大豆 + 碗 + 水桶 → 2× 豆浆（还原 making_soya_milk.json）
  addShapeless('gan_soya_milk', '2x gan_delight_reborn:soya_milk', [
    '#c:crops/soybean',
    '#c:crops/soybean',
    'minecraft:bowl',
    'minecraft:water_bucket'
  ])

  // 碱水粑：食用碱 + 稻米 + 水桶 → 2× 碱水粑（修复 making_alkali_rice_cake_2.json 中 farmersdelight:rice米 拼写错误）
  addShapeless('gan_alkali_rice_cake', '2x gan_delight_reborn:alkali_rice_cake', [
    'gan_delight_reborn:edible_alkali',
    '#c:crops/rice',
    'minecraft:water_bucket'
  ])

  // 油条：小麦面团 + 食用碱 + 食用油 + 盐 → 2× 油条（修复 making_you_tiao_2.json 中的 minecraft:air 占位符）
  addShapeless('gan_you_tiao', '2x gan_delight_reborn:you_tiao', [
    '#c:doughs/wheat',
    'gan_delight_reborn:edible_alkali',
    '#c:foods/cooking_oil',
    '#c:salts'
  ])

  // =========================================================================
  // 3. 原版 Minecraft 村民交易专属经典道具（包内尚无合成配方）
  // =========================================================================
  // 钟：3× 木棍 + 5× 金锭 + 1× 金粒
  addShaped('vanilla_bell', 'minecraft:bell', [
    'SSS',
    'GGG',
    'GNG'
  ], {
    S: 'minecraft:stick',
    G: '#c:ingots/gold',
    N: '#c:nuggets/gold'
  })

  // 鞍：5× 皮革 + 1× 铁锭 + 2× 线
  addShaped('vanilla_saddle', 'minecraft:saddle', [
    'LLL',
    'LIL',
    'T T'
  ], {
    L: '#c:leathers',
    I: '#c:ingots/iron',
    T: '#c:strings'
  })

  // 地球旗帜图案：纸 + 指南针 + 绿宝石
  addShapeless('vanilla_globe_banner_pattern', 'minecraft:globe_banner_pattern', [
    'minecraft:paper',
    'minecraft:compass',
    'minecraft:emerald'
  ])

  console.info(`[UnboundRecipes] Registered ${added} villager-trade-only item crafting recipes`)
})
