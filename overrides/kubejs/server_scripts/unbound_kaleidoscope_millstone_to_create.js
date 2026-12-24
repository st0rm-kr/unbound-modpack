// UNBOUND · 将森罗物语石磨（kaleidoscope_cookery:millstone）的全部独特产出完整桥接至机械动力石磨（create:milling）
// 例如：任意种子（#c:seeds）→ 标准油脂（butchercraft:lard）、方解石 → 2x 盐 + 骨粉、燧石 → 火药、原矿/石英/紫水晶/抛光石材等；
// 同时严格保留机械动力原版石磨主干配方（圆石→沙砾、沙砾→燧石、砂岩→沙子、安山岩→圆石、花岗岩→红沙、小麦→面粉、羊毛→线、稻穗→稻米+草秆）。
ServerEvents.recipes(event => {
  var SKIP_CREATE_CORE_INPUTS = {
    'minecraft:cobblestone': true,
    'minecraft:gravel': true,
    '#c:gravels': true,
    'minecraft:andesite': true,
    'minecraft:granite': true,
    'minecraft:sandstone': true,
    'minecraft:calcite': true,
    'minecraft:wheat': true,
    'farmersdelight:rice_panicle': true,
    'kaleidoscope_cookery:rice_panicle': true,
    '#c:crops/rice_panicle': true
  }

  var existingMillingInputs = {}
  event.forEachRecipe({ type: 'create:milling' }, r => {
    try {
      var json = r.json
      if (!json || !json.has('ingredients')) return
      var ings = json.getAsJsonArray('ingredients')
      if (!ings || ings.size() === 0) return
      var first = ings.get(0)
      if (!first || !first.isJsonObject()) return
      var obj = first.getAsJsonObject()
      if (obj.has('item')) {
        existingMillingInputs[String(obj.get('item').getAsString())] = true
      } else if (obj.has('tag')) {
        existingMillingInputs['#' + String(obj.get('tag').getAsString())] = true
      }
    } catch (ignored) {}
  })

  // 1. 升级机械动力石磨的方解石配方：同时产出 2x 统一标准盐（hearthandharvest:salt）与原版 75% 骨粉
  if (Item.exists('hearthandharvest:salt')) {
    event.remove({ id: 'create:milling/calcite' })
    event.custom({
      type: 'create:milling',
      ingredients: [{ item: 'minecraft:calcite' }],
      processing_time: 200,
      results: [
        { id: 'hearthandharvest:salt', count: 2 },
        { id: 'minecraft:bone_meal', chance: 0.75 }
      ]
    }).id('unbound_milling:kaleidoscope/calcite_salt')
  }

  // 2. 动态镜像全部森罗物语石磨配方至机械动力石磨（ItemUnification 已提前将输出统一为标准产物，如 oil -> butchercraft:lard）
  var added = 0
  var seenInputs = {}
  event.forEachRecipe({ type: 'kaleidoscope_cookery:millstone' }, r => {
    try {
      var json = r.json
      if (!json || !json.has('ingredient') || !json.has('result')) return
      var ingObj = json.get('ingredient')
      if (!ingObj || !ingObj.isJsonObject()) return
      var ing = ingObj.getAsJsonObject()

      var key = null
      var ingredientPayload = null
      if (ing.has('item')) {
        var itemId = String(ing.get('item').getAsString())
        if (!Item.exists(itemId)) return
        if (itemId.endsWith('_wool')) return // Create 已内置 #minecraft:wool -> string
        key = itemId
        ingredientPayload = { item: itemId }
      } else if (ing.has('tag')) {
        var tagId = String(ing.get('tag').getAsString())
        key = '#' + tagId
        ingredientPayload = { tag: tagId }
      } else {
        return
      }

      if (SKIP_CREATE_CORE_INPUTS[key] || existingMillingInputs[key] || seenInputs[key]) {
        return
      }

      var resObj = json.get('result')
      if (!resObj || !resObj.isJsonObject()) return
      var res = resObj.getAsJsonObject()
      var outId = res.has('id') ? String(res.get('id').getAsString())
        : (res.has('item') ? String(res.get('item').getAsString()) : null)
      if (!outId) return
      if (outId === 'kaleidoscope_cookery:oil' && Item.exists('butchercraft:lard')) {
        outId = 'butchercraft:lard'
      }
      if (!Item.exists(outId)) return
      var outCount = res.has('count') ? Number(res.get('count').getAsInt()) : 1

      var rawPath = String(r.getId()).replace(':', '_').replace(/[^a-z0-9_\/.-]/g, '_')
      event.custom({
        type: 'create:milling',
        ingredients: [ingredientPayload],
        processing_time: 100,
        results: [{ id: outId, count: outCount }]
      }).id('unbound_milling:kaleidoscope/' + rawPath)

      seenInputs[key] = true
      added++
    } catch (err) {
      console.warn('[UnboundMillstoneBridge] Skipped recipe ' + r.getId() + ': ' + err)
    }
  })

  console.info('[UnboundMillstoneBridge] Mirrored ' + added + ' Kaleidoscope millstone recipes (+ calcite salt upgrade) to Create Millstone')
})
