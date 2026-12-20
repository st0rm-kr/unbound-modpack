// 无垠 · 第一束星光。替换原 ID，保留原有进度、JEI 和配方书引用。
ServerEvents.recipes(event => {
  const dcp = 'dysoncubeproject:'
  function replace(name, count, rows, key) {
    const id = dcp + name
    event.remove({ id: id })
    event.shaped(Item.of(id, count), rows, key).id(id)
  }

  // 手工路线。铁、铜和玻璃在主世界即可获得。
  replace('beam', 4, ['NI', 'IN'], {
    N: 'minecraft:iron_nugget', I: 'minecraft:iron_ingot'
  })
  replace('solar_sail', 6, ['GCG', ' R '], {
    G: 'minecraft:glass_pane', C: 'minecraft:copper_ingot', R: 'minecraft:redstone'
  })
  replace('em_railejector_controller', 1, [' IR', 'CBI', 'SSS'], {
    I: 'minecraft:iron_ingot', R: 'minecraft:redstone', C: 'minecraft:copper_ingot',
    B: dcp + 'beam', S: 'minecraft:stone_slab'
  })
  replace('ray_receiver_controller', 1, ['S S', 'CBC', 'III'], {
    S: dcp + 'solar_sail', C: 'minecraft:copper_ingot', B: dcp + 'beam', I: 'minecraft:iron_ingot'
  })

  // 机械动力压板后可批量加工。保留原模组两种包裹和发射规则。
  event.shaped(Item.of(dcp + 'beam', 16), ['PAP', 'N N'], {
    P: 'create:iron_sheet', A: 'create:andesite_alloy', N: 'minecraft:iron_nugget'
  }).id('unbound:dyson/beam_batch')
  event.shaped(Item.of(dcp + 'solar_sail', 24), ['GPG', ' L ', 'GPG'], {
    G: 'minecraft:glass_pane', P: 'create:copper_sheet', L: 'minecraft:lapis_lazuli'
  }).id('unbound:dyson/solar_sail_batch')
})
