// UNBOUND · 全包跨模组互相覆盖修复（零删除原版/农夫乐事配方，全部双轨并行保留）
// 修复对象：Cultural Delights / Expanded Delight / More Delight / Bountiful Fares / Bakery / Friends&Foes / Crabber's & Hybrid Delights
ServerEvents.recipes(event => {
  let restored = 0

  const safeCustom = (id, json) => {
    event.custom(json).id(id)
    restored++
  }

  // One oil portion per batch. Do not rewrite durability predicates on other recipes.
  if (Item.exists('bakeries:bearnaise') && Item.exists('bakeries:raw_egg_yolk') && Platform.isLoaded('create')) {
    for (let tier = 1; tier <= 6; tier++) {
      event.remove({ id: 'bakeries:compat/create/mixing/bearnaise_' + tier })
      event.remove({ id: 'bakeries:integration/create/mixing/bearnaise_' + tier })
    }
    safeCustom('unbound:compat/bakeries_mixing_bearnaise', {
      type: 'create:mixing',
      ingredients: [{ tag: 'c:foods/cooking_oil' }, { item: 'bakeries:raw_egg_yolk' },
        { item: 'minecraft:sugar' }, { item: 'minecraft:glass_bottle' }],
      results: [{ id: 'bakeries:bearnaise' }, { id: 'minecraft:glass_bottle' }]
    })
  }

  // =========================================================================
  // 1. 恢复被 Cultural Delights 禁用/篡改的原版工作台配方（5 处）
  // =========================================================================
  // 1.1 蘑菇煲（原被 culturaldelights 写成 neoforge:false 删除）
  event.remove({ id: 'minecraft:mushroom_stew' })
  event.shapeless('minecraft:mushroom_stew', [
    'minecraft:brown_mushroom',
    'minecraft:red_mushroom',
    'minecraft:bowl'
  ]).id('minecraft:mushroom_stew')
  restored++

  // 1.2 甜菜汤（原被 culturaldelights 写成 neoforge:false 删除）
  event.remove({ id: 'minecraft:beetroot_soup' })
  event.shapeless('minecraft:beetroot_soup', [
    'minecraft:beetroot', 'minecraft:beetroot', 'minecraft:beetroot',
    'minecraft:beetroot', 'minecraft:beetroot', 'minecraft:beetroot',
    'minecraft:bowl'
  ]).id('minecraft:beetroot_soup')
  restored++

  // 1.3 兔肉煲（红/棕蘑菇双版本，原被 culturaldelights 写成 neoforge:false 删除）
  event.remove({ id: 'minecraft:rabbit_stew_from_brown_mushroom' })
  event.shaped('minecraft:rabbit_stew', [' R ', 'CPM', ' B '], {
    R: 'minecraft:cooked_rabbit',
    C: 'minecraft:carrot',
    P: 'minecraft:baked_potato',
    M: 'minecraft:brown_mushroom',
    B: 'minecraft:bowl'
  }).id('minecraft:rabbit_stew_from_brown_mushroom')
  restored++

  event.remove({ id: 'minecraft:rabbit_stew_from_red_mushroom' })
  event.shaped('minecraft:rabbit_stew', [' R ', 'CPM', ' B '], {
    R: 'minecraft:cooked_rabbit',
    C: 'minecraft:carrot',
    P: 'minecraft:baked_potato',
    M: 'minecraft:red_mushroom',
    B: 'minecraft:bowl'
  }).id('minecraft:rabbit_stew_from_red_mushroom')
  restored++

  // 1.4 发酵蛛眼（原被 culturaldelights 改为发酵桶专属，卡死原版酿造）
  event.remove({ id: 'minecraft:fermented_spider_eye' })
  event.shapeless('minecraft:fermented_spider_eye', [
    'minecraft:spider_eye',
    'minecraft:brown_mushroom',
    'minecraft:sugar'
  ]).id('minecraft:fermented_spider_eye')
  restored++
  // 同时保留 Cultural Delights 的发酵桶高产路线（零减途径）
  if (Item.exists('culturaldelights:vinegar')) {
    safeCustom('unbound:compat/cd_aging_fermented_spider_eye', {
      type: 'culturaldelights:aging',
      cooktime: 200,
      ingredients: [
        { item: 'minecraft:spider_eye' },
        { item: 'minecraft:spider_eye' },
        { item: 'minecraft:spider_eye' },
        { tag: 'c:foods/vinegar' }
      ],
      result: { id: 'minecraft:fermented_spider_eye', count: 3 }
    })
  }

  // =========================================================================
  // 2. 修复 Bountiful Fares / Bakery / Blueprint / Naturalist 混战覆写原版烘焙（4 处）
  //    & Friends&Foes 限制蜂箱仅可用橡木板（1 处）
  // =========================================================================
  // 2.1 面包：确保 #c:crops/wheat 可直接合成
  event.remove({ id: 'minecraft:bread' })
  event.shaped('minecraft:bread', ['###'], { '#': '#c:crops/wheat' }).id('minecraft:bread')
  restored++

  // 2.2 蛋糕：恢复原版小麦路线 + 保留面粉替代路线
  event.remove({ id: 'minecraft:cake' })
  event.shaped('minecraft:cake', ['AAA', 'BEB', 'CCC'], {
    A: '#c:drinks/milk',
    B: 'minecraft:sugar',
    C: '#c:crops/wheat',
    E: '#c:eggs'
  }).id('minecraft:cake')
  restored++
  event.shaped('minecraft:cake', ['AAA', 'BEB', 'CCC'], {
    A: '#c:drinks/milk',
    B: 'minecraft:sugar',
    C: '#c:flours/wheat',
    E: '#c:eggs'
  }).id('unbound:compat/cake_from_flour')
  restored++

  // 2.3 曲奇：恢复原版小麦路线 + 保留面粉替代路线
  event.remove({ id: 'minecraft:cookie' })
  event.shaped('8x minecraft:cookie', ['#X#'], {
    '#': '#c:crops/wheat',
    X: 'minecraft:cocoa_beans'
  }).id('minecraft:cookie')
  restored++
  event.shaped('8x minecraft:cookie', ['#X#'], {
    '#': '#c:flours/wheat',
    X: 'minecraft:cocoa_beans'
  }).id('unbound:compat/cookie_from_flour')
  restored++

  // 2.4 南瓜派：恢复原版 3 料配方（不再强制要求 Bountiful Fares 面粉）
  event.remove({ id: 'minecraft:pumpkin_pie' })
  event.shapeless('minecraft:pumpkin_pie', [
    '#c:pumpkins/normal',
    'minecraft:sugar',
    '#c:eggs'
  ]).id('minecraft:pumpkin_pie')
  restored++

  // 2.5 蜂箱：修复 Friends&Foes 覆写为只能用 oak_planks 的问题，还原任意木板 #minecraft:planks
  event.remove({ id: 'minecraft:beehive' })
  event.shaped('minecraft:beehive', ['PPP', 'HHH', 'PPP'], {
    P: '#minecraft:planks',
    H: 'minecraft:honeycomb'
  }).id('minecraft:beehive')
  restored++

  // =========================================================================
  // 3. 修复 Expanded Delight & Cultural Delights 覆写农夫乐事核心配方（8 处）
  // =========================================================================
  // 3.1 西瓜汁（原被 expandeddelight 用 neoforge:never 彻底删除）
  if (Item.exists('farmersdelight:melon_juice')) {
    event.remove({ id: 'farmersdelight:melon_juice' })
    event.shapeless('farmersdelight:melon_juice', [
      'minecraft:melon_slice', 'minecraft:melon_slice',
      'minecraft:melon_slice', 'minecraft:melon_slice',
      'minecraft:sugar', 'minecraft:glass_bottle'
    ]).id('farmersdelight:melon_juice')
    restored++
  }

  // 3.2 苹果派（恢复原版工作台合成 + 保留 Cultural Delights 烘焙炉路线）
  if (Item.exists('farmersdelight:apple_pie') && Item.exists('farmersdelight:pie_crust')) {
    event.remove({ id: 'farmersdelight:apple_pie' })
    event.shaped('farmersdelight:apple_pie', ['###', 'aaa', 'xOx'], {
      '#': '#c:crops/wheat',
      a: 'minecraft:apple',
      x: 'minecraft:sugar',
      O: 'farmersdelight:pie_crust'
    }).id('farmersdelight:apple_pie')
    restored++

    safeCustom('unbound:compat/cd_baking_apple_pie', {
      type: 'culturaldelights:baking',
      cookingtime: 200,
      ingredients: [
        { tag: 'c:crops/wheat' }, { tag: 'c:crops/wheat' }, { tag: 'c:crops/wheat' },
        { item: 'minecraft:apple' }, { item: 'minecraft:apple' }, { item: 'minecraft:apple' },
        { item: 'minecraft:sugar' }, { item: 'farmersdelight:pie_crust' }, { item: 'minecraft:sugar' }
      ],
      result: { id: 'farmersdelight:apple_pie', count: 1 }
    })
  }

  // 3.3 巧克力派（恢复原版工作台合成 + 保留 Cultural Delights 烘焙炉路线）
  if (Item.exists('farmersdelight:chocolate_pie') && Item.exists('farmersdelight:pie_crust')) {
    event.remove({ id: 'farmersdelight:chocolate_pie' })
    event.shaped('farmersdelight:chocolate_pie', ['ccc', 'mmm', 'xOx'], {
      c: 'minecraft:cocoa_beans',
      m: '#c:drinks/milk',
      x: 'minecraft:sugar',
      O: 'farmersdelight:pie_crust'
    }).id('farmersdelight:chocolate_pie')
    restored++

    safeCustom('unbound:compat/cd_baking_chocolate_pie', {
      type: 'culturaldelights:baking',
      cookingtime: 200,
      ingredients: [
        { item: 'minecraft:cocoa_beans' }, { item: 'minecraft:cocoa_beans' }, { item: 'minecraft:cocoa_beans' },
        { tag: 'c:drinks/milk' }, { tag: 'c:drinks/milk' }, { tag: 'c:drinks/milk' },
        { item: 'minecraft:sugar' }, { item: 'farmersdelight:pie_crust' }, { item: 'minecraft:sugar' }
      ],
      result: { id: 'farmersdelight:chocolate_pie', count: 1 }
    })
  }

  // 3.4 甜浆果芝士蛋糕（恢复原版工作台合成 + 保留 Cultural Delights 烘焙炉路线）
  if (Item.exists('farmersdelight:sweet_berry_cheesecake') && Item.exists('farmersdelight:pie_crust')) {
    event.remove({ id: 'farmersdelight:sweet_berry_cheesecake' })
    event.shaped('farmersdelight:sweet_berry_cheesecake', ['sss', 'sss', 'mOm'], {
      s: 'minecraft:sweet_berries',
      m: '#c:drinks/milk',
      O: 'farmersdelight:pie_crust'
    }).id('farmersdelight:sweet_berry_cheesecake')
    restored++

    safeCustom('unbound:compat/cd_baking_sweet_berry_cheesecake', {
      type: 'culturaldelights:baking',
      cookingtime: 200,
      ingredients: [
        { item: 'minecraft:sweet_berries' }, { item: 'minecraft:sweet_berries' }, { item: 'minecraft:sweet_berries' },
        { item: 'minecraft:sweet_berries' }, { item: 'minecraft:sweet_berries' }, { item: 'minecraft:sweet_berries' },
        { tag: 'c:drinks/milk' }, { item: 'farmersdelight:pie_crust' }, { tag: 'c:drinks/milk' }
      ],
      result: { id: 'farmersdelight:sweet_berry_cheesecake', count: 1 }
    })
  }

  // 3.5 酿烤马铃薯（恢复原版工作台合成 + 保留 Cultural Delights 烘焙炉路线）
  if (Item.exists('farmersdelight:stuffed_potato')) {
    event.remove({ id: 'farmersdelight:stuffed_potato' })
    event.shapeless('farmersdelight:stuffed_potato', [
      'minecraft:baked_potato',
      '#c:foods/cooked_beef',
      '#c:drinks/milk'
    ]).id('farmersdelight:stuffed_potato')
    restored++

    safeCustom('unbound:compat/cd_baking_stuffed_potato', {
      type: 'culturaldelights:baking',
      cookingtime: 200,
      ingredients: [
        { tag: 'c:crops/potato' },
        { tag: 'c:foods/cooked_beef' },
        { tag: 'c:drinks/milk' }
      ],
      result: { id: 'farmersdelight:stuffed_potato', count: 1 }
    })
  }

  // 3.6 派皮（恢复原版 3 小麦 + 牛奶，同时保留 1 小麦 + 黄油便捷路线）
  if (Item.exists('farmersdelight:pie_crust')) {
    event.remove({ id: 'farmersdelight:pie_crust' })
    event.shaped('farmersdelight:pie_crust', ['wMw', ' w '], {
      w: '#c:crops/wheat',
      M: '#c:drinks/milk'
    }).id('farmersdelight:pie_crust')
    restored++

    event.shapeless('farmersdelight:pie_crust', [
      '#c:crops/wheat',
      '#c:foods/butter'
    ]).id('unbound:compat/cd_pie_crust_from_butter')
    restored++
  }

  // 3.7 羊肉卷（恢复原版面包 + 洋葱路线，同时保留玉米饼 + 炒豆泥路线）
  if (Item.exists('farmersdelight:mutton_wrap')) {
    event.remove({ id: 'farmersdelight:mutton_wrap' })
    event.shapeless('farmersdelight:mutton_wrap', [
      '#c:foods/bread',
      '#c:foods/cooked_mutton',
      '#c:foods/leafy_green',
      '#c:crops/onion'
    ]).id('farmersdelight:mutton_wrap')
    restored++

    if (Item.exists('culturaldelights:refried_beans')) {
      event.shapeless('farmersdelight:mutton_wrap', [
        '#c:foods/tortilla',
        '#c:foods/cooked_mutton',
        '#c:foods/leafy_green',
        'culturaldelights:refried_beans'
      ]).id('unbound:compat/cd_mutton_wrap_from_tortilla')
      restored++
    }
  }

  // 3.8 蛋炒饭（修复 FD / Cultural Delights / Rustic Delight 三方覆盖冲突，恢复标准 4 料厨锅）
  if (Item.exists('farmersdelight:fried_rice')) {
    event.remove({ id: 'farmersdelight:cooking/fried_rice' })
    safeCustom('farmersdelight:cooking/fried_rice', {
      type: 'farmersdelight:cooking',
      cookingtime: 200,
      experience: 1.0,
      recipe_book_tab: 'meals',
      ingredients: [
        { tag: 'c:crops/rice' },
        { tag: 'c:eggs' },
        { tag: 'c:crops/carrot' },
        { tag: 'c:crops/onion' }
      ],
      result: { id: 'farmersdelight:fried_rice', count: 1 }
    })
  }

  // =========================================================================
  // 4. 修复 More Delight 覆写 6 个三明治导致整块面包无法合成的问题（保留面包片 + 补回整面包）
  // =========================================================================
  if (Item.exists('farmersdelight:bacon_sandwich')) {
    event.shapeless('farmersdelight:bacon_sandwich', [
      '#c:foods/bread',
      '#c:foods/cooked_bacon',
      '#c:foods/leafy_green',
      '#c:crops/tomato'
    ]).id('unbound:compat/fd_bacon_sandwich_from_bread')
    restored++
  }

  const edSandwiches = [
    ['expandeddelight:cheese_sandwich', ['#c:foods/bread', '#c:foods/cheese']],
    ['expandeddelight:peanut_butter_sandwich', ['#c:foods/bread', '#c:foods/peanut_butter']],
    ['expandeddelight:peanut_butter_honey_sandwich', ['#c:foods/bread', '#c:foods/peanut_butter', 'minecraft:honey_bottle']],
    ['expandeddelight:sweet_berry_jelly_sandwich', ['#c:foods/bread', '#c:foods/peanut_butter', '#c:jams/sweet_berry']],
    ['expandeddelight:glow_berry_jelly_sandwich', ['#c:foods/bread', '#c:foods/peanut_butter', '#c:jams/glow_berry']]
  ]
  edSandwiches.forEach(pair => {
    const out = pair[0], ings = pair[1]
    if (Item.exists(out)) {
      const slug = out.split(':')[1]
      event.shapeless(out, ings).id('unbound:compat/ed_' + slug + '_from_bread')
      restored++
    }
  })

  // =========================================================================
  // 5. 合并 Crabber's Delight 与 Hybrid Delights 对切菜板切河豚/热带鱼的覆写冲突
  // =========================================================================
  if (Item.exists('crabbersdelight:tropical_fish_slice') && Item.exists('hybrid_aquatic:raw_fish_meat')) {
    event.remove({ id: 'minecraft:cutting/tropical_fish' })
    var tropResults = [
      { item: { id: 'crabbersdelight:tropical_fish_slice', count: 2 } },
      { item: { id: 'hybrid_aquatic:raw_fish_meat', count: 1 }, chance: 0.5 },
      { item: { id: 'minecraft:bone_meal', count: 1 } }
    ]
    if (Item.exists('crabbersdelight:fish_bones')) {
      tropResults.push({ item: { id: 'crabbersdelight:fish_bones', count: 1 }, chance: 0.5 })
    }
    safeCustom('minecraft:cutting/tropical_fish', {
      type: 'farmersdelight:cutting',
      ingredients: [{ item: 'minecraft:tropical_fish' }],
      result: tropResults,
      tool: [
        { type: 'farmersdelight:item_ability', action: 'knife_dig' },
        { tag: 'c:tools/knife' }
      ]
    })
  }

  if (Item.exists('crabbersdelight:pufferfish_slice')) {
    event.remove({ id: 'minecraft:cutting/pufferfish' })
    var puffResults = [
      { item: { id: 'crabbersdelight:pufferfish_slice', count: 2 } },
      { item: { id: 'minecraft:bone_meal', count: 1 } }
    ]
    if (Item.exists('crabbersdelight:fish_bones')) {
      puffResults.push({ item: { id: 'crabbersdelight:fish_bones', count: 1 }, chance: 0.5 })
    }
    safeCustom('minecraft:cutting/pufferfish', {
      type: 'farmersdelight:cutting',
      ingredients: [{ item: 'minecraft:pufferfish' }],
      result: puffResults,
      tool: [
        { type: 'farmersdelight:item_ability', action: 'knife_dig' },
        { tag: 'c:tools/knife' }
      ]
    })
  }

  // =========================================================================
  // 6. 移除 MyNethersDelight 将烈焰火盆单格拆成 1 块下界砖的诡异工作台配方
  //    (原配方 blazier_cooling 会在 JEI 下界砖页面显示"1 烈焰火盆 -> 1 下界砖"极易误导)
  // =========================================================================
  event.remove({ id: 'mynethersdelight:crafting/blazier_cooling' })

  console.info('[UnboundCompatFix] Restored & merged ' + restored + ' cross-mod overridden recipes')
})
