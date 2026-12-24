// 无垠 · 工业配方。保留最初的手工路线和首航成本。
// 辊压机再压一遍铁板成型。铜制件接受统一铜板标签。
ServerEvents.recipes(event => {
  const recipes = [
    {"id":"hull_press","output":"unbound:hull_plate","count":2,"press":"create:iron_sheet"},
    {"id":"rolled_tube","output":"unbound:copper_tube","count":1,"pattern":["CCC"],"key":{"C":"#c:plates/copper"}},
    {"id":"stamped_gears","output":"unbound:copper_gear","count":2,"pattern":[" C ","CNC"],"key":{"C":"#c:plates/copper","N":"minecraft:iron_nugget"}},
    {"id":"valve","output":"unbound:valve","count":1,"pattern":["CNC","CLC"],"key":{"C":"#c:plates/copper","N":"minecraft:iron_nugget","L":"minecraft:lever"}},
    {"id":"titanium_beams","output":"dysoncubeproject:beam","count":48,"pattern":[" P ","ATA","PDP"],"key":{"P":"create:iron_sheet","A":"create:andesite_alloy","T":"#c:ingots/titanium","D":"ae2:calculation_processor"}},
    {"id":"titanium_sails","output":"dysoncubeproject:solar_sail","count":64,"pattern":["GCG","LTA","GCG"],"key":{"G":"minecraft:glass_pane","C":"#c:plates/copper","L":"ae2:logic_processor","T":"#c:ingots/titanium","A":"powah:capacitor_basic"}}
  ]

  recipes.forEach(row => {
    const id = 'unbound:industry/' + row.id
    if (row.press) {
      event.custom({
        type: 'create:pressing',
        ingredients: [{item: row.press}],
        results: [{id: row.output, count: row.count}]
      }).id(id)
    } else {
      event.shaped(Item.of(row.output, row.count), row.pattern, row.key).id(id)
    }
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
})
