// UNBOUND · 中华八大菜系 80 道原生森罗物语炒锅（kaleidoscope_cookery:pot）配方
ServerEvents.recipes(event => {
  let added = 0
  const wok = (id, ingredients, stirFry, time) => {
    const outId = 'kubejs:' + id
    if (!Item.exists(outId)) return
    const ingObjs = []
    for (let i = 0; i < ingredients.length; i++) {
      const s = ingredients[i]
      if (s.startsWith('#')) {
        ingObjs.push({ tag: s.slice(1) })
      } else {
        if (!Item.exists(s)) return
        ingObjs.push({ item: s })
      }
    }
    event.custom({
      type: 'kaleidoscope_cookery:pot',
      time: time || 200,
      stir_fry_count: stirFry || 3,
      carrier: { item: 'minecraft:bowl' },
      ingredients: ingObjs,
      result: { id: outId, count: 1 }
    }).id('unbound:chinese_wok/' + id)
    added++
  }
  wok('wok_koushui_chicken', ['minecraft:chicken', '#c:crops/chili_pepper', '#c:crops/peanut', '#c:crops/green_onion', '#c:foods/soy_sauce'], 3, 220)
  wok('wok_fuqi_feipian', ['minecraft:beef', '#c:crops/chili_pepper', '#c:crops/peanut', '#c:crops/garlic', '#c:foods/soy_sauce'], 4, 240)
  wok('wok_yuxiang_eggplant', ['#c:crops/eggplant', 'minecraft:porkchop', '#c:crops/chili_pepper', '#c:crops/garlic', '#c:foods/vinegar'], 3, 220)
  wok('wok_ganbian_green_beans', ['minecraft:kelp', 'minecraft:porkchop', '#c:crops/chili_pepper', '#c:crops/garlic', '#c:salts'], 4, 240)
  wok('wok_mayi_shangshu', ['#c:foods/raw_pasta', 'minecraft:porkchop', '#c:crops/chili_pepper', '#c:crops/green_onion', '#c:foods/soy_sauce'], 4, 240)
  wok('wok_gongbao_shrimp', ['#c:foods/raw_shrimp', '#c:crops/peanut', '#c:crops/chili_pepper', '#c:crops/green_onion', 'minecraft:sugar'], 4, 240)
  wok('wok_dandan_noodles', ['#c:foods/raw_pasta', 'minecraft:porkchop', '#c:crops/chili_pepper', '#c:foods/peanut_butter', '#c:crops/green_onion'], 3, 220)
  wok('wok_ganguo_cauliflower', ['#c:crops/cabbage', 'minecraft:porkchop', '#c:crops/chili_pepper', '#c:crops/garlic', '#c:foods/soy_sauce'], 4, 240)
  wok('wok_ganguo_intestine', ['minecraft:porkchop', '#c:crops/chili_pepper', '#c:crops/ginger', '#c:crops/garlic', '#c:crops/green_onion'], 5, 260)
  wok('wok_suanni_pork', ['minecraft:porkchop', '#c:crops/garlic', '#c:crops/cucumber', '#c:crops/chili_pepper', '#c:foods/soy_sauce'], 3, 220)
  wok('wok_spicy_crayfish', ['#c:foods/raw_shrimp', '#c:crops/chili_pepper', '#c:crops/garlic', '#c:crops/ginger', '#c:foods/cooking_oil'], 5, 260)
  wok('wok_spicy_crab', ['minecraft:cod', '#c:foods/raw_shrimp', '#c:crops/chili_pepper', '#c:crops/ginger', '#c:crops/green_onion'], 5, 260)
  wok('wok_chili_fried_pork', ['minecraft:porkchop', '#c:crops/chili_pepper', '#c:crops/garlic', '#c:foods/soy_sauce', '#c:foods/cooking_oil'], 4, 240)
  wok('wok_duojiao_fish_head', ['minecraft:salmon', '#c:crops/chili_pepper', '#c:crops/garlic', '#c:crops/ginger', '#c:crops/green_onion'], 4, 240)
  wok('wok_maoshi_braised_pork', ['minecraft:porkchop', 'minecraft:porkchop', 'minecraft:sugar', '#c:crops/chili_pepper', '#c:crops/ginger'], 5, 260)
  wok('wok_dongan_chicken', ['minecraft:chicken', '#c:crops/ginger', '#c:crops/chili_pepper', '#c:foods/vinegar', '#c:crops/green_onion'], 4, 240)
  wok('wok_kouwei_shrimp', ['#c:foods/raw_shrimp', '#c:crops/chili_pepper', '#c:crops/garlic', '#c:foods/soy_sauce', '#c:salts'], 5, 260)
  wok('wok_waipocai_egg', ['#c:eggs', '#c:crops/cabbage', '#c:crops/chili_pepper', '#c:crops/garlic', '#c:salts'], 3, 220)
  wok('wok_nongjia_yixiang', ['minecraft:porkchop', '#c:eggs', '#c:crops/chili_pepper', '#c:crops/garlic', '#c:foods/soy_sauce'], 4, 240)
  wok('wok_leilajiao_egg', ['#c:crops/chili_pepper', '#c:eggs', '#c:crops/garlic', '#c:foods/vinegar', '#c:foods/soy_sauce'], 3, 220)
  wok('wok_hupi_pepper', ['#c:crops/chili_pepper', '#c:crops/chili_pepper', '#c:crops/garlic', '#c:foods/vinegar', '#c:foods/soy_sauce'], 3, 220)
  wok('wok_suanmiao_pork', ['minecraft:porkchop', '#c:crops/garlic', '#c:crops/green_onion', '#c:foods/soy_sauce', '#c:salts'], 3, 220)
  wok('wok_ganchao_niuhe', ['minecraft:beef', '#c:foods/raw_pasta', '#c:crops/green_onion', '#c:crops/onion', '#c:foods/soy_sauce'], 5, 260)
  wok('wok_bifengtang_crab', ['minecraft:cod', '#c:foods/raw_shrimp', '#c:crops/garlic', '#c:crops/chili_pepper', '#c:foods/cooking_oil'], 5, 260)
  wok('wok_haoyou_lettuce', ['#c:crops/lettuce', '#c:crops/lettuce', '#c:crops/garlic', '#c:foods/soy_sauce'], 2, 200)
  wok('wok_garlic_scallop', ['#c:foods/raw_shrimp', '#c:foods/raw_pasta', '#c:crops/garlic', '#c:crops/green_onion', '#c:foods/soy_sauce'], 3, 220)
  wok('wok_pineapple_pork', ['minecraft:porkchop', 'minecraft:apple', '#c:foods/batter', 'minecraft:sugar', '#c:foods/vinegar'], 4, 240)
  wok('wok_douchi_ribs', ['minecraft:porkchop', '#c:crops/garlic', '#c:crops/chili_pepper', '#c:foods/soy_sauce', '#c:flours/wheat'], 4, 240)
  wok('wok_salted_fish_fried_rice', ['#c:foods/cooked_rice', 'minecraft:chicken', 'minecraft:cod', '#c:eggs', '#c:crops/green_onion'], 4, 240)
  wok('wok_lawei_claypot_rice', ['#c:foods/cooked_rice', '#c:foods/bacon', '#c:crops/cabbage', '#c:foods/soy_sauce', '#c:crops/green_onion'], 4, 240)
  wok('wok_shrimp_egg', ['#c:foods/raw_shrimp', '#c:eggs', '#c:eggs', '#c:crops/green_onion', '#c:salts'], 3, 220)
  wok('wok_white_cut_chicken', ['minecraft:chicken', '#c:crops/ginger', '#c:crops/green_onion', '#c:salts', '#c:foods/cooking_oil'], 3, 220)
  wok('wok_jiuzhuan_dachang', ['minecraft:porkchop', 'minecraft:sugar', '#c:foods/vinegar', '#c:foods/soy_sauce', '#c:crops/ginger'], 5, 260)
  wok('wok_congshao_seacucumber', ['minecraft:kelp', 'minecraft:cod', '#c:crops/green_onion', '#c:crops/green_onion', '#c:foods/soy_sauce'], 5, 260)
  wok('wok_sweet_sour_carp', ['minecraft:cod', '#c:foods/batter', 'minecraft:sugar', '#c:foods/vinegar', '#c:crops/ginger'], 4, 240)
  wok('wok_congbiao_mutton', ['minecraft:mutton', '#c:crops/green_onion', '#c:crops/green_onion', '#c:foods/soy_sauce', '#c:foods/vinegar'], 4, 240)
  wok('wok_jingjiang_pork', ['minecraft:porkchop', '#c:crops/green_onion', '#c:foods/soy_sauce', 'minecraft:sugar', '#c:foods/tofu'], 4, 240)
  wok('wok_muxu_pork', ['minecraft:porkchop', '#c:eggs', '#c:crops/cucumber', 'minecraft:brown_mushroom', '#c:foods/soy_sauce'], 3, 220)
  wok('wok_baochao_yaohua', ['minecraft:porkchop', '#c:crops/green_onion', '#c:crops/ginger', '#c:crops/garlic', '#c:foods/vinegar'], 5, 260)
  wok('wok_liuganjian', ['minecraft:porkchop', 'minecraft:carrot', '#c:crops/cucumber', '#c:crops/garlic', '#c:foods/soy_sauce'], 4, 240)
  wok('wok_zhajiang_noodles', ['#c:foods/raw_pasta', 'minecraft:porkchop', '#c:crops/cucumber', '#c:crops/green_onion', '#c:foods/soy_sauce'], 4, 240)
  wok('wok_scallion_beef', ['minecraft:beef', '#c:crops/green_onion', '#c:crops/ginger', '#c:foods/soy_sauce', '#c:foods/cooking_oil'], 4, 240)
  wok('wok_squirrel_fish', ['minecraft:salmon', '#c:foods/batter', '#c:crops/tomato', 'minecraft:sugar', '#c:foods/vinegar'], 5, 260)
  wok('wok_lion_head', ['minecraft:porkchop', 'minecraft:porkchop', '#c:eggs', '#c:crops/cabbage', '#c:foods/soy_sauce'], 4, 240)
  wok('wok_xiangyou_eel', ['minecraft:cod', '#c:crops/garlic', '#c:crops/ginger', '#c:crops/green_onion', '#c:foods/soy_sauce'], 4, 240)
  wok('wok_salted_duck', ['minecraft:chicken', '#c:salts', '#c:crops/ginger', '#c:crops/green_onion'], 3, 220)
  wok('wok_beggar_chicken', ['minecraft:chicken', 'minecraft:brown_mushroom', '#c:crops/ginger', '#c:crops/green_onion', '#c:foods/soy_sauce'], 5, 260)
  wok('wok_westlake_fish', ['minecraft:cod', '#c:foods/vinegar', 'minecraft:sugar', '#c:crops/ginger', '#c:foods/soy_sauce'], 4, 240)
  wok('wok_longjing_shrimp', ['#c:foods/raw_shrimp', '#c:foods/raw_shrimp', '#c:eggs', 'minecraft:kelp', '#c:salts'], 3, 220)
  wok('wok_youmen_bamboo', ['minecraft:bamboo', 'minecraft:bamboo', 'minecraft:sugar', '#c:foods/soy_sauce', '#c:foods/cooking_oil'], 3, 220)
  wok('wok_scallion_oil_noodles', ['#c:foods/raw_pasta', '#c:crops/green_onion', '#c:crops/green_onion', '#c:foods/soy_sauce', 'minecraft:sugar'], 3, 220)
  wok('wok_meicai_pork', ['minecraft:porkchop', 'minecraft:porkchop', '#c:crops/cabbage', '#c:foods/soy_sauce', 'minecraft:sugar'], 5, 260)
  wok('wok_stinky_mandarin_fish', ['minecraft:salmon', 'minecraft:porkchop', '#c:crops/chili_pepper', '#c:crops/garlic', '#c:foods/soy_sauce'], 5, 260)
  wok('wok_mao_tofu', ['#c:foods/tofu', '#c:foods/tofu', '#c:crops/chili_pepper', '#c:crops/green_onion', '#c:foods/cooking_oil'], 3, 220)
  wok('wok_yipin_pot', ['minecraft:porkchop', '#c:foods/tofu', '#c:eggs', 'minecraft:bamboo', '#c:crops/cabbage'], 5, 260)
  wok('wok_lychee_pork', ['minecraft:porkchop', 'minecraft:potato', 'minecraft:sugar', '#c:foods/vinegar', '#c:foods/soy_sauce'], 4, 240)
  wok('wok_drunken_ribs', ['minecraft:porkchop', '#c:crops/garlic', 'minecraft:sugar', '#c:foods/vinegar', '#c:foods/cooking_oil'], 4, 240)
  wok('wok_oyster_omelette', ['#c:foods/raw_shrimp', '#c:eggs', '#c:crops/lettuce', '#c:flours/wheat', '#c:crops/green_onion'], 3, 220)
  wok('wok_shacha_noodles', ['#c:foods/raw_pasta', '#c:foods/peanut_butter', '#c:foods/raw_shrimp', '#c:foods/tofu', '#c:crops/garlic'], 4, 240)
  wok('wok_cola_wings', ['minecraft:chicken', 'minecraft:chicken', 'minecraft:sugar', '#c:foods/soy_sauce', '#c:crops/ginger'], 4, 240)
  wok('wok_guobaorou', ['minecraft:porkchop', '#c:foods/batter', 'minecraft:sugar', '#c:foods/vinegar', 'minecraft:carrot'], 4, 240)
  wok('wok_liurouduan', ['minecraft:porkchop', '#c:foods/batter', '#c:crops/chili_pepper', '#c:crops/garlic', '#c:foods/soy_sauce'], 4, 240)
  wok('wok_iron_pot_goose', ['minecraft:chicken', 'minecraft:chicken', 'minecraft:potato', '#c:foods/raw_pasta', '#c:foods/soy_sauce'], 5, 260)
  wok('wok_pork_vermicelli', ['minecraft:porkchop', '#c:foods/raw_pasta', '#c:crops/cabbage', '#c:crops/ginger', '#c:foods/soy_sauce'], 4, 240)
  wok('wok_suancai_pork', ['minecraft:porkchop', '#c:crops/cabbage', '#c:crops/garlic', '#c:crops/ginger', '#c:salts'], 4, 240)
  wok('wok_basi_sweet_potato', ['minecraft:potato', 'minecraft:potato', 'minecraft:sugar', 'minecraft:sugar', '#c:foods/cooking_oil'], 4, 240)
  wok('wok_cumin_mutton', ['minecraft:mutton', '#c:crops/onion', '#c:crops/chili_pepper', '#c:salts', '#c:foods/cooking_oil'], 4, 240)
  wok('wok_cumin_beef', ['minecraft:beef', '#c:crops/onion', '#c:crops/chili_pepper', '#c:salts', '#c:foods/cooking_oil'], 4, 240)
  wok('wok_youpo_noodles', ['#c:foods/raw_pasta', '#c:crops/chili_pepper', '#c:crops/garlic', '#c:crops/green_onion', '#c:foods/vinegar'], 3, 220)
  wok('wok_guoyou_noodles', ['#c:foods/raw_pasta', 'minecraft:mutton', '#c:crops/tomato', '#c:crops/onion', '#c:crops/chili_pepper'], 4, 240)
  wok('wok_suanla_potato', ['minecraft:potato', 'minecraft:potato', '#c:crops/chili_pepper', '#c:foods/vinegar', '#c:crops/garlic'], 3, 220)
  wok('wok_chive_egg', ['#c:eggs', '#c:eggs', '#c:crops/green_onion', '#c:salts'], 2, 200)
  wok('wok_sweet_sour_ribs', ['minecraft:porkchop', 'minecraft:porkchop', 'minecraft:sugar', '#c:foods/vinegar', '#c:foods/soy_sauce'], 4, 240)
  wok('wok_homestyle_tofu', ['#c:foods/tofu', '#c:crops/chili_pepper', '#c:crops/garlic', '#c:foods/soy_sauce', '#c:crops/green_onion'], 3, 220)
  wok('wok_braised_eggplant', ['#c:crops/eggplant', '#c:crops/eggplant', '#c:crops/garlic', '#c:foods/soy_sauce', 'minecraft:sugar'], 3, 220)
  wok('wok_black_pepper_beef', ['minecraft:beef', '#c:crops/onion', '#c:crops/chili_pepper', '#c:foods/soy_sauce', '#c:foods/butter'], 4, 240)
  wok('wok_onion_beef', ['minecraft:beef', '#c:crops/onion', '#c:crops/garlic', '#c:foods/soy_sauce', '#c:foods/cooking_oil'], 3, 220)
  wok('wok_sanxian_chowmein', ['#c:foods/raw_pasta', '#c:foods/raw_shrimp', '#c:eggs', '#c:crops/cabbage', '#c:foods/soy_sauce'], 4, 240)
  wok('wok_vinegar_cabbage', ['#c:crops/cabbage', '#c:crops/cabbage', '#c:foods/vinegar', '#c:crops/chili_pepper', '#c:crops/garlic'], 3, 220)
  wok('wok_celery_lily', ['#c:crops/celery', '#c:foods/raw_shrimp', '#c:crops/peanut', '#c:crops/garlic', '#c:salts'], 3, 220)
  console.info('[UnboundChineseWok80] Registered ' + added + '/80 Chinese wok stir-fry recipes')
})
