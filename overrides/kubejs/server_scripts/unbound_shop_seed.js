// Auto-generates & keeps ldlib2/assets/viscript_shop/shop/unbound_market.shop in sync (v9 AE2 DISK Drives 1k-16k)
// Uses UnboundShopSyncHelper (pure Java) + ViScriptShop + LDLib2 + BuiltInRegistries
var $UnboundShopIO = Java.loadClass('dev.modmind.unbound_integration.compat.UnboundShopSyncHelper')
var $VsLDLib2 = Java.loadClass('com.lowdragmc.lowdraglib2.LDLib2')
var $VsShop = Java.loadClass('com.viscriptshop.gui.data.Shop')
var $VsShopInfo = Java.loadClass('com.viscriptshop.gui.data.ShopInfo')
var $VsCategoryInfo = Java.loadClass('com.viscriptshop.gui.data.CategoryInfo')
var $VsShopType = Java.loadClass('com.viscriptshop.gui.data.CategoryInfo$ShopType')
var $VsIconType = Java.loadClass('com.viscriptshop.gui.data.CategoryInfo$IconType')
var $VsMerchantInfo = Java.loadClass('com.viscriptshop.gui.data.MerchantInfo')
var $VsTradeType = Java.loadClass('com.viscriptshop.gui.data.MerchantInfo$TradeType')
var $VsShopHelper = Java.loadClass('com.viscriptshop.util.ShopHelper')
var $VsShopServerUtil = Java.loadClass('com.viscriptshop.util.ViScriptShopServerUtil')
var $VsViscriptShop = Java.loadClass('com.viscriptshop.ViscriptShop')
var $VsArrayList = Java.loadClass('java.util.ArrayList')
var $VsBuiltInRegistries = Java.loadClass('net.minecraft.core.registries.BuiltInRegistries')

var UNBOUND_MARKET_VERSION = 'v9_ae2_disk_drives_1k_16k_20261227'
var UNBOUND_MARKET_SEEDED = false
var UNBOUND_MARKET_SAVED_SYNCED = false
var UNBOUND_MARKET_BUILT_INFO = null

function syncWorldSavedShop(freshShopInfo) {
  try {
    if (UNBOUND_MARKET_SAVED_SYNCED) return
    var savedData = $VsViscriptShop.getShopSavedData()
    if (!savedData) return
    // Clear ShopHelper disk cache FIRST so reload reads the freshly written file
    $VsShopHelper.clearCache()
    // Clear any stale ShopInfo cached inside existing worlds' ShopSavedData (preserves player money!)
    var keysToReset = []
    savedData.shopInfoMap.keySet().forEach(k => {
      if (String(k).indexOf('unbound_market') !== -1) keysToReset.push(String(k))
    })
    for (var ki = 0; ki < keysToReset.length; ki++) {
      savedData.resetShopInfo(keysToReset[ki])
    }
    $VsShopServerUtil.reloadOpenShop('unbound_market')
    $VsShopHelper.clearCache()
    if (freshShopInfo) {
      $VsShopServerUtil.setShopInfo('unbound_market', freshShopInfo)
    }
    UNBOUND_MARKET_SAVED_SYNCED = true
    console.info('[UnboundMarket] Refreshed world ShopSavedData for unbound_market (cleared ' + keysToReset.length + ' stale entries)')
  } catch (err) {
    console.warn('[UnboundMarket] Deferred ShopSavedData refresh: ' + err)
  }
}

function seedUnboundMarket(server) {
  try {
    if (UNBOUND_MARKET_SEEDED) {
      syncWorldSavedShop(UNBOUND_MARKET_BUILT_INFO)
      return
    }
    var shopDir = $UnboundShopIO.resolveShopDirectory(server)
    var existingVer = String($UnboundShopIO.readStampVersion(shopDir))

    if (existingVer === UNBOUND_MARKET_VERSION) {
      UNBOUND_MARKET_SEEDED = true
      $VsShopHelper.clearCache()
      syncWorldSavedShop(null)
      return
    }

    var mkMerchant = function(id, itemId, count, price) {
      if (!Item.exists(itemId)) return null
      var stack = null
      try { stack = Item.of(itemId, count) } catch (e) { return null }
      if (!stack || stack.isEmpty()) return null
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
      try { iconStack = Item.of(iconId, 1) } catch (e) {}
      if (!iconStack || iconStack.isEmpty()) {
        try { iconStack = Item.of('minecraft:emerald', 1) } catch (e2) {}
      }
      if (iconStack && !iconStack.isEmpty()) cat.setIconItem(iconStack)
      var list = new $VsArrayList()
      var seen = {}
      var idx = 0
      for (var i = 0; i < entries.length; i++) {
        var e = entries[i]
        if (seen[e[0]]) continue
        var m = mkMerchant(id + '_' + idx, e[0], e[1], e[2])
        if (m) {
          list.add(m)
          seen[e[0]] = true
          idx++
        }
      }
      cat.setMerchants(list)
      return cat
    }

    var shopInfo = new $VsShopInfo()
    shopInfo.setName('无垠星际商行 · Unbound Market')
    shopInfo.setQuickOpening(true)

    var cats = new $VsArrayList()

    // =========================================================================
    // 1. ① 农牧与烹饪：全包作物基本种子 + 树木/果树树苗 + 全部厨具 + 牧场刷怪蛋
    // =========================================================================
    var farmEntries = [
      // 核心经济与农田起步
      ['shipping_box:shipping_box', 1, 80],
      ['shipping_box:auto_shipping_box', 1, 300],
      ['solcarrot:food_book', 1, 25],
      ['farmersdelight:rich_soil', 8, 75],

      // 原版全部基础作物种子与种植苗
      ['minecraft:wheat_seeds', 8, 15],
      ['minecraft:beetroot_seeds', 8, 15],
      ['minecraft:melon_seeds', 4, 20],
      ['minecraft:pumpkin_seeds', 4, 20],
      ['minecraft:carrot', 4, 20],
      ['minecraft:potato', 4, 20],
      ['minecraft:sweet_berries', 4, 20],
      ['minecraft:glow_berries', 4, 25],
      ['minecraft:sugar_cane', 4, 20],
      ['minecraft:cocoa_beans', 4, 25],
      ['minecraft:bamboo', 4, 20],
      ['minecraft:brown_mushroom', 4, 20],
      ['minecraft:red_mushroom', 4, 20],
      ['minecraft:cactus', 4, 20],
      ['minecraft:kelp', 8, 20],
      ['minecraft:nether_wart', 4, 45],
      ['minecraft:torchflower_seeds', 2, 60],
      ['minecraft:pitcher_pod', 2, 60],

      // 全包模组可种植作物基本种子/种苗（全部使用统一标准项 canonical）
      ['farmersdelight:cabbage_seeds', 4, 20],
      ['farmersdelight:tomato_seeds', 4, 20],
      ['farmersdelight:onion', 4, 20],
      ['farmersdelight:rice', 8, 25],
      ['kaleidoscope_cookery:chili_seed', 4, 25],
      ['kaleidoscope_cookery:lettuce_seed', 4, 25],
      ['dumplings_delight:chinese_cabbage_seeds', 4, 25],
      ['dumplings_delight:garlic', 4, 25],
      ['dumplings_delight:garlic_chive_seeds', 4, 25],
      ['dumplings_delight:greenonion', 4, 25],
      ['dumplings_delight:celery_seeds', 4, 25],
      ['dumplings_delight:fennel_seeds', 4, 25],
      ['culturaldelights:corn_kernels', 4, 25],
      ['culturaldelights:cucumber_seeds', 4, 25],
      ['culturaldelights:eggplant_seeds', 4, 25],
      ['ubesdelight:ginger', 4, 25],
      ['ubesdelight:ube', 4, 25],
      ['ubesdelight:lemongrass_seeds', 4, 25],
      ['hearthandharvest:peanut', 4, 25],
      ['hearthandharvest:cotton_seeds', 4, 25],
      ['hearthandharvest:sunflower_seeds', 4, 25],
      ['hearthandharvest:blueberry_pips', 4, 30],
      ['hearthandharvest:raspberry_pips', 4, 30],
      ['expandeddelight:asparagus_seeds', 4, 25],
      ['expandeddelight:sweet_potato', 4, 25],
      ['fruitsdelight:cranberry', 4, 30],
      ['vintagedelight:oat_seeds', 4, 25],
      ['vintagedelight:ghost_pepper_seeds', 4, 45],
      ['farm_and_charm:barley_seeds', 4, 25],
      ['ratatouille:wheat_kernels', 4, 25],
      ['rusticdelight:bell_pepper_seeds', 4, 25],
      ['rusticdelight:dark_bell_pepper_seeds', 4, 30],
      ['rusticdelight:pale_bell_pepper_seeds', 4, 30],
      ['muffins_thaidelight:butterfly_pea_seeds', 4, 30],
      ['muffins_thaidelight:papaya_seeds', 4, 30],
      ['muffins_thaidelight:bamboo_shoot', 4, 30],
      ['bountifulfares:leek_seeds', 4, 25],
      ['bountifulfares:turnip_seeds', 4, 25],
      ['bountifulfares:lapisberry_seeds', 4, 40],
      ['bountifulfares:hoary_seeds', 4, 40],
      ['bountifulfares:spongekin_seeds', 4, 35],
      ['bountifulfares:scorchkin_seeds', 4, 40],
      ['bountifulfares:grass_seeds', 8, 20],
      ['neapolitan:strawberry_pips', 4, 30],
      ['neapolitan:adzuki_beans', 4, 25],
      ['neapolitan:mint_sprout', 4, 30],
      ['youkaishomecoming:soybean', 4, 25],
      ['youkaishomecoming:udumbara_seeds', 2, 65],
      ['farmersrespite:tea_seeds', 4, 35],
      ['farmersrespite:coffee_beans', 4, 35],
      ['vinery:red_grape_seeds', 4, 30],
      ['vinery:white_grape_seeds', 4, 30],
      ['fruitsdelight:hamimelon_seeds', 4, 30],
      ['fruitsdelight:lemon_seeds', 4, 30],
      ['fruitsdelight:pineapple_sapling', 4, 35],
      ['createcafe:cassava_seeds', 4, 30],
      ['bakeries:taro', 4, 25],
      ['supplementaries:flax_seeds', 4, 25],
      ['silentgear:flax_seeds', 4, 25],
      ['silentgear:fluffy_seeds', 4, 35],
      ['immortalers_delight:alfalfa_seeds', 4, 35],
      ['immortalers_delight:gelpitaya_seeds', 4, 40],
      ['immortalers_delight:himekaido_seed', 4, 40],
      ['immortalers_delight:kwat_wheat_seeds', 4, 35],
      ['immortalers_delight:obsidian_walnut_kernel', 4, 45],
      ['immortalers_delight:sextlotus_seeds', 4, 45],
      ['immortalers_delight:warped_laurel_seeds', 4, 45],
      ['ribbits_delight:toadstool_spores', 4, 35],

      // 原版与全包树木、果树树苗
      ['minecraft:oak_sapling', 4, 20],
      ['minecraft:spruce_sapling', 4, 20],
      ['minecraft:birch_sapling', 4, 20],
      ['minecraft:jungle_sapling', 4, 25],
      ['minecraft:acacia_sapling', 4, 25],
      ['minecraft:dark_oak_sapling', 4, 25],
      ['minecraft:mangrove_propagule', 4, 30],
      ['minecraft:cherry_sapling', 4, 30],
      ['minecraft:azalea', 4, 25],
      ['minecraft:flowering_azalea', 4, 30],
      ['fruitsdelight:apple_sapling', 2, 40],
      ['fruitsdelight:bayberry_sapling', 2, 45],
      ['fruitsdelight:durian_sapling', 2, 55],
      ['fruitsdelight:fig_sapling', 2, 45],
      ['fruitsdelight:hawberry_sapling', 2, 45],
      ['fruitsdelight:kiwi_sapling', 2, 45],
      ['fruitsdelight:lychee_sapling', 2, 50],
      ['fruitsdelight:mango_sapling', 2, 50],
      ['fruitsdelight:mangosteen_sapling', 2, 50],
      ['fruitsdelight:orange_sapling', 2, 45],
      ['fruitsdelight:peach_sapling', 2, 45],
      ['fruitsdelight:pear_sapling', 2, 45],
      ['fruitsdelight:persimmon_sapling', 2, 45],
      ['bountifulfares:plum_sapling', 2, 45],
      ['bountifulfares:walnut_sapling', 2, 45],
      ['bountifulfares:golden_apple_sapling', 1, 180],
      ['bountifulfares:hoary_apple_sapling', 2, 65],
      ['culturaldelights:avocado_sapling', 2, 45],
      ['expandeddelight:cinnamon_sapling', 2, 50],
      ['crabbersdelight:palm_sapling', 2, 45],
      ['beachparty:palm_sprout', 2, 45],
      ['muffins_thaidelight:lime_sapling', 2, 45],
      ['muffins_thaidelight:papaya_sapling', 2, 45],
      ['muffins_thaidelight:coconut_sapling', 2, 45],
      ['vinery:dark_cherry_sapling', 2, 45],
      ['meadow:alpine_birch_sapling', 2, 35],
      ['meadow:pine_sapling', 2, 35],
      ['meadow:yellow_pine_sapling', 2, 35],
      ['silentgear:netherwood_sapling', 2, 75],

      // 全包厨具大全（农夫/森罗/烹饪乐事/懒人厨房/酿酒/烘焙/屠宰/茶饮/异域厨具）
      ['farmersdelight:stove', 1, 70],
      ['farmersdelight:cooking_pot', 1, 75],
      ['farmersdelight:skillet', 1, 55],
      ['farmersdelight:cutting_board', 1, 25],
      ['farmersdelight:iron_knife', 1, 45],
      ['farmersdelight:diamond_knife', 1, 160],
      ['kaleidoscope_cookery:stove', 1, 75],
      ['kaleidoscope_cookery:pot', 1, 80],
      ['kaleidoscope_cookery:stockpot', 1, 85],
      ['kaleidoscope_cookery:steamer', 1, 75],
      ['kaleidoscope_cookery:chopping_board', 1, 30],
      ['kaleidoscope_cookery:millstone', 1, 95],
      ['kaleidoscope_cookery:teapot', 1, 70],
      ['kaleidoscope_cookery:oil_pot', 1, 60],
      ['kaleidoscope_cookery:kitchen_shovel', 1, 45],
      ['kaleidoscope_cookery:iron_kitchen_knife', 1, 55],
      ['kaleidoscope_cookery:diamond_kitchen_knife', 1, 170],
      ['cuisinedelight:cuisine_skillet', 1, 85],
      ['cuisinedelight:spatula', 1, 40],
      ['cookingforblockheads:cooking_table', 1, 110],
      ['cookingforblockheads:oven', 1, 120],
      ['cookingforblockheads:fridge', 1, 120],
      ['cookingforblockheads:sink', 1, 140],
      ['cookingforblockheads:counter', 2, 65],
      ['cookingforblockheads:cabinet', 2, 65],
      ['cookingforblockheads:spice_rack', 1, 55],
      ['cookingforblockheads:tool_rack', 1, 55],
      ['cookingforblockheads:fruit_basket', 1, 55],
      ['cookingforblockheads:milk_jar', 1, 65],
      ['cookingforblockheads:cow_jar', 1, 220],
      ['cookingforblockheads:toaster', 1, 75],
      ['cookingforblockheads:cutting_board', 1, 35],
      ['cookingforblockheads:heating_unit', 1, 95],
      ['cookingforblockheads:ice_unit', 1, 95],
      ['cookingforblockheads:preservation_chamber', 1, 110],
      ['cookingforblockheads:recipe_book', 1, 40],
      ['cookingforblockheads:crafting_book', 1, 95],
      ['farmersrespite:kettle', 1, 90],
      ['brewinandchewin:keg', 1, 140],
      ['brewinandchewin:heating_cask', 1, 120],
      ['barbequesdelight:grill', 1, 100],
      ['hearthandharvest:cask', 1, 130],
      ['hearthandharvest:keg', 1, 130],
      ['hearthandharvest:iron_cleaver', 1, 65],
      ['farm_and_charm:stove', 1, 80],
      ['farm_and_charm:cooking_pot', 1, 85],
      ['farm_and_charm:roaster', 1, 90],
      ['farm_and_charm:mincer', 1, 95],
      ['farm_and_charm:crafting_bowl', 1, 55],
      ['farm_and_charm:silo_wood', 2, 80],
      ['farm_and_charm:silo_copper', 2, 110],
      ['farm_and_charm:tool_rack', 1, 50],
      ['bakery:small_cooking_pot', 1, 80],
      ['bakery:rolling_pin', 1, 45],
      ['bakery:bread_knife', 1, 50],
      ['bakery:kitchen_sink', 1, 110],
      ['bakeries:oven', 1, 110],
      ['bakeries:moka_pot', 1, 85],
      ['bakeries:toaster', 1, 75],
      ['bakeries:bread_knife', 1, 50],
      ['candlelight:cooking_pot', 1, 85],
      ['candlelight:cooking_pan', 1, 75],
      ['candlelight:stone_bricks_stove', 1, 80],
      ['candlelight:stone_bricks_kitchen_sink', 1, 100],
      ['meadow:cheese_form', 1, 95],
      ['meadow:pine_cheese_rack', 1, 70],
      ['meadow:fondue_pot', 1, 95],
      ['vinery:fermentation_barrel', 1, 125],
      ['vinery:apple_press', 1, 110],
      ['vinery:grapevine_pot', 1, 75],
      ['herbalbrews:tea_kettle', 1, 85],
      ['herbalbrews:copper_tea_kettle', 1, 95],
      ['herbalbrews:stove', 1, 80],
      ['youkaishomecoming:kettle', 1, 85],
      ['youkaishomecoming:moka_pot', 1, 90],
      ['youkaishomecoming:steamer_pot', 1, 95],
      ['youkaishomecoming:steamer_rack', 1, 60],
      ['youkaishomecoming:fermentation_tank', 1, 125],
      ['youkaishomecoming:drying_rack', 1, 70],
      ['bountifulfares:fermentation_vessel', 1, 95],
      ['bountifulfares:gristmill', 1, 100],
      ['vintagedelight:fermenting_jar', 1, 90],
      ['vintagedelight:mason_jar', 4, 45],
      ['expandeddelight:juicer', 1, 85],
      ['expandeddelight:cask', 1, 115],
      ['muffins_thaidelight:mortar', 1, 65],
      ['butchercraft:butcher_block_block_item', 1, 110],
      ['butchercraft:grinder_block_item', 1, 130],
      ['butchercraft:meat_hook_item', 2, 75],
      ['butchercraft:butcher_knife', 1, 65],
      ['butchercraft:skinning_knife', 1, 65],
      ['butchercraft:gut_knife', 1, 65],
      ['butchercraft:bone_saw', 1, 70],
      ['minersdelight:copper_pot', 1, 95],
      ['mynethersdelight:blackstone_cooking_pot', 1, 110],
      ['mynethersdelight:nether_bricks_stove', 1, 95],
      ['dungeonsdelight:monster_pot', 1, 135],
      ['dungeonsdelight:dungeon_stove', 1, 110],
      ['ends_delight:end_stove', 1, 130],
      ['gan_delight_reborn:steamer', 1, 85],
      ['ratatouille:oven', 1, 140],
      ['kaleidoscope_tavern:barrel', 1, 110],
      ['culturaldelights:oven', 1, 100],
      ['immortalers_delight:stone_pot', 1, 105],
      ['immortalers_delight:ancient_stove', 1, 115],

      // 基本牧场与友好生物刷怪蛋
      ['minecraft:cow_spawn_egg', 2, 120],
      ['minecraft:pig_spawn_egg', 2, 110],
      ['minecraft:sheep_spawn_egg', 2, 110],
      ['minecraft:chicken_spawn_egg', 2, 95],
      ['minecraft:rabbit_spawn_egg', 2, 100],
      ['minecraft:horse_spawn_egg', 1, 150],
      ['minecraft:donkey_spawn_egg', 1, 150],
      ['minecraft:llama_spawn_egg', 1, 140],
      ['minecraft:goat_spawn_egg', 2, 130],
      ['minecraft:bee_spawn_egg', 2, 120],
      ['minecraft:mooshroom_spawn_egg', 1, 220],
      ['minecraft:cat_spawn_egg', 1, 110],
      ['minecraft:wolf_spawn_egg', 1, 110],
      ['minecraft:fox_spawn_egg', 1, 130],
      ['minecraft:camel_spawn_egg', 1, 170],
      ['minecraft:turtle_spawn_egg', 2, 140],
      ['minecraft:frog_spawn_egg', 2, 110],
      ['minecraft:parrot_spawn_egg', 1, 130],
      ['minecraft:sniffer_spawn_egg', 1, 280],
      ['naturalist:duck_spawn_egg', 2, 105],
      ['naturalist:turkey_spawn_egg', 2, 115],
      ['naturalist:deer_spawn_egg', 2, 130],
      ['naturalist:boar_spawn_egg', 2, 130],
      ['naturalist:snail_spawn_egg', 2, 90],
      ['naturalist:tortoise_spawn_egg', 1, 130],
      ['naturalist:capybara_spawn_egg', 1, 160],
      ['naturalist:butterfly_spawn_egg', 2, 85],
      ['friendsandfoes:moobloom_spawn_egg', 1, 220],
      ['crabbersdelight:crab_spawn_egg', 2, 110],
      ['crittersandcompanions:ferret_spawn_egg', 1, 140],
      ['crittersandcompanions:otter_spawn_egg', 1, 140],
      ['crittersandcompanions:red_panda_spawn_egg', 1, 160],
      ['crittersandcompanions:koi_fish_spawn_egg', 2, 110],
      ['hearthandharvest:crow_spawn_egg', 1, 110]
    ]
    cats.add(mkCat('tier1_farm', '① 农牧与烹饪', 'farmersdelight:cooking_pot', farmEntries))

    // =========================================================================
    // 2. ② 机械与物流：原版非下界合金金属锭 + Create 金属锭 + 抽屉/流体抽屉/升级 + Create 6.0 物流 + 各科技Mod入门工具
    // =========================================================================
    var mechEntries = [
      // [IP] 工业平台：商店限定快速铺基地工具（不开放合成配方，置顶方便直购）
      ['industrial_platform:industrial_platform', 1, 180],
      ['industrial_platform:platform_builder', 1, 320],
      ['industrial_platform:fill_adjuster', 1, 80],
      ['industrial_platform:fluid_pool', 1, 240],

      // 原版金属锭与钻石（除下界合金外）+ Create 与工业常用金属锭
      ['minecraft:iron_ingot', 16, 65],
      ['minecraft:copper_ingot', 16, 55],
      ['minecraft:gold_ingot', 16, 110],
      ['minecraft:diamond', 4, 240],
      ['create:andesite_alloy', 16, 65],
      ['create:zinc_ingot', 16, 85],
      ['create:brass_ingot', 16, 160],
      ['superbwarfare:steel_ingot', 8, 150],
      ['createbigcannons:bronze_ingot', 8, 130],
      ['unbound:lead_ingot', 16, 95],
      ['create:precision_mechanism', 4, 340],

      // 机械动力全系基础机壳（常用工业建材）
      ['create:andesite_casing', 16, 80],
      ['create:copper_casing', 16, 75],
      ['create:brass_casing', 16, 180],
      ['create:railway_casing', 8, 160],
      ['createcasing:zinc_casing', 16, 100],

      // Functional Storage：普通抽屉 + 流体抽屉 + 压缩抽屉 + 工具 + 全系升级
      ['functionalstorage:oak_1', 4, 70],
      ['functionalstorage:oak_2', 4, 75],
      ['functionalstorage:oak_4', 4, 80],
      ['functionalstorage:fluid_1', 2, 95],
      ['functionalstorage:fluid_2', 2, 105],
      ['functionalstorage:fluid_4', 2, 115],
      ['functionalstorage:compacting_drawer', 2, 160],
      ['functionalstorage:simple_compacting_drawer', 2, 130],
      ['functionalstorage:storage_controller', 1, 340],
      ['functionalstorage:controller_extension', 2, 180],
      ['functionalstorage:linking_tool', 1, 90],
      ['functionalstorage:configuration_tool', 1, 75],
      ['functionalstorage:copper_upgrade', 2, 140],
      ['functionalstorage:gold_upgrade', 1, 290],
      ['functionalstorage:diamond_upgrade', 1, 520],
      ['functionalstorage:netherite_upgrade', 1, 980],
      ['functionalstorage:void_upgrade', 2, 100],
      ['functionalstorage:collector_upgrade', 1, 170],
      ['functionalstorage:puller_upgrade', 2, 140],
      ['functionalstorage:pusher_upgrade', 2, 140],
      ['functionalstorage:redstone_upgrade', 2, 110],
      ['functionalstorage:water_generator_upgrade', 1, 180],
      ['functionalstorage:dripping_upgrade', 1, 180],

      // 机械动力 6.0 高级物流组件全家桶
      ['create:packager', 2, 150],
      ['create:repackager', 2, 160],
      ['create:package_frogport', 2, 185],
      ['create:chain_conveyor', 4, 170],
      ['create:stock_link', 2, 195],
      ['create:stock_ticker', 1, 240],
      ['create:redstone_requester', 2, 190],
      ['create:factory_gauge', 4, 160],
      ['create:white_postbox', 2, 140],
      ['create:cardboard', 16, 45],
      ['create:white_table_cloth', 4, 95],
      ['create:item_vault', 4, 160],
      ['create:fluid_tank', 4, 140],
      ['create_factory_logistics:jar_packager', 2, 200],
      ['create_factory_logistics:factory_fluid_gauge', 2, 220],

      // Create: Additional Logistics 额外物流与惰性传动全家桶（商店直购 + 原版合成共存）
      ['createadditionallogistics:flexible_shaft', 8, 130],
      ['createadditionallogistics:lazy_shaft', 32, 45],
      ['createadditionallogistics:lazy_cogwheel', 16, 50],
      ['createadditionallogistics:lazy_large_cogwheel', 16, 65],
      ['createadditionallogistics:package_accelerator', 1, 220],
      ['createadditionallogistics:package_editor', 2, 130],
      ['createadditionallogistics:cash_register', 1, 210],
      ['createadditionallogistics:sales_ledger', 2, 45],
      ['createadditionallogistics:white_short_seat', 4, 45],
      ['createadditionallogistics:white_tall_seat', 4, 45],

      // 机械动力常用初始工具与高频自动化设备
      ['create:wrench', 1, 75],
      ['create:goggles', 1, 80],
      ['create:hand_crank', 2, 35],
      ['create:water_wheel', 2, 80],
      ['create:large_water_wheel', 2, 120],
      ['create:windmill_bearing', 1, 145],
      ['create:white_sail', 16, 95],
      ['create:shaft', 32, 45],
      ['create:cogwheel', 16, 50],
      ['create:large_cogwheel', 16, 65],
      ['create:gearbox', 4, 75],
      ['create:vertical_gearbox', 4, 75],
      ['create:clutch', 4, 80],
      ['create:gearshift', 4, 80],
      ['create:belt_connector', 8, 50],
      ['create:mechanical_saw', 2, 125],
      ['create:mechanical_drill', 2, 125],
      ['create:mechanical_harvester', 2, 120],
      ['create:mechanical_plough', 2, 110],
      ['create:mechanical_press', 1, 130],
      ['create:mechanical_mixer', 1, 135],
      ['create:basin', 2, 75],
      ['create:encased_fan', 2, 115],
      ['create:millstone', 1, 95],
      ['create:crushing_wheel', 2, 280],
      ['create:deployer', 1, 185],
      ['create:mechanical_arm', 1, 310],
      ['create:mechanical_crafter', 3, 250],
      ['create:depot', 4, 65],
      ['create:chute', 8, 60],
      ['create:smart_chute', 4, 145],
      ['create:andesite_funnel', 4, 75],
      ['create:brass_funnel', 4, 140],
      ['create:blaze_burner', 1, 175],
      ['create:fluid_pipe', 16, 70],
      ['create:mechanical_pump', 4, 95],
      ['create:spout', 2, 125],
      ['create:item_drain', 2, 95],
      ['create:hose_pulley', 1, 150],
      ['create:steam_engine', 1, 260],
      ['createaddition:rolling_mill', 1, 180],
      ['createaddition:alternator', 1, 220],
      ['createaddition:electric_motor', 1, 240],
      ['createaddition:connector', 8, 70],
      ['createaddition:copper_spool', 4, 85],

      // Pipez 管道入门工具与管道/升级
      ['pipez:wrench', 1, 55],
      ['pipez:item_pipe', 16, 80],
      ['pipez:fluid_pipe', 16, 80],
      ['pipez:energy_pipe', 16, 90],
      ['pipez:universal_pipe', 16, 180],
      ['pipez:basic_upgrade', 4, 110],
      ['pipez:improved_upgrade', 2, 170],
      ['pipez:advanced_upgrade', 2, 340],
      ['pipez:filter_destination_tool', 1, 65],

      // Tom's Simple Storage 休闲仓储入门全家桶
      ['toms_storage:storage_terminal', 1, 140],
      ['toms_storage:crafting_terminal', 1, 210],
      ['toms_storage:inventory_connector', 1, 120],
      ['toms_storage:inventory_cable', 16, 85],
      ['toms_storage:inventory_cable_connector', 4, 110],
      ['toms_storage:trim', 8, 65],
      ['toms_storage:wireless_terminal', 1, 260],
      ['toms_storage:item_filter', 4, 85],
      ['toms_storage:inventory_configurator', 1, 90],

      // Building Gadgets 2 建筑工具入门
      ['buildinggadgets2:gadget_building', 1, 220],
      ['buildinggadgets2:gadget_exchanging', 1, 240],
      ['buildinggadgets2:gadget_copy_paste', 1, 280],
      ['buildinggadgets2:gadget_cut_paste', 1, 280],
      ['buildinggadgets2:gadget_destruction', 1, 260],
      ['buildinggadgets2:construction_paste', 32, 95],
      ['buildinggadgets2:construction_paste_container_t1', 1, 140],

      // 精妙背包与精妙存储入门升级
      ['sophisticatedbackpacks:backpack', 1, 130],
      ['sophisticatedbackpacks:iron_backpack', 1, 310],
      ['sophisticatedbackpacks:gold_backpack', 1, 620],
      ['sophisticatedbackpacks:pickup_upgrade', 1, 160],
      ['sophisticatedbackpacks:magnet_upgrade', 1, 220],
      ['sophisticatedbackpacks:feeding_upgrade', 1, 200],
      ['sophisticatedbackpacks:crafting_upgrade', 1, 150],
      ['sophisticatedbackpacks:stack_upgrade_tier_1', 1, 260],
      ['sophisticatedbackpacks:stack_upgrade_tier_2', 1, 540],
      ['sophisticatedstorage:basic_to_iron_tier_upgrade', 2, 130],
      ['sophisticatedstorage:iron_to_gold_tier_upgrade', 2, 260],
      ['sophisticatedstorage:packing_tape', 2, 65],
      ['sophisticatedstorage:storage_tool', 1, 80],
      ['sophisticatedstorage:controller', 1, 320],
      ['sophisticatedstorage:storage_link', 4, 150]
    ]
    cats.add(mkCat('tier2_create', '② 机械与物流', 'create:precision_mechanism', mechEntries))

    // =========================================================================
    // 3. ③ 能源与网络：AE2 入门全套（4种基础压印+通用压印+处理器+核心器件）+ Powah 入门能源与线缆 + 通量网络
    // =========================================================================
    var energyEntries = [
      // AE2 压印模板全套（4 基础 + 通用压印模板 + ExtendedAE 并行压印模板）
      ['ae2:logic_processor_press', 1, 260],
      ['ae2:calculation_processor_press', 1, 260],
      ['ae2:engineering_processor_press', 1, 260],
      ['ae2:silicon_press', 1, 260],
      ['kubejs:universal_press', 1, 780],
      ['extendedae:concurrent_processor_press', 1, 420],

      // AE2 基础处理器与核心起步材料
      ['ae2:logic_processor', 8, 190],
      ['ae2:calculation_processor', 8, 220],
      ['ae2:engineering_processor', 8, 280],
      ['ae2:printed_silicon', 16, 120],
      ['extendedae:concurrent_processor', 4, 340],
      ['ae2:certus_quartz_crystal', 32, 180],
      ['ae2:charged_certus_quartz_crystal', 16, 160],
      ['ae2:fluix_crystal', 32, 260],
      ['ae2:sky_stone_block', 32, 140],
      ['ae2:quartz_fiber', 16, 90],
      ['ae2:fluix_glass_cable', 16, 140],
      ['ae2:fluix_smart_cable', 16, 210],
      ['ae2:formation_core', 8, 180],
      ['ae2:annihilation_core', 8, 180],

      // AE2 快速开网核心机器、终端与存储元件
      ['ae2:meteorite_compass', 1, 110],
      ['ae2:charger', 1, 160],
      ['ae2:inscriber', 1, 190],
      ['extendedae:ex_inscriber', 1, 460],
      ['extendedae:ex_charger', 1, 340],
      ['ae2:crystal_resonance_generator', 1, 220],
      ['ae2:chest', 1, 240],
      ['ae2:energy_acceptor', 1, 210],
      ['ae2:drive', 1, 340],
      ['ae2:terminal', 1, 240],
      ['ae2:crafting_terminal', 1, 340],
      ['ae2:pattern_encoding_terminal', 1, 380],
      ['ae2:item_storage_cell_1k', 2, 190],
      ['ae2:item_storage_cell_4k', 2, 340],
      ['ae2:item_storage_cell_16k', 1, 460],
      ['ae2things:disk_drive_1k', 1, 280],
      ['ae2things:disk_drive_4k', 1, 460],
      ['ae2things:disk_drive_16k', 1, 780],
      ['ae2:fluid_storage_cell_1k', 2, 190],
      ['ae2:fluid_storage_cell_4k', 1, 240],
      ['ae2:storage_bus', 4, 280],
      ['ae2:interface', 2, 320],
      ['ae2:pattern_provider', 2, 380],
      ['ae2:molecular_assembler', 2, 320],
      ['ae2:blank_pattern', 16, 180],
      ['ae2:crafting_unit', 2, 340],
      ['ae2:wireless_access_point', 1, 420],
      ['ae2:wireless_receiver', 1, 320],
      ['ae2:wireless_booster', 4, 420],
      ['ae2wtlib:wireless_universal_terminal', 1, 780],

      // Powah 入门能源、线缆、充能与基础材料
      ['powah:wrench', 1, 80],
      ['powah:dielectric_paste', 32, 130],
      ['powah:dielectric_rod', 16, 140],
      ['powah:dielectric_rod_horizontal', 16, 140],
      ['powah:dielectric_casing', 4, 180],
      ['powah:capacitor_basic_tiny', 8, 120],
      ['powah:capacitor_basic', 8, 190],
      ['powah:capacitor_hardened', 4, 320],
      ['powah:energy_cable_starter', 16, 95],
      ['powah:energy_cable_basic', 16, 150],
      ['powah:energy_cable_hardened', 16, 260],
      ['powah:energy_cable_blazing', 16, 420],
      ['powah:solar_panel_starter', 2, 180],
      ['powah:solar_panel_basic', 2, 320],
      ['powah:solar_panel_hardened', 1, 490],
      ['powah:furnator_starter', 1, 150],
      ['powah:furnator_basic', 1, 240],
      ['powah:magmator_starter', 1, 180],
      ['powah:magmator_basic', 1, 290],
      ['powah:thermo_generator_starter', 1, 210],
      ['powah:thermo_generator_basic', 1, 340],
      ['powah:energy_cell_starter', 1, 180],
      ['powah:energy_cell_basic', 1, 310],
      ['powah:energy_cell_hardened', 1, 520],
      ['powah:energizing_orb', 1, 380],
      ['powah:energizing_rod_starter', 2, 240],
      ['powah:energizing_rod_basic', 2, 380],
      ['powah:energizing_rod_hardened', 2, 680],
      ['powah:ender_core', 2, 560],

      // 通量网络（Flux Networks）基础材料与无线电力全套
      ['fluxnetworks:flux_dust', 32, 150],
      ['fluxnetworks:flux_block', 8, 280],
      ['fluxnetworks:flux_core', 8, 420],
      ['fluxnetworks:flux_configurator', 1, 180],
      ['fluxnetworks:flux_plug', 2, 420],
      ['fluxnetworks:flux_point', 2, 420],
      ['fluxnetworks:flux_controller', 1, 580],
      ['fluxnetworks:basic_flux_storage', 1, 460]
    ]
    cats.add(mkCat('tier3_energy_ae2', '③ 能源与网络', 'ae2:engineering_processor', energyEntries))

    // =========================================================================
    // 4. ④ 宇航与太空 (保持主线节奏)
    // =========================================================================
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

    // =========================================================================
    // 5. ⑤ 巨构补给包 (保持主线节奏)
    // =========================================================================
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

    // =========================================================================
    // 6. ⑥ 奇趣与装修：精选珍品/铁路 + 完整小龙虾家具（全系）+ 机械动力内饰 + 烛光/沙滩/森罗酒馆/百宝袋全系家具装饰！
    // =========================================================================
    var decorEntries = [
      // UNBOUND 商店限定豪华住宅蓝图（不可合成，仅限无垠星际商行购买）
      ['player_unbound:jiangnan_grand_estate', 1, 8800],

      // 实用珍品、摄影、汽车与铁路装饰
      ['minecraft:name_tag', 4, 110],
      ['minecraft:spyglass', 1, 90],
      ['minecraft:sponge', 8, 320],
      ['minecraft:totem_of_undying', 1, 1600],
      ['minecraft:enchanted_golden_apple', 1, 2400],
      ['exposure:camera', 1, 260],
      ['exposure:black_and_white_film', 4, 80],
      ['exposure:color_film', 4, 110],
      ['exposure:album', 1, 140],
      ['railways:track_coupler', 2, 180],
      ['railways:semaphore', 4, 170],
      ['railways:conductor_whistle', 1, 130],
      ['supplementaries:globe', 1, 180],
      ['supplementaries:clock_block', 1, 140],
      ['supplementaries:notice_board', 2, 95],
      ['supplementaries:blackboard', 2, 95],
      ['supplementaries:pedestal', 4, 90],
      ['supplementaries:wind_vane', 2, 95],
      ['supplementaries:speaker_block', 1, 180],
      ['supplementaries:brass_lantern', 4, 85],
      ['supplementaries:copper_lantern', 4, 85],
      ['supplementaries:crimson_lantern', 4, 90],
      ['supplementaries:bunting', 8, 60],
      ['supplementaries:flower_box', 4, 70],
      ['supplementaries:planter', 4, 70],
      ['supplementaries:statue', 2, 110],
      ['supplementaries:doormat', 4, 60],
      ['supplementaries:flag_white', 4, 70],
      ['supplementaries:sign_post_oak', 4, 60],
      ['supplementaries:item_shelf', 4, 75]
    ]

    // 动态全量装入：小龙虾家具（refurbished_furniture 全套）+ 机械动力内饰（interiors 全套）+ 沙滩/烛光/森罗酒馆家具装饰
    var RF_SKIP_FOOD = {
      'dough': true, 'wheat_flour': true, 'sea_salt': true, 'cheese': true,
      'bread_slice': true, 'toast': true, 'sweet_berry_jam': true, 'glow_berry_jam': true,
      'sweet_berry_jam_toast': true, 'glow_berry_jam_toast': true, 'cheese_sandwich': true,
      'cheese_toastie': true, 'raw_meatlovers_pizza': true, 'cooked_meatlovers_pizza': true,
      'meatlovers_pizza_slice': true, 'raw_vegetable_pizza': true, 'cooked_vegetable_pizza': true,
      'vegetable_pizza_slice': true, 'package': true
    }

    var allFurnIds = []
    var itemReg = $VsBuiltInRegistries.ITEM
    itemReg.keySet().forEach(rl => {
      var ns = String(rl.getNamespace())
      var p = String(rl.getPath())
      var full = ns + ':' + p
      if (ns === 'refurbished_furniture') {
        if (RF_SKIP_FOOD[p]) return
        allFurnIds.push({ id: full, ns: ns, p: p })
      } else if (ns === 'interiors') {
        allFurnIds.push({ id: full, ns: ns, p: p })
      } else if (ns === 'beachparty') {
        if (p.match(/(chair|table|lounger|parasol|hammock|umbrella|towel|bar|stool|fridge|radio|tiki|palm_torch|sandcastle|sand_bucket|seashell|message_in_a_bottle|beach_ball|floaty|pool|surfboard|cabinet|lamp|lantern)/)) {
          allFurnIds.push({ id: full, ns: ns, p: p })
        }
      } else if (ns === 'candlelight') {
        if (p.match(/(chair|table|sofa|bench|lamp|chandelier|shelf|cabinet|drawer|counter|sink|stove|bowl|plate|napkin|typewriter|painting|hearth|rose|vase|big_table|side_table|dining)/)) {
          allFurnIds.push({ id: full, ns: ns, p: p })
        }
      } else if (ns === 'kaleidoscope_tavern') {
        if (p.match(/(stool|chair|table|counter|shelf|rack|barrel|lantern|lamp|sign|painting|carpet|curtain|banner|chandelier|sofa|bench|glass_cabinet|bar_)/)) {
          allFurnIds.push({ id: full, ns: ns, p: p })
        }
      } else if (ns === 'meadow') {
        if (p.match(/(chair|table|bench|bed|canopy|flower_box|flower_pot|wheelbarrow|fire_log|shutter|frame|stove_tiles|stove_bench)/)) {
          allFurnIds.push({ id: full, ns: ns, p: p })
        }
      } else if (ns === 'vinery') {
        if (p.match(/(chair|table|wine_rack|flower_box|flower_pot|window|lattice|barrel|shelf|cabinet|storage_pot|stackable_log)/)) {
          allFurnIds.push({ id: full, ns: ns, p: p })
        }
      }
    })

    // 按模组和名称排序，保证商店排列整齐美观（小龙虾家具排最前，其次内饰与其他家具模组）
    var nsOrder = {
      'refurbished_furniture': 1,
      'interiors': 2,
      'candlelight': 3,
      'beachparty': 4,
      'kaleidoscope_tavern': 5,
      'meadow': 6,
      'vinery': 7
    }
    allFurnIds.sort(function(a, b) {
      var oa = nsOrder[a.ns] || 9
      var ob = nsOrder[b.ns] || 9
      if (oa !== ob) return oa - ob
      return a.p < b.p ? -1 : (a.p > b.p ? 1 : 0)
    })

    for (var fi = 0; fi < allFurnIds.length; fi++) {
      var f = allFurnIds[fi]
      var cnt = 1
      var price = 65
      if (f.p.match(/(television|computer|generator|fridge|freezer|stove|microwave|dishwasher|washer|radio|trampoline|chandelier|grill|barbecue|fountain)/)) {
        cnt = 1; price = 180
      } else if (f.p.match(/(sofa|couch|bed|bath|bathtub|shower|toilet|basin|sink|desk|cabinet|drawer|wardrobe|counter|shelf|bookcase|mailbox|mail_box|post_box|doorbell|lightswitch|pool|umbrella|parasol|hammock)/)) {
        cnt = 1; price = 95
      } else if (f.p.match(/(chair|stool|table|bench|cushion|lamp|lantern|ceiling_light|wall_light|plate|vase|towel|flower_box|flower_pot|wine_rack|shutter)/)) {
        cnt = 2; price = 75
      } else if (f.p.match(/(fence|hedge|lattice|stepping_stone|path|curtain|carpet|rug|tile)/)) {
        cnt = 4; price = 60
      }
      decorEntries.push([f.id, cnt, price])
    }

    cats.add(mkCat('tier6_curios', '⑥ 奇趣与装修', 'refurbished_furniture:television', decorEntries))

    shopInfo.setCategoryInfos(cats)

    var nbt = $VsShop.serializeRuntimeNBT(server.registryAccess(), shopInfo)
    var writtenPath = String($UnboundShopIO.writeShopAndStamp(server, shopDir, nbt, UNBOUND_MARKET_VERSION))
    $VsShopHelper.clearCache()
    UNBOUND_MARKET_BUILT_INFO = shopInfo
    UNBOUND_MARKET_SEEDED = true
    syncWorldSavedShop(shopInfo)
    var totalMerchants = 0
    for (var ci = 0; ci < cats.size(); ci++) {
      totalMerchants += cats.get(ci).getMerchants().size()
    }
    console.info('[UnboundMarket] Generated ' + UNBOUND_MARKET_VERSION + ' at ' + writtenPath + ' (' + cats.size() + ' categories, ' + totalMerchants + ' items)')
  } catch (err) {
    console.error('[UnboundMarket] Failed to seed unbound_market.shop: ' + err)
  }
}

ServerEvents.loaded(event => {
  UNBOUND_MARKET_SEEDED = false
  UNBOUND_MARKET_SAVED_SYNCED = false
  UNBOUND_MARKET_BUILT_INFO = null
  seedUnboundMarket(event.server)
})
PlayerEvents.loggedIn(event => seedUnboundMarket(event.server))
