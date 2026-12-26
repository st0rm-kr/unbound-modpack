// kubejs/startup_scripts/player_unbound_jiangnan_grand_estate_blueprint.js
// UNBOUND 商店限定住宅蓝图：江南环水园林府邸（禁止合成，仅限无垠星际商行购买）
// 生效方式: 重启游戏 (startup_scripts 仅在启动时执行)

StartupEvents.registry('item', event => {
    event.create('player_unbound:jiangnan_grand_estate')
        .displayName('§6江南环水园林府邸蓝图 §7(五层·含Create电梯)')
        .texture('player_unbound:item/jiangnan_grand_estate')
        .maxStackSize(1)
        .rarity('epic')
        .tooltip('§e商店限定住宅蓝图 §8| §763×55 · 地上江南园林 + 地下四层大平层')
        .tooltip('§b内含: §f宋韵主府 · 满汉模组厨房 · 东翼牧场屠宰亭 · B1~B4扩建层')
        .tooltip('§a电梯: §fCreate 6.0 五层直达电梯（建好后右键1F顶滑轮一键组装）')
        .tooltip('§7放置提示: 右键预览自动下沉齐平地表，确认后自动无掉落清空地下岩土与水/岩浆')
        .tag('prefab_custom_addon:player_blueprint');
})

// 初始化锁定绑定 NBT: packName / constructionId / locked
ItemEvents.modification(event => {
    event.modify('player_unbound:jiangnan_grand_estate', item => {
        item.setCustomData(`{
            packName: "extension",
            constructionId: "jiangnan_grand_estate",
            locked: 1b
        }`);
    });
})

// 加入 Prefab 创造模式物品栏
StartupEvents.modifyCreativeTab('prefab:prefab_items', event => {
    event.add('player_unbound:jiangnan_grand_estate');
})
