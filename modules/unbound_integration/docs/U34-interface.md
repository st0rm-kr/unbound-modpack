# U34 接口边界与待整合核对项

本模块按当前工作区已有实现接线。这里只消费公开投影，不改提供方、存档或权限判定。

* 委派统称 v1。本地 [EngineeringBridge 目录](U33C-access.md) 与 [EngineeringActions](U33D-actions.md) 的 JSON 为 v1，[EngineeringAtlas.snapshot](U33D.md) 的既有根对象为 **v2**。沿用原签名、版本、字段上限和通道，拒绝给 Atlas 改版、增加字段或以详情授予写权限。
* 熔炉的 kind 和 type 都是 `furnace`，按原样比较稳定 body。预览和实例共用同一颗恒星的一个独立位置，两个 UUID 互异。预览不选轨，build 请求不带 orbit 键。成功快照必须移除预览，并出现此前没有的同星熔炉实例。新 UUID 与预览的 revision 属于不同对象，不能要求两个修订串不同。普通轨道仍保留预览并移除已占候选轨。旧的戴森球和计算机记录不迁移。
* v1 不含恒星目录、供电授权、技术或扣料凭证。服务端以本人可见的最新行、修订、条件与动作复查，Mega 在写入点判定恒星身份、技术、有效授权与已竣工电源、扣料、占位及发电唯一性。Atlas 可缺失，不能用天体名称、展示文本、客户端状态、关联或同星戴森球推断许可。
* 主代理已核对 Mega 的接口说明。Detail 的 building 区分建设与建成后阶段，phase、state、issue、efficiency 和 rate 保留原文。建设显示 v1 progress/total，生产显示本批实付工时，零分母表示没有进度记录。动画不结算、不推断已领取，缺采样时不推算生产。
* Material 仅有 item、name、need、deployed、transit、sent、returned、rate。建设经现场平台发射，deployed 表示轨道实收。生产投料直达炉内托管，产物另列库存行，逐行显示服务端名称与 deployed 库存，transit 正常为零。不得用已发减退回、在途、个人背包或专网补数。未知量保留为未知。
* 配方、投料、生产和现场操作等均为不透明选项，沿用实体会话的 list、确认、复查、commit。令牌、权限和后果由提供方给出，缺后果只读。展示文案沿用原脱敏限制。现场进入若使锚点失效，以既有会话关闭和实际到达为准，不重投。
