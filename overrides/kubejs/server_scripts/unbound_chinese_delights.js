// UNBOUND · 中华街头名小吃与经典名菜配方（全部采用统一 #c:... 标签，全模组食材通用）
ServerEvents.recipes(event => {
  const cookingPot = (id, output, ingredients, container, cookTime, xp) => {
    const recipe = {
      type: 'farmersdelight:cooking',
      cookingtime: cookTime || 200,
      experience: xp || 1.0,
      ingredients: ingredients.map(i => i.startsWith('#') ? { tag: i.slice(1) } : { item: i }),
      result: { id: output, count: 1 }
    }
    if (container) {
      recipe.container = { id: container, count: 1 }
    }
    event.custom(recipe).id('unbound:chinese/' + id)
  }

  // 1. 手工宽板面：双路线（手工切面 + 机械动力辊压切割流水线）
  event.shapeless('2x kubejs:board_noodles', ['#c:doughs/wheat', '#c:tools/knife'])
    .damageIngredient('#c:tools/knife')
    .id('unbound:chinese/board_noodles_manual')

  event.custom({
    type: 'create:pressing',
    ingredients: [{ tag: 'c:doughs/wheat' }],
    results: [{ id: 'kubejs:board_noodles', count: 4 }]
  }).id('unbound:chinese/board_noodles_press')

  // 2. 安徽牛肉板面（灵魂招牌！）
  cookingPot('anhui_beef_board_noodles', 'kubejs:anhui_beef_board_noodles', [
    'kubejs:board_noodles',
    'minecraft:beef',
    '#c:crops/chili_pepper',
    '#c:crops/green_onion',
    '#c:foods/soy_sauce'
  ], 'minecraft:bowl', 200, 1.5)

  // 3. 武汉热干面
  cookingPot('wuhan_hot_dry_noodles', 'kubejs:wuhan_hot_dry_noodles', [
    '#c:foods/raw_pasta',
    '#c:foods/peanut_butter',
    '#c:crops/green_onion',
    '#c:foods/soy_sauce',
    '#c:foods/vinegar'
  ], 'minecraft:bowl', 180, 1.2)

  // 4. 柳州螺蛳粉
  cookingPot('liuzhou_luosifen', 'kubejs:liuzhou_luosifen', [
    '#c:crops/rice',
    '#c:crops/chili_pepper',
    '#c:crops/peanut',
    '#c:crops/garlic',
    '#c:foods/vinegar'
  ], 'minecraft:bowl', 220, 1.5)

  // 5. 西安腊汁肉夹馍
  cookingPot('xian_roujiamo', 'kubejs:xian_roujiamo', [
    '#c:doughs/wheat',
    'minecraft:cooked_porkchop',
    '#c:crops/garlic',
    '#c:crops/chili_pepper'
  ], null, 160, 1.0)

  // 6. 天津煎饼果子
  cookingPot('tianjin_jianbing', 'kubejs:tianjin_jianbing', [
    '#c:foods/batter',
    'minecraft:egg',
    '#c:crops/green_onion',
    '#c:crops/lettuce',
    '#c:foods/soy_sauce'
  ], null, 140, 1.0)

  // 7. 上海鲜肉小笼包
  cookingPot('shanghai_xiaolongbao', 'kubejs:shanghai_xiaolongbao', [
    '#c:doughs/wheat',
    'minecraft:porkchop',
    '#c:crops/ginger',
    '#c:crops/green_onion',
    '#c:foods/soy_sauce'
  ], null, 180, 1.2)

  // 8. 重庆麻辣毛肚火锅
  cookingPot('chongqing_tripe_hotpot', 'kubejs:chongqing_tripe_hotpot', [
    '#c:foods/tripe',
    'minecraft:beef',
    '#c:crops/chili_pepper',
    '#c:crops/garlic',
    '#c:foods/cooking_oil'
  ], 'minecraft:bowl', 240, 2.0)

  // 9. 老北京冰糖葫芦
  event.shapeless('kubejs:beijing_tanghulu', [
    'minecraft:stick',
    'minecraft:sugar',
    'minecraft:sweet_berries',
    'minecraft:sweet_berries'
  ]).id('unbound:chinese/beijing_tanghulu')

  // 10. 扬州炒饭
  cookingPot('yangzhou_fried_rice', 'kubejs:yangzhou_fried_rice', [
    '#c:foods/cooked_rice',
    '#c:foods/fried_egg',
    '#c:foods/raw_shrimp',
    '#c:foods/raw_bacon',
    '#c:crops/green_onion'
  ], 'minecraft:bowl', 180, 1.2)

  // 11. 川味麻婆豆腐
  cookingPot('sichuan_mapo_tofu', 'kubejs:sichuan_mapo_tofu', [
    '#c:foods/tofu',
    '#c:foods/minced_beef',
    '#c:crops/chili_pepper',
    '#c:crops/garlic',
    '#c:foods/soy_sauce'
  ], 'minecraft:bowl', 180, 1.2)

  // 12. 宫保鸡丁
  cookingPot('kung_pao_chicken', 'kubejs:kung_pao_chicken', [
    'minecraft:chicken',
    '#c:crops/peanut',
    '#c:crops/chili_pepper',
    '#c:crops/cucumber',
    '#c:foods/vinegar'
  ], 'minecraft:bowl', 180, 1.2)

  // 13. 金汤酸菜鱼
  cookingPot('suancai_fish', 'kubejs:suancai_fish', [
    'minecraft:cod',
    'farmersdelight:cabbage',
    '#c:crops/chili_pepper',
    '#c:crops/ginger',
    '#c:foods/vinegar'
  ], 'minecraft:bowl', 200, 1.5)

  // 14. 广式叉烧包
  cookingPot('cantonese_char_siu_bao', 'kubejs:cantonese_char_siu_bao', [
    '#c:doughs/wheat',
    'minecraft:cooked_porkchop',
    'minecraft:honey_bottle',
    '#c:foods/soy_sauce'
  ], null, 160, 1.0)

  // 15. 铁板烤鱿鱼串
  cookingPot('teppanyaki_squid_skewer', 'kubejs:teppanyaki_squid_skewer', [
    'minecraft:stick',
    '#c:foods/raw_squid',
    '#c:crops/chili_pepper',
    '#c:salts',
    '#c:foods/cooking_oil'
  ], null, 140, 1.0)

  // 16. 冰镇老北京酸梅汤
  cookingPot('iced_sour_plum_soup', 'kubejs:iced_sour_plum_soup', [
    'minecraft:sugar',
    '#c:foods/ice_cubes',
    'minecraft:sweet_berries',
    'minecraft:apple'
  ], 'minecraft:glass_bottle', 140, 1.0)
})
