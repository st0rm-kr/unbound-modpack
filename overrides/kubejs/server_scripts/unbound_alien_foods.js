// Unbound Alien & Megastructure Delicacies — Crafting Recipes
ServerEvents.recipes(event => {
  event.shapeless('2x kubejs:lunar_selenite_mochi', [
    'unbound:alien_dust',
    'farmersdelight:cooked_rice',
    'minecraft:sugar',
    'minecraft:milk_bucket'
  ]).replaceIngredient('minecraft:milk_bucket', 'minecraft:bucket')

  event.shapeless('2x kubejs:martian_ember_skewer', [
    'unbound:firefruit',
    'minecraft:cooked_beef',
    'minecraft:stick',
    'farmersdelight:onion'
  ])

  event.shapeless('2x kubejs:jovian_ammonia_sorbet', [
    'unbound:ammonia_crystal',
    'unbound:cold_slime',
    'minecraft:sugar',
    'minecraft:bowl'
  ])

  event.shapeless('2x kubejs:thalassian_amber_sushi', [
    'unbound:amber_kelp',
    'unbound:crab_meat',
    'farmersdelight:cooked_rice',
    'farmersdelight:cooked_rice'
  ])

  event.shapeless('2x kubejs:zero_g_bubble_parfait', [
    'unbound:bubble_fruit',
    'unbound:floater_gel',
    'minecraft:sweet_berries',
    'minecraft:glass_bottle'
  ])

  event.shapeless('kubejs:abyssal_jelly_hotpot', [
    'unbound:deep_jelly',
    'unbound:brood_ember',
    'farmersdelight:cabbage',
    'minecraft:brown_mushroom',
    'minecraft:bowl'
  ])

  event.shapeless('2x kubejs:rift_chorus_star_tea', [
    'unbound:chorus_honey',
    'unbound:condensed_void',
    'farmersrespite:green_tea_leaves',
    'minecraft:glass_bottle'
  ])

  event.shaped('kubejs:solar_corona_feast', [
    'BFC',
    'RSR',
    'TDT'
  ], {
    B: 'unbound:bubble_fruit',
    F: 'unbound:firefruit',
    C: 'unbound:chorus_honey',
    R: 'farmersdelight:cooked_rice',
    S: 'unbound:fallen_star_core',
    T: 'unbound:amber_kelp',
    D: 'unbound:deep_jelly'
  })

  // --- Megastructure Gourmet Recipes (using unbound_mega exotic bonus drops) ---
  event.shapeless('2x kubejs:zero_g_starfruit_tart', [
    'unbound_mega:zero_g_starfruit',
    'unbound_mega:zero_g_starfruit',
    'farmersdelight:pie_crust',
    'minecraft:sugar',
    'farmersdelight:milk_bottle'
  ]).replaceIngredient('farmersdelight:milk_bottle', 'minecraft:glass_bottle')

  event.shapeless('2x kubejs:magma_truffle_ramen', [
    'unbound_mega:mantle_truffle',
    'unbound_mega:mantle_truffle',
    'farmersdelight:raw_pasta',
    'minecraft:cooked_beef',
    'farmersdelight:onion',
    'minecraft:bowl'
  ])

  event.shapeless('2x kubejs:void_frostberry_elixir', [
    'unbound_mega:void_frostberry',
    'unbound_mega:void_frostberry',
    'minecraft:chorus_fruit',
    'farmersrespite:green_tea_leaves',
    'minecraft:glass_bottle'
  ])

  event.shaped('kubejs:dyson_corona_banquet', [
    'ZCM',
    'RGR',
    'VSV'
  ], {
    Z: 'unbound_mega:zero_g_starfruit',
    C: 'unbound_mega:corona_pepper',
    M: 'unbound_mega:mantle_truffle',
    V: 'unbound_mega:void_frostberry',
    R: 'farmersdelight:cooked_rice',
    G: 'minecraft:golden_apple',
    S: 'unbound_mega:corona_pepper'
  })
})
