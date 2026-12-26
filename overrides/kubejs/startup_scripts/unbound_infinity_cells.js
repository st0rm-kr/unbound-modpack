// UNBOUND · 注册 18 种自定义 ME 无限元件（覆盖方块制造机全部其余 16 种产出 + 熔岩 + 泥土）
// 基于 ExtendedAE 原生 ItemInfinityCell (extendedae:custom_infinity_cell)，自动命名为「ME无限XX元件」
StartupEvents.registry('item', event => {
  // 1. 流体类：ME无限熔岩元件
  event.create('infinity_lava_cell', 'extendedae:custom_infinity_cell')
    .fluidType('minecraft:lava')
    .cellModel('extendedae:block/drive/infinity_water_cell')
    .texture('kubejs:item/infinity_lava_cell')

  // 2. 物品/方块类：泥土 + 方块制造机（CobbleGen Galore）其余全部 16 种有效产出
  const itemCells = [
    ['infinity_dirt_cell',              'minecraft:dirt'],
    ['infinity_stone_cell',             'minecraft:stone'],
    ['infinity_cobbled_deepslate_cell', 'minecraft:cobbled_deepslate'],
    ['infinity_granite_cell',           'minecraft:granite'],
    ['infinity_diorite_cell',           'minecraft:diorite'],
    ['infinity_andesite_cell',          'minecraft:andesite'],
    ['infinity_tuff_cell',              'minecraft:tuff'],
    ['infinity_basalt_cell',            'minecraft:basalt'],
    ['infinity_netherrack_cell',        'minecraft:netherrack'],
    ['infinity_obsidian_cell',          'minecraft:obsidian'],
    ['infinity_sky_dust_cell',          'ae2:sky_dust'],
    ['infinity_asurine_cell',           'create:asurine'],
    ['infinity_crimsite_cell',          'create:crimsite'],
    ['infinity_limestone_cell',         'create:limestone'],
    ['infinity_ochrum_cell',            'create:ochrum'],
    ['infinity_scoria_cell',            'create:scoria'],
    ['infinity_veridium_cell',          'create:veridium']
  ]

  for (let i = 0; i < itemCells.length; i++) {
    let cellId = itemCells[i][0]
    let targetItem = itemCells[i][1]
    event.create(cellId, 'extendedae:custom_infinity_cell')
      .itemType(targetItem)
      .cellModel('extendedae:block/drive/infinity_cobblestone_cell')
      .texture('kubejs:item/' + cellId)
  }
})
