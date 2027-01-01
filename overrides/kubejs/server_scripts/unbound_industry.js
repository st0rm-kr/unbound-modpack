// 无垠 · 工业配方。保留最初的手工路线和首航成本。
// 铜制件接受统一铜板标签；蒙皮板保留 Unbound 原版 3 铁锭 → 4 蒙皮板配方，避免与动力冲压机压铁板冲突。
ServerEvents.recipes(event => {
  const recipes = [
    {"id":"rolled_tube","output":"unbound:copper_tube","count":1,"pattern":["CCC"],"key":{"C":"#c:plates/copper"}},
    {"id":"stamped_gears","output":"unbound:copper_gear","count":2,"pattern":[" C ","CNC"],"key":{"C":"#c:plates/copper","N":"minecraft:iron_nugget"}},
    {"id":"valve","output":"unbound:valve","count":1,"pattern":["CNC","CLC"],"key":{"C":"#c:plates/copper","N":"minecraft:iron_nugget","L":"minecraft:lever"}},
    {"id":"titanium_beams","output":"dysoncubeproject:beam","count":48,"pattern":[" P ","ATA","PDP"],"key":{"P":"create:iron_sheet","A":"create:andesite_alloy","T":"#c:ingots/titanium","D":"ae2:calculation_processor"}},
    {"id":"titanium_sails","output":"dysoncubeproject:solar_sail","count":64,"pattern":["GCG","LTA","GCG"],"key":{"G":"minecraft:glass_pane","C":"#c:plates/copper","L":"ae2:logic_processor","T":"#c:ingots/titanium","A":"powah:capacitor_basic"}}
  ]

  recipes.forEach(row => {
    const id = 'unbound:industry/' + row.id
    event.shaped(Item.of(row.output, row.count), row.pattern, row.key).id(id)
  })

  // 机械动力鼓风机烟熏（Bulk Smoking，兼容原版烟熏炉）：腐肉 → 皮革
  event.smoking('minecraft:leather', 'minecraft:rotten_flesh').id('unbound:industry/smoke_rotten_flesh_to_leather')

  // 出货箱配方轻量化：去除原版 4 绿宝石 + 2 钻石门槛，前期木板 + 木箱 + 铁锭即可制作
  if (Item.exists('shipping_box:shipping_box')) {
    event.remove({ id: 'shipping_box:shipping_box' })
    event.shaped('shipping_box:shipping_box', [
      'PIP',
      'PCP',
      'PPP'
    ], {
      P: '#minecraft:planks',
      I: '#c:ingots/iron',
      C: '#c:chests/wooden'
    }).id('shipping_box:shipping_box')
  }

  // 修复 Expanded Delight 覆写农夫乐事「小麦 + 水桶 → 面团」导致必须加盐且耗水的问题：
  // 1) 恢复农夫乐事原版 farmersdelight:dough 动态配方（任意 1~8 小麦 + 水桶 → 等量面团，不耗水）
  // 2) 额外补一条 JEI 可见的无序工作台配方（3 小麦 + 水桶 → 3 面团，keepIngredient 不耗水），方便在 JEI 直观查到
  if (Item.exists('farmersdelight:wheat_dough')) {
    event.remove({ id: 'farmersdelight:wheat_dough_from_water' })
    event.custom({
      type: 'farmersdelight:dough',
      category: 'misc'
    }).id('farmersdelight:wheat_dough_from_water')

    event.shapeless('3x farmersdelight:wheat_dough', [
      'minecraft:water_bucket',
      '#c:crops/wheat',
      '#c:crops/wheat',
      '#c:crops/wheat'
    ]).keepIngredient('minecraft:water_bucket').id('unbound:industry/wheat_dough_from_water_jei')
  }

  // AE2 通用压印模板（kubejs:universal_press）：可由 4 块基础压印模板 + 铁块合成，亦可在商店「③ 能源与网络」直接购买
  if (Item.exists('kubejs:universal_press')) {
    if (Item.exists('ae2:logic_processor_press') && Item.exists('ae2:calculation_processor_press')
        && Item.exists('ae2:engineering_processor_press') && Item.exists('ae2:silicon_press')) {
      event.shaped('kubejs:universal_press', [
        ' L ',
        'CIB',
        ' S '
      ], {
        L: 'ae2:logic_processor_press',
        C: 'ae2:calculation_processor_press',
        B: 'ae2:engineering_processor_press',
        S: 'ae2:silicon_press',
        I: 'minecraft:iron_block'
      }).id('unbound:industry/universal_press_craft')
    }

    var pressSpecs = [
      { id: 'logic', mid: { tag: 'c:ingots/gold' }, out: 'ae2:printed_logic_processor' },
      { id: 'calculation', mid: { tag: 'c:gems/certus_quartz' }, out: 'ae2:printed_calculation_processor' },
      { id: 'engineering', mid: { tag: 'c:gems/diamond' }, out: 'ae2:printed_engineering_processor' },
      { id: 'silicon', mid: { tag: 'c:silicon' }, out: 'ae2:printed_silicon' },
      { id: 'concurrent', mid: { tag: 'c:gems/entro' }, out: 'extendedae:concurrent_processor_print' }
    ]
    pressSpecs.forEach(spec => {
      if (Item.exists(spec.out)) {
        event.custom({
          type: 'ae2:inscriber',
          mode: 'inscribe',
          ingredients: {
            top: { item: 'kubejs:universal_press' },
            middle: spec.mid
          },
          result: { id: spec.out, count: 1 }
        }).id('unbound:industry/universal_press_' + spec.id)
      }
    })
  }

  // [IP] 工业平台：仅通过无垠星际商行「② 机械与物流」售卖，不开放合成配方
  event.remove({ mod: 'industrial_platform' })

  // 亚麻纤维（silentgear:flax_fiber）与双亚麻种子互通：
  // 解决野外常见的补充模组亚麻（supplementaries:flax）无法加工为寂静装备亚麻纤维的问题
  if (Item.exists('supplementaries:flax') && Item.exists('silentgear:flax_fiber')) {
    // 1) 工作台 2x 亚麻 -> 2x 亚麻纤维（避开 1x 亚麻 -> 线 与 3x3 -> 亚麻块 的既有配方）
    event.shapeless('2x silentgear:flax_fiber', [
      'supplementaries:flax',
      'supplementaries:flax'
    ]).id('unbound:industry/flax_fiber_from_supplementaries_flax')

    // 2) 农夫乐事砧板刀切：1x 亚麻 -> 2x 亚麻纤维
    event.custom({
      type: 'farmersdelight:cutting',
      ingredients: [{ item: 'supplementaries:flax' }],
      tool: { tag: 'c:tools/knife' },
      result: [{ item: { id: 'silentgear:flax_fiber', count: 2 } }]
    }).id('unbound:industry/cutting_flax_to_flax_fiber')

    // 3) 机械动力石磨：1x 亚麻 -> 2x 亚麻纤维（额外 50% 概率 +1）
    event.custom({
      type: 'create:milling',
      ingredients: [{ item: 'supplementaries:flax' }],
      processing_time: 50,
      results: [
        { id: 'silentgear:flax_fiber', count: 2 },
        { id: 'silentgear:flax_fiber', count: 1, chance: 0.5 }
      ]
    }).id('unbound:industry/milling_flax_to_flax_fiber')
  }

  // 两种亚麻种子工作台 1:1 双向互转（保留各自独立种植机制，方便玩家按需切换）
  if (Item.exists('supplementaries:flax_seeds') && Item.exists('silentgear:flax_seeds')) {
    event.shapeless('silentgear:flax_seeds', ['supplementaries:flax_seeds'])
      .id('unbound:industry/flax_seeds_supp_to_sgear')
    event.shapeless('supplementaries:flax_seeds', ['silentgear:flax_seeds'])
      .id('unbound:industry/flax_seeds_sgear_to_supp')
  }

  // 补齐 Unbound 轨道/巨构核心依赖但原版仅限拆解残骸/建筑获取的结构方块配方，确保全部 18 种轨道基站（含反重力施工场基站）与恒星熔炉核心可 100% 工业量产
  if (Item.exists('unbound:hull_rib') && Item.exists('unbound:hull_plate')) {
    event.shaped('4x unbound:hull_rib', [
      'PIP',
      'I I',
      'PIP'
    ], {
      P: 'unbound:hull_plate',
      I: '#c:ingots/iron'
    }).id('unbound:industry/hull_rib')
  }

  if (Item.exists('unbound:dark_plating') && Item.exists('unbound:hull_plate')) {
    event.shaped('4x unbound:dark_plating', [
      'PDP',
      'D D',
      'PDP'
    ], {
      P: 'unbound:hull_plate',
      D: 'minecraft:deepslate_bricks'
    }).id('unbound:industry/dark_plating')
  }

  if (Item.exists('unbound:gilded_furnace_bricks')) {
    event.shaped('4x unbound:gilded_furnace_bricks', [
      'BGB',
      'G G',
      'BGB'
    ], {
      B: 'minecraft:deepslate_bricks',
      G: '#c:ingots/gold'
    }).id('unbound:industry/gilded_furnace_bricks')
  }

  if (Item.exists('unbound:gilded_furnace_lamp') && Item.exists('unbound:gilded_furnace_bricks')) {
    event.shaped('2x unbound:gilded_furnace_lamp', [
      ' B ',
      'BLB',
      ' B '
    ], {
      B: 'unbound:gilded_furnace_bricks',
      L: 'minecraft:glowstone'
    }).id('unbound:industry/gilded_furnace_lamp')
  }

  // 简化探险家指南针配方：移除易迷惑的“自己合自己”重置配方，并将四角蜘蛛网 + 裂纹石砖替换为 4× 线 + 4× 铁锭 + 1× 指南针
  if (Item.exists('explorerscompass:explorerscompass')) {
    event.remove({ id: 'explorerscompass:explorers_compass' })
    event.remove({ id: 'explorerscompass:repair_explorers_compass' })
    event.shaped('explorerscompass:explorerscompass', [
      'SIS',
      'ICI',
      'SIS'
    ], {
      S: '#c:strings',
      I: '#c:ingots/iron',
      C: 'minecraft:compass'
    }).id('explorerscompass:explorers_compass')
  }

  // TaCZ 全类型创造弹药盒：4× 下界合金锭 + 2× 下界之星 + 2× 钻石块 + 1× 任意弹药盒 → 全类型创造弹药盒（无限供应全枪械弹药）
  if (Item.exists('tacz:ammo_box')) {
    event.custom({
      type: 'minecraft:crafting_shaped',
      category: 'equipment',
      pattern: [
        'NSN',
        'DAD',
        'NSN'
      ],
      key: {
        N: { tag: 'c:ingots/netherite' },
        S: { item: 'minecraft:nether_star' },
        D: { item: 'minecraft:diamond_block' },
        A: { item: 'tacz:ammo_box' }
      },
      result: {
        id: 'tacz:ammo_box',
        count: 1,
        components: {
          'minecraft:custom_data': '{AllTypeCreative:1b}'
        }
      }
    }).id('unbound:industry/tacz_all_type_creative_ammo_box')
  }
})
