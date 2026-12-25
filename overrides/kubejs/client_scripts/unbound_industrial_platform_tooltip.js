// [IP] 工业平台：提示玩家该系列物品为无垠星际商行限定商品，不开放合成配方
ItemEvents.modifyTooltips(event => {
  var shopOnlyItems = [
    'industrial_platform:industrial_platform',
    'industrial_platform:platform_builder',
    'industrial_platform:fill_adjuster',
    'industrial_platform:fluid_pool'
  ]
  for (var i = 0; i < shopOnlyItems.length; i++) {
    var id = shopOnlyItems[i]
    if (Item.exists(id)) {
      event.add(id, '§6★ 商店限定 · 请在无垠星际商行「② 机械与物流」购买（未开放合成配方）')
    }
  }
})
