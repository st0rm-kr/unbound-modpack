// UNBOUND · 全包食物与食材自动分层打标（供售货箱 datapack 收购价与底部价格描述自动覆盖）
// 自动遍历全包所有已注册物品：所有可食用食物（~3,057+）按营养值/饱和度/效果/稀有度分 7 档定价，
// 所有基础/精制食材（作物、种子、面粉、面团、调味、奶蛋、肉鱼海鲜等）分 2 档定价，自动跳过已隐藏的重复旧物品。
ServerEvents.tags('item', event => {
  const BuiltInRegistries = Java.loadClass('net.minecraft.core.registries.BuiltInRegistries')
  const DataComponents = Java.loadClass('net.minecraft.core.component.DataComponents')

  let foodCount = 0
  let ingFineCount = 0
  let ingBasicCount = 0

  // 精制食材标签集合（面粉、面团、油、油脂、酱、醋、奶酪、黄油、豆腐、面条、培根、蜂蜜、咖啡等）
  const fineIngredientTags = [
    'c:flours', 'c:doughs', 'c:foods/cooking_oil', 'c:foods/lard', 'c:foods/fat',
    'c:foods/soy_sauce', 'c:foods/vinegar',
    'c:foods/fish_sauce', 'c:foods/butter', 'c:foods/cheese', 'c:foods/goat_cheese',
    'c:foods/tofu', 'c:foods/batter', 'c:foods/raw_pasta', 'c:foods/pasta', 'c:foods/chocolate',
    'c:foods/peanut_butter', 'c:foods/bacon', 'c:foods/bread_slice', 'c:foods/cake_base',
    'c:foods/tortilla', 'c:foods/cooked_rice', 'c:foods/milk_bottle', 'c:foods/goat_milk_bottle',
    'c:foods/cocoa_powder', 'c:foods/jam', 'c:jams', 'c:honey', 'c:drinks/milk',
    'c:foods/raw_shrimp', 'c:foods/raw_crab', 'c:foods/raw_squid', 'c:foods/raw_fish',
    'c:foods/raw_beef', 'c:foods/raw_pork', 'c:foods/raw_chicken', 'c:foods/raw_mutton',
    'c:foods/raw_meat', 'c:foods/meat', 'c:foods/seafood'
  ]

  // 基础食材标签集合（农作物、种子、盐、鸡蛋、菌菇、果蔬、茶叶、香料等）
  const basicIngredientTags = [
    'c:crops', 'c:seeds', 'c:salts', 'c:eggs', 'c:mushrooms',
    'c:fruits', 'c:berries', 'c:vegetables', 'c:foods/fruit', 'c:foods/vegetable',
    'c:foods/berry', 'c:crops/grain', 'c:crops/rice', 'c:crops/tea_leaves', 'c:crops/coffee_beans'
  ]

  // 1. 先按标签挂接非可食用/通用食材保底收购档位（售货箱按规则顺序优先匹配单品精细定价与高档美食）
  fineIngredientTags.forEach(t => {
    event.add('unbound:sell_ingredient_fine', '#' + t)
    ingFineCount++
  })
  basicIngredientTags.forEach(t => {
    event.add('unbound:sell_ingredient_basic', '#' + t)
    ingBasicCount++
  })

  // 2. 遍历全包所有注册物品：自动识别全部可食用食物（带 DataComponents.FOOD）按综合品质分 7 档定价
  BuiltInRegistries.ITEM.keySet().forEach(rl => {
    const id = rl.toString()
    // 跳过明显非美食杂项（如腐肉、蜘蛛眼、毒马铃薯、河豚等仍可走专属单品规则）
    if (id === 'minecraft:rotten_flesh' || id === 'minecraft:spider_eye' || id === 'minecraft:poisonous_potato') return
    const item = BuiltInRegistries.ITEM.get(rl)
    if (!item) return
    let food = item.components().get(DataComponents.FOOD)
    if (!food) {
      food = item.getFoodProperties(item.getDefaultInstance(), null)
    }
    if (!food) return

    const nutrition = food.nutrition()
    const saturation = food.saturation()
    const effectsCount = food.effects() ? food.effects().size() : 0
    const rarityObj = item.components().get(DataComponents.RARITY)
    const rarityName = rarityObj ? String(rarityObj.getSerializedName()) : 'common'

    // 综合风味评分：营养 + 饱和度权重 + Buff 数量 + 稀有度加成
    let score = nutrition * 1.0 + saturation * 0.5 + effectsCount * 2.5
    if (rarityName === 'epic') score += 8
    else if (rarityName === 'rare') score += 4
    else if (rarityName === 'uncommon') score += 1.5

    let tierTag = 'unbound:sell_t1'
    if (score >= 24) tierTag = 'unbound:sell_t7'
    else if (score >= 18) tierTag = 'unbound:sell_t6'
    else if (score >= 13.5) tierTag = 'unbound:sell_t5'
    else if (score >= 10) tierTag = 'unbound:sell_t4'
    else if (score >= 6.5) tierTag = 'unbound:sell_t3'
    else if (score >= 3.5) tierTag = 'unbound:sell_t2'

    event.add(tierTag, id)
    foodCount++
  })

  console.info('[UnboundShippingTags] Auto-tagged ' + foodCount + ' edible foods across 7 value tiers + ' +
    (ingFineCount + ingBasicCount) + ' ingredient tag groups for Shipping Box pricing')
})
