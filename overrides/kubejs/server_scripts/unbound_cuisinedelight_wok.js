// UNBOUND · Cuisine Delight（烹饪乐事）全套菜肴接入森罗物语炒锅（kaleidoscope_cookery:pot）
// 搭配 CuisineDelightFoodMixin，让所有炒饭、炒意面、炒时蔬、炒肉、炒海鲜均可用炒锅翻炒出锅并直接食用！
ServerEvents.recipes(event => {
  const CD_WOK_RECIPES = [
    // 炒饭系列
    {
      id: 'fried_rice',
      ingredients: ['#c:foods/cooked_rice', '#c:eggs', '#c:crops/onion'],
      time: 180, stir: 3
    },
    {
      id: 'mixed_fried_rice',
      ingredients: ['#c:foods/cooked_rice', '#c:eggs', '#c:foods/raw_pork', '#c:foods/raw_fish', '#c:foods/vegetable'],
      time: 220, stir: 4
    },
    {
      id: 'ham_fried_rice',
      ingredients: ['#c:foods/cooked_rice', 'farmersdelight:ham', '#c:eggs'],
      time: 200, stir: 3
    },
    {
      id: 'meat_fried_rice',
      ingredients: ['#c:foods/cooked_rice', '#c:foods/raw_meat', '#c:eggs'],
      time: 200, stir: 3
    },
    {
      id: 'seafood_fried_rice',
      ingredients: ['#c:foods/cooked_rice', '#c:foods/raw_fish', '#c:eggs'],
      time: 200, stir: 3
    },
    {
      id: 'vegetable_fried_rice',
      ingredients: ['#c:foods/cooked_rice', '#c:foods/vegetable', '#c:crops/carrot'],
      time: 180, stir: 3
    },

    // 意面系列
    {
      id: 'fried_pasta',
      ingredients: ['#c:foods/raw_pasta', '#c:crops/tomato', '#c:crops/onion'],
      time: 180, stir: 3
    },
    {
      id: 'mixed_pasta',
      ingredients: ['#c:foods/raw_pasta', '#c:foods/raw_meat', '#c:foods/raw_fish', '#c:foods/vegetable'],
      time: 220, stir: 4
    },
    {
      id: 'meat_pasta',
      ingredients: ['#c:foods/raw_pasta', '#c:foods/raw_beef', '#c:crops/tomato'],
      time: 200, stir: 3
    },
    {
      id: 'seafood_pasta',
      ingredients: ['#c:foods/raw_pasta', '#c:foods/raw_fish', '#c:crops/tomato'],
      time: 200, stir: 3
    },
    {
      id: 'vegetable_pasta',
      ingredients: ['#c:foods/raw_pasta', '#c:foods/vegetable', '#c:crops/tomato'],
      time: 180, stir: 3
    },

    // 小炒肉 / 海鲜 / 时蔬系列
    {
      id: 'meat_platter',
      ingredients: ['#c:foods/raw_pork', '#c:foods/raw_meat', '#c:crops/chili_pepper'],
      time: 200, stir: 3
    },
    {
      id: 'meat_with_vegetables',
      ingredients: ['#c:foods/raw_meat', '#c:foods/vegetable', '#c:crops/onion'],
      time: 200, stir: 3
    },
    {
      id: 'meat_with_seafood',
      ingredients: ['#c:foods/raw_meat', '#c:foods/raw_fish', '#c:crops/onion'],
      time: 220, stir: 4
    },
    {
      id: 'seafood_platter',
      ingredients: ['#c:foods/raw_fish', '#c:foods/raw_fish', '#c:crops/onion'],
      time: 200, stir: 3
    },
    {
      id: 'seafood_with_vegetables',
      ingredients: ['#c:foods/raw_fish', '#c:foods/vegetable', '#c:crops/onion'],
      time: 200, stir: 3
    },
    {
      id: 'vegetable_platter',
      ingredients: ['#c:foods/vegetable', '#c:foods/vegetable', '#c:crops/onion'],
      time: 160, stir: 3
    },
    {
      id: 'fried_meat_and_melon',
      ingredients: ['#c:foods/raw_pork', 'minecraft:melon_slice', '#c:crops/onion'],
      time: 200, stir: 3
    },
    {
      id: 'fried_mushroom',
      ingredients: ['#c:mushrooms', '#c:mushrooms', '#c:crops/onion'],
      time: 160, stir: 3
    },
    {
      id: 'scrambled_egg_and_tomato',
      ingredients: ['#c:eggs', '#c:eggs', '#c:crops/tomato', '#c:crops/tomato'],
      time: 160, stir: 3
    },
    {
      id: 'suspicious_mix',
      ingredients: ['#c:foods/raw_meat', '#c:foods/vegetable', 'minecraft:brown_mushroom', 'minecraft:spider_eye'],
      time: 180, stir: 3
    }
  ]

  const plateExists = Item.exists('cuisinedelight:plate')
  const carrierObj = plateExists ? { item: 'cuisinedelight:plate' } : { item: 'minecraft:bowl' }

  let added = 0
  CD_WOK_RECIPES.forEach(entry => {
    const outId = 'cuisinedelight:' + entry.id
    if (!Item.exists(outId)) return

    const ingredients = entry.ingredients.map(spec => {
      if (spec.startsWith('#')) {
        return { tag: spec.substring(1) }
      }
      return { item: spec }
    })

    event.custom({
      type: 'kaleidoscope_cookery:pot',
      carrier: carrierObj,
      ingredients: ingredients,
      result: { id: outId, count: 1 },
      stir_fry_min_count: entry.stir || 3,
      time: entry.time || 200
    }).id('unbound_wok:cuisinedelight/' + entry.id)
    added++
  })

  console.info('[UnboundCuisineDelightWok] Added ' + added + ' Cuisine Delight wok recipes')
})
