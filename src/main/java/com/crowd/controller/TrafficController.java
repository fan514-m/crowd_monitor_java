package com.crowd.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.crowd.entity.Device;
import com.crowd.entity.HeatmapData;
import com.crowd.entity.TrafficLog;
import com.crowd.mapper.DeviceMapper;
import com.crowd.mapper.HeatmapMapper;
import com.crowd.mapper.TrafficMapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1")
@CrossOrigin
public class TrafficController {

    @Autowired private TrafficMapper trafficMapper;
    @Autowired private HeatmapMapper heatmapMapper;
    @Autowired private DeviceMapper deviceMapper; // 注入 DeviceMapper

    /**
     * 核心融合算法函数 (Fusion Operator)
     * 逻辑：N_fused = (N1*C1 + N2*C2) / (C1 + C2)
     */
    private int calculateFusedCount(int currentCount, double currentConf, TrafficLog otherLog) {
        // 如果没有“另一半”数据，直接返回当前人数
        if (otherLog == null || otherLog.getConfidence() == null) {
            return  currentCount;
        }

        int n1 = currentCount;
        double c1 = currentConf;
        int n2 = otherLog.getCountNum();
        double c2 = otherLog.getConfidence();

        // 防止分母为 0 的极端情况
        if (c1 + c2 == 0) {
            return (int) Math.round((n1 + n2) / 2.0);
        }

        // 加权融合公式
        return (int) Math.round((n1 * c1 + n2 * c2) / (c1 + c2));
    }

    @PostMapping("/data/upload")
    public String uploadData(@RequestBody Map<String, Object> payload) {
        try {
            // 1. 解析基础数据
            String deviceId = payload.getOrDefault("deviceId", "unknown_device").toString();
            int count = Integer.parseInt(payload.get("count").toString());
            String source = payload.get("source").toString();
            Double confidence = payload.containsKey("confidence") ?
                    Double.parseDouble(payload.get("confidence").toString()) : 1.0;

            // 2. 设备自动注册与状态维护
            Device device = handleDeviceStatus(deviceId, source);

            // 3. 获取当前时间并去掉毫秒/微秒，锁定到“整秒”
            //寻找“另一半”：要求 source 不同，且 log_time 的秒级精度与当前一致
            LocalDateTime now = LocalDateTime.now().withNano(0);
            String otherSource = "VIDEO".equals(source) ? "WIFI" : "VIDEO";
            QueryWrapper<TrafficLog> otherQuery = new QueryWrapper<>();
            otherQuery.eq("source_type", otherSource)
                    // 这里的 apply 会让数据库只比较到秒
                    .apply("DATE_FORMAT(log_time, '%Y-%m-%d %H:%i:%s') = DATE_FORMAT({0}, '%Y-%m-%d %H:%i:%s')", now)
                    .orderByDesc("log_time")
                    .last("LIMIT 1");

            TrafficLog otherLog = trafficMapper.selectOne(otherQuery);
            // 调用融合函数
            int fusedCount = calculateFusedCount(count, confidence, otherLog);

            // 4. 预警判断 (基于融合后的结果更稳健)
            int isAlarm = 0;
            if (device != null && device.getAlarmThreshold() != null) {
                if (fusedCount > device.getAlarmThreshold()) {
                    isAlarm = 1;
                }
            }

            // 5. 存储流量日志 (包含原始数据和融合数据)
            TrafficLog log = new TrafficLog();
            log.setDeviceId(deviceId);
            log.setCountNum(count);
            log.setSourceType(source);
            log.setConfidence(confidence);
            log.setFusedCount(fusedCount); // 存储融合结果
            log.setIsAlarm(isAlarm);
            log.setLogTime(LocalDateTime.now());
            trafficMapper.insert(log);

            // 6. 存储热力图数据
            if (payload.containsKey("coordinates")) {
                saveHeatmapData(deviceId, payload.get("coordinates"));
            }

            return "SUCCESS";
        } catch (Exception e) {
            e.printStackTrace();
            return "ERROR";
        }
    }

    // 辅助方法：设备状态处理
    private Device handleDeviceStatus(String deviceId, String source) {
        QueryWrapper<Device> query = new QueryWrapper<>();
        query.eq("device_code", deviceId);
        Device device = deviceMapper.selectOne(query);

        if (device == null) {
            device = new Device();
            device.setAlarmThreshold(50);
            device.setDeviceCode(deviceId);
            device.setDeviceName("自动发现-" + deviceId);
            device.setDeviceType(source);
            device.setStatus(1);
            device.setLastActive(LocalDateTime.now());
            deviceMapper.insert(device);
        } else {
            device.setLastActive(LocalDateTime.now());
            if (device.getStatus() == null || device.getStatus() != 0) {
                device.setStatus(1);
            }
            deviceMapper.updateById(device);
        }
        return device;
    }

    // 辅助方法：存储热力图
    private void saveHeatmapData(String deviceId, Object coords) throws Exception {
        HeatmapData heatmap = new HeatmapData();
        heatmap.setDeviceId(deviceId);
        heatmap.setCoordinateJson(new ObjectMapper().writeValueAsString(coords));
        heatmap.setLogTime(LocalDateTime.now());
        heatmapMapper.insert(heatmap);
    }

    // 新增：获取今日每小时平均人数 (用于时段分析)
    // 返回格式：{ "10:00": 25, "11:00": 40, ... }
    @GetMapping("/stats/hourly")
    public Map<String, Double> getHourlyStats() {
        // 这里用 MyBatis-Plus 的原生 SQL 可能会比较复杂，
        // 为了演示方便，我们查出今天的记录在内存里算，或者写 SQL。
        // 简单起见，我们查今天所有 VIDEO 数据
        QueryWrapper<TrafficLog> wrapper = new QueryWrapper<>();
        wrapper.apply("DATE(log_time) = CURDATE()");
        wrapper.eq("source_type", "VIDEO");
        List<TrafficLog> logs = trafficMapper.selectList(wrapper);

        // 按小时分组求平均
        Map<Integer, Double> stats = logs.stream()
                .collect(Collectors.groupingBy(
                        l -> l.getLogTime().getHour(),
                        Collectors.averagingInt(TrafficLog::getCountNum)
                ));

        // 格式化 Key 为字符串 "10:00"
        Map<String, Double> result = new TreeMap<>();
        stats.forEach((hour, avg) -> {
            result.put(String.format("%02d:00", hour), avg);
        });
        return result;
    }


    // 2. 查询实时数据 (不变，略)
    @GetMapping("/stats/realtime")
    public Map<String, Object> getRealtimeStats() {
        QueryWrapper<TrafficLog> wrapper = new QueryWrapper<>();
        wrapper.orderByDesc("log_time");
        wrapper.last("LIMIT 1");
        TrafficLog log = trafficMapper.selectOne(wrapper);
        Map<String, Object> result = new HashMap<>();
        if (log != null) {
            result.put("count", log.getCountNum());
            result.put("timestamp", log.getLogTime());
            result.put("isAlarm", log.getIsAlarm()); // 返回报警状态
        }
        return result;
    }

    // 3. 趋势图接口 (不变，略)
    @GetMapping("/stats/trend")
    public Map<String, Object> getTrendStats() {
        // ... 保持原有代码不变 ...
        // (为节省篇幅，此处省略，使用你之前发的代码即可)
        // 建议：如果你还没改动，记得把 TrafficLog 的 getLogTime() 格式化逻辑保留
        QueryWrapper<TrafficLog> wrapper = new QueryWrapper<>();
        wrapper.orderByDesc("log_time");
        wrapper.last("LIMIT 100");
        List<TrafficLog> logs = trafficMapper.selectList(wrapper);
        Collections.reverse(logs);
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("HH:mm:ss");

        List<TrafficLog> videoLogs = logs.stream().filter(l -> "VIDEO".equals(l.getSourceType())).collect(Collectors.toList());
        if (videoLogs.size() > 20) videoLogs = videoLogs.subList(videoLogs.size() - 20, videoLogs.size());

        List<TrafficLog> wifiLogs = logs.stream().filter(l -> "WIFI".equals(l.getSourceType())).collect(Collectors.toList());
        if (wifiLogs.size() > 20) wifiLogs = wifiLogs.subList(wifiLogs.size() - 20, wifiLogs.size());

        Map<String, Object> result = new HashMap<>();
        result.put("xData", videoLogs.stream().map(l -> l.getLogTime().format(formatter)).collect(Collectors.toList()));
        result.put("yDataVideo", videoLogs.stream().map(TrafficLog::getCountNum).collect(Collectors.toList()));
        result.put("yDataWifi", wifiLogs.stream().map(TrafficLog::getCountNum).collect(Collectors.toList()));
        return result;
    }

    // 4. 热力图接口 (增加 deviceId 过滤)
    @GetMapping("/stats/heatmap")
    public List<Map<String, Integer>> getHeatmapData(@RequestParam(required = false, defaultValue = "cam_01") String deviceId) {
        QueryWrapper<HeatmapData> wrapper = new QueryWrapper<>();
        wrapper.eq("device_id", deviceId); // 过滤设备
        wrapper.orderByDesc("log_time");
        wrapper.last("LIMIT 1");

        HeatmapData data = heatmapMapper.selectOne(wrapper);
        if (data != null && data.getCoordinateJson() != null) {
            try {
                return new ObjectMapper().readValue(data.getCoordinateJson(), List.class);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return new ArrayList<>();
    }
    // 5. 新增：历史热力图查询接口
    // 前端传参：?time=2023-10-25 14:30:00
    @GetMapping("/stats/heatmap/history")
    public List<Map<String, Integer>> getHistoryHeatmap(
            @RequestParam(required = false, defaultValue = "cam_01") String deviceId,
            @RequestParam String time) {

        // 1. 解析前端传来的时间字符串
        DateTimeFormatter df = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        LocalDateTime queryTime;
        try {
            queryTime = LocalDateTime.parse(time, df);
        } catch (Exception e) {
            // 如果时间格式不对，返回空
            return new ArrayList<>();
        }

        // 2. 构造查询：找指定时间前后5分钟内的数据，取最接近的一条
        QueryWrapper<HeatmapData> wrapper = new QueryWrapper<>();
        wrapper.eq("device_id", deviceId);
        // 只有 log_time <= 查询时间 的
        wrapper.le("log_time", queryTime);
        // 按时间倒序，取第一条（也就是离查询时间最近的过去数据）
        wrapper.orderByDesc("log_time");
        wrapper.last("LIMIT 1");

        HeatmapData data = heatmapMapper.selectOne(wrapper);

        if (data != null && data.getCoordinateJson() != null) {
            try {
                return new ObjectMapper().readValue(data.getCoordinateJson(), List.class);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return new ArrayList<>();
    }

    // 新增：历史趋势查询 (按时间段)
    // ... 引用保持不变 ...

    @GetMapping("/stats/trend/history")
    public Map<String, Object> getHistoryTrend(
            @RequestParam String startTime,
            @RequestParam String endTime
    ) {
        Map<String, Object> result = new HashMap<>();
        try {
            // 1. 打印日志调试，看看前端到底传了什么
            System.out.println("查询历史区间: " + startTime + " ~ " + endTime);

            // 2. 构造查询
            QueryWrapper<TrafficLog> wrapper = new QueryWrapper<>();
            // 确保数据库里的 log_time 是 datetime 类型
            wrapper.ge("log_time", startTime); // 大于等于
            wrapper.le("log_time", endTime);   // 小于等于
            wrapper.orderByAsc("log_time");

            List<TrafficLog> logs = trafficMapper.selectList(wrapper);

            // 如果没查到数据，打印提示
            if (logs.isEmpty()) {
                System.out.println("未查到该时间段的数据");
            }

            DateTimeFormatter timeFormatter = DateTimeFormatter.ofPattern("MM-dd HH:mm");

            List<TrafficLog> videoLogs = logs.stream().filter(l -> "VIDEO".equals(l.getSourceType())).collect(Collectors.toList());
            List<TrafficLog> wifiLogs = logs.stream().filter(l -> "WIFI".equals(l.getSourceType())).collect(Collectors.toList());

            // 3. 组装数据 (以 Video 为主轴，防止 WiFi 数据缺失导致轴对不上)
            List<String> xData = videoLogs.stream()
                    .map(l -> l.getLogTime().format(timeFormatter))
                    .collect(Collectors.toList());

            result.put("xData", xData);
            result.put("yDataVideo", videoLogs.stream().map(TrafficLog::getCountNum).collect(Collectors.toList()));
            // 注意：实际生产中 WiFi 和 Video 时间点可能不完全一致，这里简化处理，直接取列表
            result.put("yDataWifi", wifiLogs.stream().map(TrafficLog::getCountNum).collect(Collectors.toList()));

        } catch (Exception e) {
            e.printStackTrace();
        }
        return result;
    }
}