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

  // 汤姆的简易存储（Tom's Simple Storage）全系配方纯木简化：去除末影珍珠、钻石、红石比较器、荧石粉、下界合金、铁漏斗与命名牌门槛，全套仅需木头衍生品即可制造
  const replaceTomsShaped = (recipeId, output, pattern, key) => {
    const outId = output.includes(' ') ? output.split(' ')[1] : output
    if (!Item.exists(outId)) return
    event.remove({ id: recipeId })
    event.shaped(output, pattern, key).id(recipeId)
  }
  const replaceTomsShapeless = (recipeId, output, inputs) => {
    const outId = output.includes(' ') ? output.split(' ')[1] : output
    if (!Item.exists(outId)) return
    event.remove({ id: recipeId })
    event.shapeless(output, inputs).id(recipeId)
  }

  // 1. 存储连接器：原木 + 木板 + 木箱 + 工作台
  replaceTomsShaped('toms_storage:inventory_connector', 'toms_storage:inventory_connector', [
    'LPL',
    'CWC',
    'LPL'
  ], {
    L: '#minecraft:logs',
    P: '#minecraft:planks',
    C: '#c:chests/wooden',
    W: 'minecraft:crafting_table'
  })

  // 2. 存储终端：木板 + 木按钮 + 木箱 + 木活板门
  replaceTomsShaped('toms_storage:storage_terminal', 'toms_storage:storage_terminal', [
    'PBP',
    'CTC',
    'PBP'
  ], {
    P: '#minecraft:planks',
    B: '#minecraft:wooden_buttons',
    C: '#c:chests/wooden',
    T: '#minecraft:wooden_trapdoors'
  })

  // 3. 合成终端：存储终端 + 工作台
  if (Item.exists('toms_storage:storage_terminal')) {
    replaceTomsShapeless('toms_storage:crafting_terminal', 'toms_storage:crafting_terminal', [
      'toms_storage:storage_terminal',
      'minecraft:crafting_table'
    ])
  }

  // 4. 存储线缆连接器：存储线缆 + 木箱 + 木棍 + 木板 + 原木
  if (Item.exists('toms_storage:inventory_cable')) {
    replaceTomsShaped('toms_storage:inventory_cable_connector', 'toms_storage:inventory_cable_connector', [
      ' SP',
      'KCL',
      ' SP'
    ], {
      K: 'toms_storage:inventory_cable',
      C: '#c:chests/wooden',
      P: '#minecraft:planks',
      S: '#c:rods/wooden',
      L: '#minecraft:logs'
    })
  }

  // 5. 存储接口：木板 + 木活板门 + 木箱 + 木按钮
  replaceTomsShaped('toms_storage:inventory_interface', 'toms_storage:inventory_interface', [
    'PTP',
    'TCT',
    'PBP'
  ], {
    P: '#minecraft:planks',
    T: '#minecraft:wooden_trapdoors',
    C: '#c:chests/wooden',
    B: '#minecraft:wooden_buttons'
  })

  // 6. 无线终端：存储终端 + 木棍 + 木按钮 + 木板
  if (Item.exists('toms_storage:storage_terminal')) {
    replaceTomsShaped('toms_storage:wireless_terminal', 'toms_storage:wireless_terminal', [
      'SBS',
      'PTP',
      'SPS'
    ], {
      T: 'toms_storage:storage_terminal',
      P: '#minecraft:planks',
      S: '#c:rods/wooden',
      B: '#minecraft:wooden_buttons'
    })
  }

  // 7. 高级无线终端：移除下界合金锻造模板升级，改为无线终端 + 原木 + 木箱 + 木棍直接合成
  if (Item.exists('toms_storage:wireless_terminal')) {
    replaceTomsShaped('toms_storage:adv_wireless_terminal', 'toms_storage:adv_wireless_terminal', [
      'LSL',
      'CWC',
      'LSL'
    ], {
      W: 'toms_storage:wireless_terminal',
      L: '#minecraft:logs',
      C: '#c:chests/wooden',
      S: '#c:rods/wooden'
    })
  }

  // 8. 基础存储漏斗：木板 + 存储线缆 + 木碗
  if (Item.exists('toms_storage:inventory_cable')) {
    replaceTomsShaped('toms_storage:basic_inventory_hopper', 'toms_storage:basic_inventory_hopper', [
      'PKP',
      ' B '
    ], {
      P: '#minecraft:planks',
      K: 'toms_storage:inventory_cable',
      B: 'minecraft:bowl'
    })
  }

  // 9. 存储状态发信器：木按钮 + 木板 + 存储线缆 + 木质压力板
  if (Item.exists('toms_storage:inventory_cable')) {
    replaceTomsShaped('toms_storage:level_emitter', 'toms_storage:level_emitter', [
      ' B ',
      'PKP',
      ' Q '
    ], {
      P: '#minecraft:planks',
      K: 'toms_storage:inventory_cable',
      B: '#minecraft:wooden_buttons',
      Q: '#minecraft:wooden_pressure_plates'
    })
  }

  // 10. 物品资料柜：原木 + 木板 + 3× 木箱
  replaceTomsShaped('toms_storage:filing_cabinet', 'toms_storage:filing_cabinet', [
    'LCL',
    'PCP',
    'LCL'
  ], {
    L: '#minecraft:logs',
    P: '#minecraft:planks',
    C: '#c:chests/wooden'
  })

  // 11. 物品筛选器：木棍 + 木活板门 + 木板
  replaceTomsShaped('toms_storage:item_filter', 'toms_storage:item_filter', [
    'STS',
    'TPT',
    'STS'
  ], {
    S: '#c:rods/wooden',
    T: '#minecraft:wooden_trapdoors',
    P: '#minecraft:planks'
  })

  // 12. 多态物品筛选器：物品筛选器 + 木按钮 + 木箱
  if (Item.exists('toms_storage:item_filter')) {
    replaceTomsShapeless('toms_storage:poly_item_filter', 'toms_storage:polymorphic_item_filter', [
      'toms_storage:item_filter',
      '#minecraft:wooden_buttons',
      '#c:chests/wooden'
    ])
  }

  // 13. 标签物品筛选器：物品筛选器 + 木质告示牌
  if (Item.exists('toms_storage:item_filter')) {
    replaceTomsShapeless('toms_storage:tag_item_filter', 'toms_storage:tag_item_filter', [
      'toms_storage:item_filter',
      '#minecraft:signs'
    ])
  }

  // 14. 喷漆套件：存储桥连器 + 木棍 + 木碗 + 木板
  if (Item.exists('toms_storage:trim')) {
    replaceTomsShaped('toms_storage:paint_kit', 'toms_storage:paint_kit', [
      ' T ',
      'SBS',
      ' P '
    ], {
      T: '#toms_storage:trims',
      S: '#c:rods/wooden',
      B: 'minecraft:bowl',
      P: '#minecraft:planks'
    })
  }
})
