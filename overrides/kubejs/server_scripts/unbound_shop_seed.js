// Auto-generates & keeps ldlib2/assets/viscript_shop/shop/unbound_market.shop in sync (v2 Mainline Overhaul)
// Uses ONLY ViScriptShop + LDLib2 + Minecraft NbtIo (100% KubeJS class-filter compliant!)
var $VsLDLib2 = Java.loadClass('com.lowdragmc.lowdraglib2.LDLib2')
var $VsShop = Java.loadClass('com.viscriptshop.gui.data.Shop')
var $VsShopInfo = Java.loadClass('com.viscriptshop.gui.data.ShopInfo')
var $VsCategoryInfo = Java.loadClass('com.viscriptshop.gui.data.CategoryInfo')
var $VsShopType = Java.loadClass('com.viscriptshop.gui.data.CategoryInfo$ShopType')
var $VsIconType = Java.loadClass('com.viscriptshop.gui.data.CategoryInfo$IconType')
var $VsMerchantInfo = Java.loadClass('com.viscriptshop.gui.data.MerchantInfo')
var $VsTradeType = Java.loadClass('com.viscriptshop.gui.data.MerchantInfo$TradeType')
var $VsShopHelper = Java.loadClass('com.viscriptshop.util.ShopHelper')
var $VsNbtIo = Java.loadClass('net.minecraft.nbt.NbtIo')
var $VsArrayList = Java.loadClass('java.util.ArrayList')

var UNBOUND_MARKET_VERSION = 'v2_mainline_20261217'
var UNBOUND_MARKET_SEEDED = false

function seedUnboundMarket(server) {
  try {
    if (UNBOUND_MARKET_SEEDED) return
    var assetsDir = $VsLDLib2.getAssetsDir()
    var shopDirPath = assetsDir.toPath().resolve('viscript_shop').resolve('shop')
    shopDirPath.toFile().mkdirs()
    var shopPath = shopDirPath.resolve('unbound_market.shop')
    var stampPath = shopDirPath.resolve('unbound_market.version')
    var shopFile = shopPath.toFile()
    var stampFile = stampPath.toFile()
    if (shopFile.exists() && shopFile.length() > 500 && stampFile.exists()) {
      UNBOUND_MARKET_SEEDED = true
      $VsShopHelper.clearCache()
      return
    }

    var mkMerchant = function(id, itemId, count, price) {
      var stack = null
      try { stack = Item.of(itemId, count) } catch (e) { console.warn('[UnboundMarket] Skipping invalid item: ' + itemId); return null }
      if (!stack || stack.isEmpty()) {
        console.warn('[UnboundMarket] Skipping unknown item: ' + itemId)
        return null
      }
      var m = new $VsMerchantInfo()
      m.setId(id)
      m.setTradeType($VsTradeType.BUY)
      m.setMoney(price)
      m.setItemResult(stack)
      m.setStock(-1)
      return m
    }

    var mkCat = function(id, name, iconId, entries) {
      var cat = new $VsCategoryInfo()
      cat.setId(id)
      cat.setName(name)
      cat.setShopType($VsShopType.CURRENCY)
      cat.setIconType($VsIconType.ITEM)
      var iconStack = null
      try { iconStack = Item.of(iconId, 1) } catch (e) { console.warn('[UnboundMarket] Invalid category icon ' + iconId + ', falling back to emerald') }
      if (!iconStack || iconStack.isEmpty()) {
        try { iconStack = Item.of('minecraft:emerald', 1) } catch (e2) {}
      }
      if (iconStack && !iconStack.isEmpty()) cat.setIconItem(iconStack)
      var list = new $VsArrayList()
      for (var i = 0; i < entries.length; i++) {
        var e = entries[i]
        var m = mkMerchant(id + '_' + i, e[0], e[1], e[2])
        if (m) list.add(m)
      }
      cat.setMerchants(list)
      return cat
    }

    var shopInfo = new $VsShopInfo()
    shopInfo.setName('无垠星际商行 · Unbound Market')
    shopInfo.setQuickOpening(true)

    var cats = new $VsArrayList()

    // 1. 开荒农牧 · 烹饪起步 (25–360 ◎) — 帮助新手快速铺开种田与美食经济
    cats.add(mkCat('tier1_farm', '① 农牧与烹饪', 'farmersdelight:cooking_pot', [
      ['shipping_box:shipping_box', 1, 90],
      ['shipping_box:auto_shipping_box', 1, 320],
      ['solcarrot:food_book', 1, 30],
      ['farmersdelight:cooking_pot', 1, 75],
      ['farmersdelight:skillet', 1, 55],
      ['farmersdelight:cutting_board', 1, 30],
      ['farmersdelight:rich_soil', 8, 85],
      ['farmersdelight:tomato_seeds', 4, 25],
      ['farmersdelight:cabbage_seeds', 4, 25],
      ['farmersdelight:rice', 8, 30],
      ['farmersdelight:onion', 4, 25],
      ['culturaldelights:avocado', 2, 45],
      ['culturaldelights:corn_kernels', 4, 30],
      ['culturaldelights:eggplant_seeds', 4, 30],
      ['culturaldelights:cucumber_seeds', 4, 30],
      ['farmersrespite:tea_seeds', 4, 40],
      ['farmersrespite:kettle', 1, 95],
      ['brewinandchewin:keg', 1, 150],
      ['barbequesdelight:grill', 1, 110],
      ['hearthandharvest:cask', 1, 140]
    ]))

    // 2. 工业启蒙 · 机械与物流 (55–720 ◎) — 加速起步机械动力产线、抽屉与背包
    cats.add(mkCat('tier2_create', '② 机械与物流', 'create:precision_mechanism', [
      ['create:andesite_alloy', 16, 70],
      ['create:brass_ingot', 8, 120],
      ['create:belt_connector', 8, 55],
      ['create:andesite_funnel', 4, 80],
      ['create:brass_funnel', 4, 150],
      ['create:chute', 8, 65],
      ['create:water_wheel', 2, 90],
      ['create:windmill_bearing', 1, 160],
      ['create:blaze_burner', 1, 190],
      ['create:item_vault', 4, 180],
      ['create:packager', 2, 170],
      ['create:package_frogport', 2, 210],
      ['create:mechanical_arm', 1, 340],
      ['create:mechanical_crafter', 3, 280],
      ['create:precision_mechanism', 4, 380],
      ['create_factory_logistics:jar_packager', 2, 220],
      ['create_factory_logistics:factory_fluid_gauge', 2, 240],
      ['pipez:item_pipe', 16, 85],
      ['pipez:fluid_pipe', 16, 85],
      ['pipez:energy_pipe', 16, 95],
      ['pipez:improved_upgrade', 2, 180],
      ['pipez:advanced_upgrade', 2, 360],
      ['functionalstorage:oak_1', 4, 80],
      ['functionalstorage:storage_controller', 1, 380],
      ['functionalstorage:copper_upgrade', 2, 160],
      ['functionalstorage:gold_upgrade', 1, 360],
      ['functionalstorage:void_upgrade', 2, 120],
      ['sophisticatedbackpacks:backpack', 1, 150],
      ['sophisticatedbackpacks:iron_backpack', 1, 340],
      ['sophisticatedbackpacks:gold_backpack', 1, 680],
      ['sophisticatedbackpacks:magnet_upgrade', 1, 240],
      ['sophisticatedbackpacks:feeding_upgrade', 1, 220],
      ['sophisticatedbackpacks:stack_upgrade_tier_1', 1, 280],
      ['sophisticatedbackpacks:stack_upgrade_tier_2', 1, 580]
    ]))

    // 3. 能源与网络 · AE2 与电力 (120–1,400 ◎) — 解除 AE2 找陨石压印模板 RNG 痛点，加速电力起步
    cats.add(mkCat('tier3_energy_ae2', '③ 能源与网络', 'ae2:engineering_processor', [
      ['ae2:calculation_processor_press', 1, 340],
      ['ae2:engineering_processor_press', 1, 340],
      ['ae2:logic_processor_press', 1, 340],
      ['ae2:silicon_press', 1, 340],
      ['ae2:certus_quartz_crystal', 32, 240],
      ['ae2:fluix_crystal', 32, 340],
      ['ae2:sky_stone_block', 32, 180],
      ['ae2:storage_bus', 4, 320],
      ['ae2:interface', 2, 360],
      ['ae2:pattern_provider', 2, 420],
      ['ae2:crafting_unit', 2, 380],
      ['ae2:wireless_booster', 4, 480],
      ['powah:dielectric_paste', 32, 160],
      ['powah:energizing_orb', 1, 460],
      ['powah:energizing_rod_basic', 2, 420],
      ['powah:energizing_rod_hardened', 2, 780],
      ['powah:solar_panel_basic', 2, 360],
      ['powah:solar_panel_hardened', 1, 560],
      ['powah:magmator_basic', 1, 320],
      ['powah:ender_core', 2, 640],
      ['fluxnetworks:flux_dust', 32, 180],
      ['fluxnetworks:flux_plug', 2, 480],
      ['fluxnetworks:flux_point', 2, 480]
    ]))

    // 4. 宇航探索 · 太空起步 (200–1,800 ◎) — 卖菜赚钱加速造望远镜、空间站装饰与宇航基建
    cats.add(mkCat('tier4_space', '④ 宇航与太空', 'unbound:refractor_telescope', [
      ['unbound:refractor_telescope', 1, 420],
      ['unbound:rocket_hull', 32, 480],
      ['unbound:glassplast', 32, 420],
      ['unbound:observatory_plating', 32, 540],
      ['unbound:station_lamp', 16, 260],
      ['unbound:airlock_door', 2, 320],
      ['unbound:hydroponics', 4, 460],
      ['unbound:solar_panel_mk1', 2, 520],
      ['unbound_equipment:atmosphere_regulator', 1, 680],
      ['unbound_equipment:exo_refit_station', 1, 880],
      ['dysoncubeproject:beam', 16, 620],
      ['dysoncubeproject:solar_sail', 32, 580]
    ]))

    // 5. 巨构补给 · 批量耗材与稀缺瓶颈 (380–3,600 ◎) — 不直接售卖终局巨构机器，只卖推进主线的批量补给与稀缺瓶颈材料
    cats.add(mkCat('tier5_mega_supply', '⑤ 巨构补给包', 'powah:crystal_niotic', [
      ['minecraft:blaze_rod', 16, 360],
      ['minecraft:ender_pearl', 16, 320],
      ['minecraft:ghast_tear', 8, 440],
      ['minecraft:shulker_shell', 4, 780],
      ['minecraft:heart_of_the_sea', 1, 640],
      ['minecraft:ancient_debris', 4, 1100],
      ['powah:steel_energized', 32, 680],
      ['powah:crystal_blazing', 32, 1050],
      ['powah:crystal_niotic', 16, 1350],
      ['powah:crystal_spirited', 16, 1950],
      ['fluxnetworks:flux_core', 16, 860],
      ['ae2:engineering_processor', 16, 980],
      ['create:sturdy_sheet', 32, 760],
      ['dysoncubeproject:beam_package', 8, 1850],
      ['dysoncubeproject:solar_sail_package', 8, 1750]
    ]))

    // 6. 星际奇趣 · 装饰、铁路与实用珍品 (80–2,400 ◎) — 趣味互动、基地装修与联机娱乐
    cats.add(mkCat('tier6_curios', '⑥ 奇趣与装修', 'refurbished_furniture:television', [
      ['refurbished_furniture:light_stove', 1, 180],
      ['refurbished_furniture:light_fridge', 1, 180],
      ['refurbished_furniture:light_microwave', 1, 140],
      ['refurbished_furniture:oak_table', 2, 90],
      ['refurbished_furniture:oak_chair', 4, 100],
      ['refurbished_furniture:white_sofa', 2, 160],
      ['refurbished_furniture:oak_desk', 1, 120],
      ['refurbished_furniture:oak_mail_box', 1, 130],
      ['refurbished_furniture:television', 1, 320],
      ['refurbished_furniture:blue_trampoline', 2, 240],
      ['interiors:white_chair', 4, 120],
      ['interiors:blue_chair', 4, 120],
      ['railways:track_coupler', 2, 190],
      ['railways:semaphore', 4, 180],
      ['railways:conductor_whistle', 1, 140],
      ['minecraft:name_tag', 4, 120],
      ['minecraft:spyglass', 1, 95],
      ['minecraft:sponge', 8, 340],
      ['minecraft:totem_of_undying', 1, 1600],
      ['minecraft:enchanted_golden_apple', 1, 2400]
    ]))

    shopInfo.setCategoryInfos(cats)

    var nbt = $VsShop.serializeRuntimeNBT(server.registryAccess(), shopInfo)
    $VsNbtIo.writeCompressed(nbt, shopPath)
    // Stamp version using small NBT tag (zero java.io.FileWriter needed)
    var stampNbt = new (Java.loadClass('net.minecraft.nbt.CompoundTag'))()
    stampNbt.putString('version', UNBOUND_MARKET_VERSION)
    $VsNbtIo.writeCompressed(stampNbt, stampPath)
    $VsShopHelper.clearCache()
    UNBOUND_MARKET_SEEDED = true
    console.info('[UnboundMarket] Generated v2 mainline unbound_market.shop (' + cats.size() + ' categories)')
  } catch (err) {
    console.error('[UnboundMarket] Failed to seed unbound_market.shop: ' + err)
  }
}

ServerEvents.loaded(event => seedUnboundMarket(event.server))
PlayerEvents.loggedIn(event => seedUnboundMarket(event.server))
