/* ======================================================== */
/* 毕设项目：基于WiFi与视频信号的人群监测系统数据库脚本     */
/* 包含功能：设备管理、报警阈值、噪声抑制结果存储、热力图   */
/* ======================================================== */

DROP DATABASE IF EXISTS crowd_monitor;
CREATE DATABASE crowd_monitor;
USE crowd_monitor;

/* 1. 用户表 (系统管理员) */
CREATE TABLE `tb_user` (
                           `id` bigint NOT NULL AUTO_INCREMENT,
                           `username` varchar(50) NOT NULL COMMENT '用户名',
                           `password` varchar(100) NOT NULL COMMENT '加密密码',
                           `role` varchar(20) DEFAULT 'USER',
                           PRIMARY KEY (`id`),
                           UNIQUE KEY `username` (`username`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统用户表';

/* 2. 设备表 (增加配置与阈值字段) */
CREATE TABLE `tb_device` (
                             `id` int NOT NULL AUTO_INCREMENT,
                             `device_code` varchar(50) NOT NULL COMMENT '设备唯一编码 (业务主键)',
                             `device_name` varchar(50) NOT NULL COMMENT '设备自定义名称',
                             `device_type` varchar(20) NOT NULL COMMENT '类型: VIDEO / WIFI',
                             `ip_address` varchar(50) DEFAULT NULL COMMENT 'IP地址',
                             `location` varchar(100) DEFAULT NULL COMMENT '部署位置 (如: 一楼大厅)',
                             `status` int DEFAULT '1' COMMENT '状态: 0-离线, 1-在线',
                             `last_active` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '最后心跳时间',
                             `alarm_threshold` int DEFAULT 50 COMMENT '拥挤报警阈值 (超过此人数触发预警)',
                             PRIMARY KEY (`id`),
                             UNIQUE KEY `idx_device_code` (`device_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='采集设备管理表';

/* 3. 流量日志表 (增加报警标记) */
CREATE TABLE `tb_traffic_log` (
                                  `id` bigint NOT NULL AUTO_INCREMENT,
                                  `device_id` varchar(50) NOT NULL COMMENT '关联设备编码',
                                  `count_num` int NOT NULL COMMENT '统计人数 (经过噪声抑制后的结果)',
                                  `source_type` varchar(20) NOT NULL COMMENT '来源: VIDEO / WIFI',
                                  `is_alarm` tinyint(1) DEFAULT 0 COMMENT '是否触发报警: 0-正常, 1-拥挤报警',
                                  `log_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '采集时间',
                                  PRIMARY KEY (`id`),
                                  KEY `idx_time` (`log_time`),
                                  KEY `idx_device` (`device_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='人群流量历史日志表';

/* 4. 热力图数据表 */
CREATE TABLE `tb_heatmap_data` (
                                   `id` bigint NOT NULL AUTO_INCREMENT,
                                   `device_id` varchar(50) NOT NULL COMMENT '关联设备编码',
                                   `log_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '时间戳',
                                   `coordinate_json` json DEFAULT NULL COMMENT '坐标集合 (JSON格式)',
                                   PRIMARY KEY (`id`),
                                   KEY `idx_device_time` (`device_id`, `log_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='人群分布热力数据表';


-- 创建 AI 问答记录表
CREATE TABLE `tb_ai_chat_log` (
                                  `id` bigint NOT NULL AUTO_INCREMENT,
                                  `user_question` text NOT NULL COMMENT '用户的问题',
                                  `ai_response` text COMMENT 'AI的回答',
                                  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '提问时间',
                                  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='AI智能助手问答记录';
/* ======================================================== */
/* 初始化基础数据 */
/* ======================================================== */

-- 1. 管理员账号: admin / 123456
INSERT INTO `tb_user` (`username`, `password`, `role`)
VALUES ('admin', '$2a$10$N.zmdr9k7uOCQb376NoUnutj8iAt8AEUL9ot.zSp.9rPs8Zk2jSaO', 'ADMIN');

-- 2. 预置摄像头设备 (阈值设为 5 人，方便你测试报警效果)
INSERT INTO `tb_device` (`device_code`, `device_name`, `device_type`, `location`, `status`, `alarm_threshold`)
VALUES ('cam_01', '正门主监控', 'VIDEO', '图书馆一楼', 1, 5);

-- 3. 预置WiFi探针设备
INSERT INTO `tb_device` (`device_code`, `device_name`, `device_type`, `location`, `status`, `alarm_threshold`)
VALUES ('wifi_probe_01', '大厅WiFi探针', 'WIFI', '图书馆一楼', 1, 50);