-- ----------------------------
-- Table structure for dingding_setting
-- 钉钉群机器人配置表，支持保存多个机器人，字段与DingTalkUtil入参对应
-- ----------------------------
DROP TABLE IF EXISTS `dingding_setting`;
CREATE TABLE `dingding_setting`  (
  `setting_id` varchar(50) CHARACTER SET utf8 COLLATE utf8_unicode_ci NOT NULL COMMENT '配置编号',
  `name` varchar(100) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL COMMENT '机器人名称（如：DAG调度告警群）',
  `webhook` varchar(500) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL COMMENT '机器人完整webhook地址（含access_token）',
  `secret` varchar(200) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL COMMENT '加签密钥（为空表示不加签，走关键词或IP白名单）',
  `send_config` text CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL COMMENT '发送配置(JSON字符串，代码中解析)，如：{"atMobiles":["13800000000"],"atUserIds":["user1"],"isAtAll":false}，后续新增配置项直接扩展JSON，无需加字段',
  `status` varchar(2) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT '1' COMMENT '状态（1：启用，0：禁用）',
  `remark` varchar(500) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL COMMENT '备注',
  `create_time` datetime(0) NULL DEFAULT NULL COMMENT '创建时间',
  PRIMARY KEY (`setting_id`) USING BTREE,
  INDEX `idx_status`(`status`) USING BTREE,
  INDEX `idx_create_time`(`create_time`) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8 COLLATE = utf8_unicode_ci COMMENT = '钉钉群机器人配置' ROW_FORMAT = Dynamic;
