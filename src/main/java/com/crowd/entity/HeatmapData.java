package com.crowd.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;

@TableName("tb_heatmap_data")
public class HeatmapData {
    @TableId(type = IdType.AUTO)
    private Long id;

    private String deviceId; // 新增：关联设备
    private String coordinateJson;
    private LocalDateTime logTime;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getDeviceId() {
        return deviceId;
    }

    public void setDeviceId(String deviceId) {
        this.deviceId = deviceId;
    }

    public String getCoordinateJson() {
        return coordinateJson;
    }

    public void setCoordinateJson(String coordinateJson) {
        this.coordinateJson = coordinateJson;
    }

    public LocalDateTime getLogTime() {
        return logTime;
    }

    public void setLogTime(LocalDateTime logTime) {
        this.logTime = logTime;
    }
}