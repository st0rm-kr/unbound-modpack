// UNBOUND · 注册 AE2 通用压印模板（Universal Press），一块压印模板即可压印逻辑/运算/工程/硅/并行全部电路！
StartupEvents.registry('item', event => {
  event.create('universal_press')
    .displayName('通用压印模板')
    .maxStackSize(64)
    .rarity('rare')
    .texture('kubejs:item/universal_press')
    .tooltip('§b可用于 AE2 / ExtendedAE 压印器，直接压印全部电路与硅板')
    .tooltip('§7支持：逻辑 / 运算 / 工程 / 硅 / 并行处理器压印')
})
