// UNBOUND · 中华街头名小吃与八大菜系精选（16 款原创食物，兼容 Spice of Life 吃新食物叠血上限）
StartupEvents.registry('item', event => {
  // 半成品：手工宽板面（可用工作台/机械动力辊压切割制作）
  event.create('kubejs:board_noodles').maxStackSize(64)

  const registerDish = (id, hunger, sat, rarity, effects, fast, maxStack) => {
    let builder = event.create(id)
      .rarity(rarity)
      .maxStackSize(maxStack || 16)
      .food(food => {
        food.nutrition(hunger).saturation(sat)
        if (fast) food.fastToEat()
        effects.forEach(e => food.effect(e[0], e[1], e[2], e[3]))
      })
    return builder
  }

  registerDish('kubejs:anhui_beef_board_noodles', 14, 1.1, 'rare', [
    ['minecraft:strength', 3600, 0, 1.0],
    ['farmersdelight:comfort', 4800, 0, 1.0]
  ], false, 16)

  registerDish('kubejs:wuhan_hot_dry_noodles', 12, 1.0, 'uncommon', [
    ['minecraft:speed', 3000, 0, 1.0],
    ['farmersdelight:nourishment', 3600, 0, 1.0]
  ], false, 16)

  registerDish('kubejs:liuzhou_luosifen', 14, 1.0, 'rare', [
    ['minecraft:haste', 3600, 0, 1.0],
    ['farmersdelight:comfort', 4800, 0, 1.0]
  ], false, 16)

  registerDish('kubejs:xian_roujiamo', 11, 1.0, 'uncommon', [
    ['minecraft:resistance', 2400, 0, 1.0]
  ], false, 32)

  registerDish('kubejs:tianjin_jianbing', 10, 0.9, 'uncommon', [
    ['minecraft:haste', 2400, 0, 1.0]
  ], true, 32)

  registerDish('kubejs:shanghai_xiaolongbao', 10, 1.0, 'uncommon', [
    ['minecraft:regeneration', 400, 0, 1.0],
    ['farmersdelight:comfort', 2400, 0, 1.0]
  ], true, 32)

  registerDish('kubejs:chongqing_tripe_hotpot', 16, 1.2, 'epic', [
    ['minecraft:fire_resistance', 4800, 0, 1.0],
    ['minecraft:strength', 3600, 1, 1.0],
    ['farmersdelight:nourishment', 6000, 0, 1.0]
  ], false, 16)

  registerDish('kubejs:beijing_tanghulu', 6, 0.7, 'common', [
    ['minecraft:speed', 1800, 0, 1.0]
  ], true, 64)

  registerDish('kubejs:yangzhou_fried_rice', 13, 1.1, 'uncommon', [
    ['farmersdelight:nourishment', 4800, 0, 1.0]
  ], false, 16)

  registerDish('kubejs:sichuan_mapo_tofu', 12, 1.0, 'uncommon', [
    ['minecraft:fire_resistance', 2400, 0, 1.0],
    ['farmersdelight:comfort', 3600, 0, 1.0]
  ], false, 16)

  registerDish('kubejs:kung_pao_chicken', 13, 1.1, 'uncommon', [
    ['minecraft:strength', 2400, 0, 1.0],
    ['farmersdelight:nourishment', 3600, 0, 1.0]
  ], false, 16)

  registerDish('kubejs:suancai_fish', 14, 1.1, 'rare', [
    ['minecraft:water_breathing', 3600, 0, 1.0],
    ['farmersdelight:comfort', 4800, 0, 1.0]
  ], false, 16)

  registerDish('kubejs:cantonese_char_siu_bao', 9, 0.9, 'common', [
    ['farmersdelight:comfort', 2400, 0, 1.0]
  ], true, 32)

  registerDish('kubejs:teppanyaki_squid_skewer', 9, 0.9, 'uncommon', [
    ['minecraft:speed', 1800, 0, 1.0],
    ['minecraft:dolphins_grace', 1800, 0, 1.0]
  ], true, 32)

  registerDish('kubejs:iced_sour_plum_soup', 6, 0.8, 'uncommon', [
    ['minecraft:fire_resistance', 3600, 0, 1.0],
    ['minecraft:haste', 2400, 0, 1.0]
  ], true, 16)
})
