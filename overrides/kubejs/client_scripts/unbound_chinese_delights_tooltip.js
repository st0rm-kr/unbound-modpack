ItemEvents.modifyTooltips(event => {
  const tips = {
    'kubejs:board_noodles':            ['§6中华面食原料', '§7手工切面或机械动力辊压成型 · 熬制安徽牛肉板面必备'],
    'kubejs:anhui_beef_board_noodles': ['§c★ 中华街头名吃 · 安徽太和', '§7红油浓香宽面配卤牛肉 · 力量 + 舒适'],
    'kubejs:wuhan_hot_dry_noodles':    ['§e★ 中华街头名吃 · 武汉过早', '§7浓醇芝麻花生酱拌面 · 速度 + 滋养'],
    'kubejs:liuzhou_luosifen':         ['§d★ 中华街头名吃 · 广西柳州', '§7酸笋红油鲜香米粉 · 急迫 + 舒适'],
    'kubejs:xian_roujiamo':            ['§6★ 中华街头名吃 · 古都西安', '§7酥脆白吉馍夹浓汁腊肉 · 抗性提升'],
    'kubejs:tianjin_jianbing':         ['§e★ 中华街头名吃 · 津门早点', '§7脆馃箅配蛋葱甜面酱 · 急迫'],
    'kubejs:shanghai_xiaolongbao':     ['§b★ 中华名点 · 江南灌汤', '§7薄皮鲜汁小笼包 · 生命恢复 + 舒适'],
    'kubejs:chongqing_tripe_hotpot':   ['§c✦ 巴渝硬核盛宴 · 山城九宫格', '§7七上八下麻辣毛肚牛油锅 · 防火 + 力量 II + 滋养'],
    'kubejs:beijing_tanghulu':         ['§c★ 老北京传统小吃', '§7晶莹冰糖裹鲜果 · 速度提升'],
    'kubejs:yangzhou_fried_rice':      ['§e★ 淮扬经典主食', '§7粒粒分明金包银虾仁蛋炒饭 · 滋养'],
    'kubejs:sichuan_mapo_tofu':        ['§c★ 川菜名肴 · 麻辣鲜香', '§7嫩豆腐配牛肉末豆瓣红油 · 防火 + 舒适'],
    'kubejs:kung_pao_chicken':         ['§6★ 经典宫廷名菜', '§7糊辣荔枝口花生鸡丁 · 力量 + 滋养'],
    'kubejs:suancai_fish':             ['§e★ 川渝经典硬菜', '§7金汤老坛酸菜嫩鱼片 · 水下呼吸 + 舒适'],
    'kubejs:cantonese_char_siu_bao':   ['§6★ 广式早茶名点', '§7蜜汁叉烧松软蒸包 · 舒适'],
    'kubejs:teppanyaki_squid_skewer':  ['§d★ 夜市灵魂烧烤', '§7铁板滋滋椒盐辣酱鱿鱼须 · 速度 + 海豚的恩惠'],
    'kubejs:iced_sour_plum_soup':      ['§5★ 解腻消暑古法饮品', '§7冰镇酸梅甘醇解辣 · 防火 + 急迫']
  }
  Object.keys(tips).forEach(id => {
    event.add(id, tips[id])
  })
})
