package com.crowd.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.crowd.entity.HeatmapData;
import com.crowd.entity.TrafficLog;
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
@CrossOrigin(origins = "*")
public class TrafficController {

    @Autowired
    private TrafficMapper trafficMapper;
    @Autowired private HeatmapMapper heatmapMapper;
    // 1. 接收数据 (升级版：同时接收 count 和 coordinates)
    @PostMapping("/data/upload")
    public String uploadData(@RequestBody Map<String, Object> payload) {
        try {
            // A. 存人数 (保持不变)
            int count = Integer.parseInt(payload.get("count").toString());
            String source = payload.get("source").toString();
            TrafficLog log = new TrafficLog();
            log.setDeviceId("cam_01");
            log.setCountNum(count);
            log.setSourceType(source);
            log.setLogTime(LocalDateTime.now());
            trafficMapper.insert(log);

            // B. 存坐标 (新增逻辑)
            // Python 会发来一个 coordinates 列表，我们把它转成 JSON 字符串存库
            if (payload.containsKey("coordinates")) {
                Object coords = payload.get("coordinates");
                HeatmapData heatmap = new HeatmapData();
                // 简单粗暴：直接把 List 转成 String 存进去
                heatmap.setCoordinateJson(new ObjectMapper().writeValueAsString(coords));
                heatmap.setLogTime(LocalDateTime.now());
                heatmapMapper.insert(heatmap);
            }

            return "SUCCESS";
        } catch (Exception e) {
            e.printStackTrace();
            return "ERROR";
        }
    }

    // 2. 查询实时数据：从数据库查最新的一条 (修改了这里！)
    @GetMapping("/stats/realtime")
    public Map<String, Object> getRealtimeStats() {
        // 构造查询：按时间倒序排序，取第1条
        QueryWrapper<TrafficLog> wrapper = new QueryWrapper<>();
        wrapper.orderByDesc("log_time"); // 按时间倒序
        wrapper.last("LIMIT 1");         // 只取一条

        TrafficLog log = trafficMapper.selectOne(wrapper);

        // 构造返回给前端的 JSON
        Map<String, Object> result = new HashMap<>();
        if (log != null) {
            // 前端 JS 写的是 data.count，所以这里 key 必须叫 "count"
            result.put("count", log.getCountNum());
            result.put("timestamp", log.getLogTime());
        } else {
            result.put("count", 0); // 数据库没数据时显示 0
        }
        return result;
    }

    // 3. 趋势图接口：分别获取 视频 和 WiFi 的最近趋势
    @GetMapping("/stats/trend")
    public Map<String, Object> getTrendStats() {
        // 1. 取出最近的 100 条记录 (混合了 Video 和 WiFi)
        QueryWrapper<TrafficLog> wrapper = new QueryWrapper<>();
        wrapper.orderByDesc("log_time");
        wrapper.last("LIMIT 100");
        List<TrafficLog> logs = trafficMapper.selectList(wrapper);
        Collections.reverse(logs); // 变成 正序 (旧 -> 新)

        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("HH:mm:ss");

        // 2. 筛选出 VIDEO 数据 (取最近 20 点)
        List<TrafficLog> videoLogs = logs.stream()
                .filter(l -> "VIDEO".equals(l.getSourceType()))
                .collect(Collectors.toList());
        // 截取最后 20 条，防止数据过多
        if (videoLogs.size() > 20) videoLogs = videoLogs.subList(videoLogs.size() - 20, videoLogs.size());

        // 3. 筛选出 WIFI 数据 (取最近 20 点)
        List<TrafficLog> wifiLogs = logs.stream()
                .filter(l -> "WIFI".equals(l.getSourceType()))
                .collect(Collectors.toList());
        if (wifiLogs.size() > 20) wifiLogs = wifiLogs.subList(wifiLogs.size() - 20, wifiLogs.size());

        // 4. 组装数据
        Map<String, Object> result = new HashMap<>();

        // x轴使用视频的时间
        result.put("xData", videoLogs.stream().map(l -> l.getLogTime().format(formatter)).collect(Collectors.toList()));

        // y轴数据 1: 视频
        result.put("yDataVideo", videoLogs.stream().map(TrafficLog::getCountNum).collect(Collectors.toList()));

        // y轴数据 2: WiFi
        result.put("yDataWifi", wifiLogs.stream().map(TrafficLog::getCountNum).collect(Collectors.toList()));

        return result;
    }

    // 4. 热力图接口：获取最新的一组坐标
    @GetMapping("/stats/heatmap")
    public List<Map<String, Integer>> getHeatmapData() {
        // 查最新的一条
        QueryWrapper<HeatmapData> wrapper = new QueryWrapper<>();
        wrapper.orderByDesc("log_time");
        wrapper.last("LIMIT 1");
        HeatmapData data = heatmapMapper.selectOne(wrapper);

        if (data != null && data.getCoordinateJson() != null) {
            try {
                // 把 String 转回 List 返回给前端
                return new ObjectMapper().readValue(data.getCoordinateJson(), List.class);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return new ArrayList<>(); // 没数据返回空列表
    }
}