ItemEvents.modifyTooltips(event => {
  const tips = {
    'kubejs:lunar_selenite_mochi':   ['§b外星特产美食 · 月球/尘域', '§7夜视 + 缓降 + 跳跃提升 II · 出货箱估值 §e180 ◎'],
    'kubejs:martian_ember_skewer':   ['§6外星特产美食 · 火星炙域', '§7防火 + 力量 II · 出货箱估值 §e220 ◎'],
    'kubejs:jovian_ammonia_sorbet':  ['§b外星特产美食 · 气态冰巨星', '§7速度 II + 急迫 II · 出货箱估值 §e250 ◎'],
    'kubejs:thalassian_amber_sushi': ['§3外星特产美食 · 海洋行星', '§7水下呼吸 + 海豚的恩惠 + 夜视 · 出货箱估值 §e280 ◎'],
    'kubejs:zero_g_bubble_parfait':  ['§d外星特产美食 · 微重力群星', '§7生命恢复 II + 跳跃提升 II · 出货箱估值 §e300 ◎'],
    'kubejs:abyssal_jelly_hotpot':   ['§c外星特产美食 · 深渊地层', '§7伤害吸收 II + 抗性提升 + 防火 · 出货箱估值 §e340 ◎'],
    'kubejs:rift_chorus_star_tea':   ['§5外星特产美食 · 裂隙虚空', '§7抗性提升 II + 急迫 II + 夜视 · 出货箱估值 §e400 ◎'],
    'kubejs:solar_corona_feast':     ['§e✦ 外星高阶盛宴 · 恒星冠冕', '§7全套战斗与探索强化 · 出货箱估值 §e520 ◎'],
    'kubejs:zero_g_starfruit_tart':  ['§b✦ 巨构御膳 · 轨道零重力果园', '§7长效缓降 + 跳跃 III + 速度 II · 出货箱估值 §e850 ◎'],
    'kubejs:magma_truffle_ramen':    ['§6✦ 巨构御膳 · 超深地幔珍馐', '§7长效防火 + 急迫 III + 力量 II + 吸收 III · 出货箱估值 §e1250 ◎'],
    'kubejs:void_frostberry_elixir': ['§5✦ 巨构御膳 · 虚空裂隙星酿', '§7超长夜视 + 抗性 II + 急迫 III + 幸运 II · 出货箱估值 §e1750 ◎'],
    'kubejs:dyson_corona_banquet':   ['§e★ 终极宇宙满汉全席 · 戴森日冕', '§7吸收 V + 力量/速度/急迫 III + 抗性 II · 出货箱估值 §e2500 ◎']
  }
  Object.keys(tips).forEach(id => {
    event.add(id, tips[id])
  })
})
