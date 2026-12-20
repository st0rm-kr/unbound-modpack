// Unbound Alien & Megastructure Delicacies — Space Culinary Progression
// Compatible with Spice of Life: Carrot Edition & Shipping Box virtual currency
StartupEvents.registry('item', event => {
  const registerAlienFood = (id, hunger, sat, rarity, effects, fast) => {
    let builder = event.create(id)
      .rarity(rarity)
      .maxStackSize(16)
      .food(food => {
        food.nutrition(hunger).saturation(sat).alwaysEdible()
        if (fast) food.fastToEat()
        effects.forEach(e => food.effect(e[0], e[1], e[2], e[3]))
      })
    return builder
  }

  // --- Tier 1–2 Planetary Delicacies ---
  registerAlienFood('kubejs:lunar_selenite_mochi', 8, 0.9, 'uncommon', [
    ['minecraft:night_vision', 3600, 0, 1.0],
    ['minecraft:slow_falling', 2400, 0, 1.0],
    ['minecraft:jump_boost', 2400, 1, 1.0]
  ], true)

  registerAlienFood('kubejs:martian_ember_skewer', 10, 1.0, 'uncommon', [
    ['minecraft:fire_resistance', 6000, 0, 1.0],
    ['minecraft:strength', 3600, 1, 1.0]
  ], false)

  registerAlienFood('kubejs:jovian_ammonia_sorbet', 8, 0.9, 'rare', [
    ['minecraft:speed', 4800, 1, 1.0],
    ['minecraft:haste', 4800, 1, 1.0]
  ], true)

  registerAlienFood('kubejs:thalassian_amber_sushi', 11, 1.1, 'rare', [
    ['minecraft:water_breathing', 7200, 0, 1.0],
    ['minecraft:dolphins_grace', 4800, 0, 1.0],
    ['minecraft:night_vision', 4800, 0, 1.0]
  ], false)

  registerAlienFood('kubejs:zero_g_bubble_parfait', 9, 1.0, 'rare', [
    ['minecraft:regeneration', 600, 1, 1.0],
    ['minecraft:jump_boost', 4800, 1, 1.0]
  ], true)

  registerAlienFood('kubejs:abyssal_jelly_hotpot', 14, 1.2, 'rare', [
    ['minecraft:absorption', 4800, 1, 1.0],
    ['minecraft:resistance', 4800, 0, 1.0],
    ['minecraft:fire_resistance', 4800, 0, 1.0]
  ], false)

  registerAlienFood('kubejs:rift_chorus_star_tea', 10, 1.1, 'epic', [
    ['minecraft:resistance', 3600, 1, 1.0],
    ['minecraft:haste', 6000, 1, 1.0],
    ['minecraft:night_vision', 7200, 0, 1.0]
  ], true)

  registerAlienFood('kubejs:solar_corona_feast', 18, 1.5, 'epic', [
    ['minecraft:absorption', 6000, 3, 1.0],
    ['minecraft:strength', 6000, 1, 1.0],
    ['minecraft:speed', 6000, 1, 1.0],
    ['minecraft:resistance', 4800, 1, 1.0],
    ['minecraft:regeneration', 1200, 1, 1.0]
  ], false)

  // --- Tier 3–4 Megastructure Gourmet Cuisine ---
  registerAlienFood('kubejs:zero_g_starfruit_tart', 14, 1.4, 'rare', [
    ['minecraft:slow_falling', 9600, 0, 1.0],
    ['minecraft:jump_boost', 9600, 2, 1.0],
    ['minecraft:speed', 9600, 1, 1.0],
    ['minecraft:regeneration', 900, 1, 1.0]
  ], true)

  registerAlienFood('kubejs:magma_truffle_ramen', 16, 1.5, 'epic', [
    ['minecraft:fire_resistance', 14400, 0, 1.0],
    ['minecraft:haste', 12000, 2, 1.0],
    ['minecraft:strength', 12000, 1, 1.0],
    ['minecraft:absorption', 9600, 2, 1.0]
  ], false)

  registerAlienFood('kubejs:void_frostberry_elixir', 12, 1.3, 'epic', [
    ['minecraft:night_vision', 18000, 0, 1.0],
    ['minecraft:resistance', 12000, 1, 1.0],
    ['minecraft:haste', 12000, 2, 1.0],
    ['minecraft:luck', 18000, 1, 1.0]
  ], true)

  registerAlienFood('kubejs:dyson_corona_banquet', 20, 2.0, 'epic', [
    ['minecraft:absorption', 18000, 4, 1.0],
    ['minecraft:strength', 18000, 2, 1.0],
    ['minecraft:speed', 18000, 2, 1.0],
    ['minecraft:haste', 18000, 2, 1.0],
    ['minecraft:resistance', 18000, 1, 1.0],
    ['minecraft:regeneration', 2400, 1, 1.0],
    ['minecraft:fire_resistance', 18000, 0, 1.0]
  ], false)
})
