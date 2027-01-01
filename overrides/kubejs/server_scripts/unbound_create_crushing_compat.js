// 无垠星海 · 机械动力石磨 / 粉碎轮（create:milling & create:crushing）遗漏粉末与矿石全量补齐
// 说明：在 Create 中，create:milling 配方同时支持「石磨」和「粉碎轮」，create:crushing 配方为「粉碎轮」专属。

ServerEvents.recipes(event => {
  let added = 0

  const hasAllItems = (items) => {
    for (const id of items) {
      if (id && !Item.exists(id)) return false
    }
    return true
  }

  const addCreateProcess = (type, id, ingredient, results, processingTime, requiredItems) => {
    if (requiredItems && !hasAllItems(requiredItems)) return
    for (const r of results) {
      if (!Item.exists(r.id)) return
    }
    if (ingredient.item && !Item.exists(ingredient.item)) return
    event.custom({
      type: type,
      ingredients: [ingredient],
      processing_time: processingTime,
      results: results
    }).id('unbound:crushing_compat/' + id)
    added++
  }

  const addMilling = (id, ingredient, results, time, req) =>
    addCreateProcess('create:milling', id, ingredient, results, time || 150, req)

  const addCrushing = (id, ingredient, results, time, req) =>
    addCreateProcess('create:crushing', id, ingredient, results, time || 200, req)

  // =========================================================================
  // 1. AE2 附属晶体 / 奇点磨粉（与 Create 原生 AE2 4 种晶体粉保持一致：石磨 + 粉碎轮双支持）
  // =========================================================================
  // ExtendedAE：恩特罗水晶 → 恩特罗粉
  addMilling('entro_dust_from_crystal', { tag: 'c:gems/entro' }, [
    { id: 'extendedae:entro_dust', count: 1 }
  ], 200, ['extendedae:entro_crystal'])

  // AdvancedAE：破碎奇点 → 破碎奇点粉
  addMilling('quantum_infused_dust_from_shattered_singularity', { item: 'advanced_ae:shattered_singularity' }, [
    { id: 'advanced_ae:quantum_infused_dust', count: 1 }
  ], 200)

  // =========================================================================
  // 2. 寂静装备（Silent Gear）全系金属锭 / 粗矿 / 原矿粉碎（粉碎轮专属，替代手工锤子敲粉）
  // =========================================================================
  const sgIngotDusts = [
    ['crimson_iron', 'silentgear:crimson_iron_ingot', 'silentgear:crimson_iron_dust'],
    ['crimson_steel', 'silentgear:crimson_steel_ingot', 'silentgear:crimson_steel_dust'],
    ['blaze_gold', 'silentgear:blaze_gold_ingot', 'silentgear:blaze_gold_dust'],
    ['azure_silver', 'silentgear:azure_silver_ingot', 'silentgear:azure_silver_dust'],
    ['azure_electrum', 'silentgear:azure_electrum_ingot', 'silentgear:azure_electrum_dust'],
    ['tyrian_steel', 'silentgear:tyrian_steel_ingot', 'silentgear:tyrian_steel_dust']
  ]
  sgIngotDusts.forEach(entry => {
    addCrushing('sg_' + entry[0] + '_dust_from_ingot', { tag: 'c:ingots/' + entry[0] }, [
      { id: entry[2], count: 1 }
    ], 150, [entry[1]])
  })

  // 寂静装备粗矿 → 金属粉（1.5x 期望产出 + 经验颗粒）
  addCrushing('sg_raw_crimson_iron', { tag: 'c:raw_materials/crimson_iron' }, [
    { id: 'silentgear:crimson_iron_dust', count: 1 },
    { id: 'silentgear:crimson_iron_dust', count: 1, chance: 0.5 },
    { id: 'create:experience_nugget', count: 1, chance: 0.75 }
  ], 350, ['silentgear:raw_crimson_iron'])

  addCrushing('sg_raw_azure_silver', { tag: 'c:raw_materials/azure_silver' }, [
    { id: 'silentgear:azure_silver_dust', count: 1 },
    { id: 'silentgear:azure_silver_dust', count: 1, chance: 0.5 },
    { id: 'create:experience_nugget', count: 1, chance: 0.75 }
  ], 350, ['silentgear:raw_azure_silver'])

  // 寂静装备原矿 → 金属粉 / 圆粒金刚石
  addCrushing('sg_crimson_iron_ore', { tag: 'c:ores/crimson_iron' }, [
    { id: 'silentgear:crimson_iron_dust', count: 2 },
    { id: 'silentgear:crimson_iron_dust', count: 1, chance: 0.25 },
    { id: 'create:experience_nugget', count: 1, chance: 0.75 },
    { id: 'minecraft:netherrack', count: 1, chance: 0.125 }
  ], 350, ['silentgear:crimson_iron_ore'])

  addCrushing('sg_azure_silver_ore', { tag: 'c:ores/azure_silver' }, [
    { id: 'silentgear:azure_silver_dust', count: 2 },
    { id: 'silentgear:azure_silver_dust', count: 1, chance: 0.25 },
    { id: 'create:experience_nugget', count: 1, chance: 0.75 },
    { id: 'minecraft:end_stone', count: 1, chance: 0.125 }
  ], 350, ['silentgear:azure_silver_ore'])

  addCrushing('sg_bort_ore', { tag: 'c:ores/bort' }, [
    { id: 'silentgear:bort', count: 2 },
    { id: 'silentgear:bort', count: 1, chance: 0.5 },
    { id: 'create:experience_nugget', count: 1, chance: 0.75 }
  ], 350, ['silentgear:bort_ore'])

  // =========================================================================
  // 3. Powah 晶质铀矿粉碎（贫矿 / 普通 / 富矿，含深板岩变体）
  // =========================================================================
  const powahOres = [
    ['uraninite_ore_poor', 'powah:uraninite_ore_poor', 1, 'minecraft:cobblestone'],
    ['deepslate_uraninite_ore_poor', 'powah:deepslate_uraninite_ore_poor', 1, 'minecraft:cobbled_deepslate'],
    ['uraninite_ore', 'powah:uraninite_ore', 2, 'minecraft:cobblestone'],
    ['deepslate_uraninite_ore', 'powah:deepslate_uraninite_ore', 2, 'minecraft:cobbled_deepslate'],
    ['uraninite_ore_dense', 'powah:uraninite_ore_dense', 4, 'minecraft:cobblestone'],
    ['deepslate_uraninite_ore_dense', 'powah:deepslate_uraninite_ore_dense', 4, 'minecraft:cobbled_deepslate']
  ]
  powahOres.forEach(entry => {
    addCrushing('powah_' + entry[0], { item: entry[1] }, [
      { id: 'powah:uraninite_raw', count: entry[2] },
      { id: 'powah:uraninite_raw', count: 1, chance: 0.5 },
      { id: 'create:experience_nugget', count: 1, chance: 0.75 },
      { id: entry[3], count: 1, chance: 0.125 }
    ], 350)
  })

  // =========================================================================
  // 4. 烹饪 / 作物粉末（石磨 + 粉碎轮双支持，补齐原本仅砧板敲击或切石机的粉末）
  // =========================================================================
  // 下界乐事：子弹椒 → 胡椒粉（1x + 25% 1x，匹配原砧板产出）
  addMilling('pepper_powder_from_bullet_pepper', { item: 'mynethersdelight:bullet_pepper' }, [
    { id: 'mynethersdelight:pepper_powder', count: 1 },
    { id: 'mynethersdelight:pepper_powder', count: 1, chance: 0.25 }
  ], 100)

  // 不朽乐事：菅米 → 4× 菅米粉（匹配原砧板锤击产出）
  addMilling('trava_rice_flour', { item: 'immortalers_delight:travarice' }, [
    { id: 'immortalers_delight:trava_rice_flour', count: 4 }
  ], 150)

  // 赣味乐事：红薯（统一标签 #c:crops/sweet_potato）→ 红薯粉
  addMilling('sweet_potato_flour', { tag: 'c:crops/sweet_potato' }, [
    { id: 'gan_delight_reborn:sweet_potato_flour', count: 1 }
  ], 100, ['expandeddelight:sweet_potato'])

  console.info(`[UnboundCrushing] Registered ${added} Create milling/crushing compat recipes`)
})
