package com.crowd.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.time.LocalDateTime;

@TableName("tb_traffic_log")
public class TrafficLog {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String deviceId;
    private Integer countNum;
    private String sourceType; // "VIDEO" or "WIFI"
    private LocalDateTime logTime;
    private Double confidence;
    private Integer fusedCount; // 融合后的流量

    public Integer getFusedCount() {
        return fusedCount;
    }

    public void setFusedCount(Integer fusedCount) {
        this.fusedCount = fusedCount;
    }

    public Double getConfidence() {
        return confidence;
    }

    public void setConfidence(Double confidence) {
        this.confidence = confidence;
    }

    // 在 TrafficLog.java 中添加
    private Integer isAlarm;
    // 生成 Getter/Setter
    public Integer getIsAlarm() { return isAlarm; }
    public void setIsAlarm(Integer isAlarm) { this.isAlarm = isAlarm; }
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

    public Integer getCountNum() {
        return countNum;
    }

    public void setCountNum(Integer countNum) {
        this.countNum = countNum;
    }

    public String getSourceType() {
        return sourceType;
    }

    public void setSourceType(String sourceType) {
        this.sourceType = sourceType;
    }

    public LocalDateTime getLogTime() {
        return logTime;
    }

    public void setLogTime(LocalDateTime logTime) {
        this.logTime = logTime;
    }
}