// UNBOUND · 18 种自定义 ME 无限元件合成配方
// 参照 ExtendedAE 原版 ME无限水/圆石元件（石英玻璃 + 16k组件 + 钻石），方块制造机产出线额外结合任意方块制造机
ServerEvents.recipes(event => {
  // 1. ME无限熔岩元件（与 ME无限水元件 对称）
  if (Item.exists('kubejs:infinity_lava_cell') && Item.exists('ae2:quartz_glass') && Item.exists('ae2:cell_component_16k')) {
    event.shaped('kubejs:infinity_lava_cell', [
      'CLC',
      'LXL',
      'III'
    ], {
      C: 'ae2:quartz_glass',
      L: 'minecraft:lava_bucket',
      X: 'ae2:cell_component_16k',
      I: '#c:gems/diamond'
    }).id('unbound:ae2/infinity_lava_cell')
  }

  // 2. ME无限泥土元件
  if (Item.exists('kubejs:infinity_dirt_cell') && Item.exists('ae2:quartz_glass') && Item.exists('ae2:cell_component_16k')) {
    event.shaped('kubejs:infinity_dirt_cell', [
      'CMC',
      'MXM',
      'III'
    ], {
      C: 'ae2:quartz_glass',
      M: 'minecraft:dirt',
      X: 'ae2:cell_component_16k',
      I: '#c:gems/diamond'
    }).id('unbound:ae2/infinity_dirt_cell')
  }

  // 3. 方块制造机（CobbleGen Galore）全系 16 种其余产出对应 ME无限元件
  const blockgenCells = [
    ['kubejs:infinity_stone_cell',             'minecraft:stone'],
    ['kubejs:infinity_cobbled_deepslate_cell', 'minecraft:cobbled_deepslate'],
    ['kubejs:infinity_granite_cell',           'minecraft:granite'],
    ['kubejs:infinity_diorite_cell',           'minecraft:diorite'],
    ['kubejs:infinity_andesite_cell',          'minecraft:andesite'],
    ['kubejs:infinity_tuff_cell',              'minecraft:tuff'],
    ['kubejs:infinity_basalt_cell',            'minecraft:basalt'],
    ['kubejs:infinity_netherrack_cell',        'minecraft:netherrack'],
    ['kubejs:infinity_obsidian_cell',          'minecraft:obsidian'],
    ['kubejs:infinity_sky_dust_cell',          'ae2:sky_dust'],
    ['kubejs:infinity_asurine_cell',           'create:asurine'],
    ['kubejs:infinity_crimsite_cell',          'create:crimsite'],
    ['kubejs:infinity_limestone_cell',         'create:limestone'],
    ['kubejs:infinity_ochrum_cell',            'create:ochrum'],
    ['kubejs:infinity_scoria_cell',            'create:scoria'],
    ['kubejs:infinity_veridium_cell',          'create:veridium']
  ]

  if (Item.exists('ae2:quartz_glass') && Item.exists('ae2:cell_component_16k')) {
    for (let i = 0; i < blockgenCells.length; i++) {
      let cellId = blockgenCells[i][0]
      let targetItem = blockgenCells[i][1]
      if (!Item.exists(cellId) || !Item.exists(targetItem)) continue
      let shortName = cellId.replace('kubejs:', '')
      event.shaped(cellId, [
        'CMC',
        'MXM',
        'IGI'
      ], {
        C: 'ae2:quartz_glass',
        M: targetItem,
        X: 'ae2:cell_component_16k',
        I: '#c:gems/diamond',
        G: '#cobblegengalore:block_generators'
      }).id('unbound:ae2/' + shortName)
    }
  }
})
