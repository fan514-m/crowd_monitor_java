package com.crowd.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableField; // 引入 TableField
import java.time.LocalDateTime;

@TableName("tb_device")
public class Device {
    @TableId(type = IdType.AUTO)
    private Integer id;

    // 新增字段：设备唯一编码 (对应 Python 端的 deviceId)
    private String deviceCode;

    private String deviceName;
    private String deviceType;
    private String ipAddress;
    private String location;

    // 状态: 1在线 0离线 (数据库存的值)
    private Integer status;

    private LocalDateTime lastActive;

    // 非数据库字段，用于前端展示实时计算的状态
    @TableField(exist = false)
    private Integer liveStatus;

    // 在 Device.java 中添加
    private Integer alarmThreshold;
    // 生成 Getter/Setter
    public Integer getAlarmThreshold() { return alarmThreshold; }
    public void setAlarmThreshold(Integer alarmThreshold) { this.alarmThreshold = alarmThreshold; }

    public Integer getLiveStatus() {
        return liveStatus;
    }

    public void setLiveStatus(Integer liveStatus) {
        this.liveStatus = liveStatus;
    }

    public LocalDateTime getLastActive() {
        return lastActive;
    }

    public void setLastActive(LocalDateTime lastActive) {
        this.lastActive = lastActive;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public String getIpAddress() {
        return ipAddress;
    }

    public void setIpAddress(String ipAddress) {
        this.ipAddress = ipAddress;
    }

    public String getDeviceType() {
        return deviceType;
    }

    public void setDeviceType(String deviceType) {
        this.deviceType = deviceType;
    }

    public String getDeviceName() {
        return deviceName;
    }

    public void setDeviceName(String deviceName) {
        this.deviceName = deviceName;
    }

    public String getDeviceCode() {
        return deviceCode;
    }

    public void setDeviceCode(String deviceCode) {
        this.deviceCode = deviceCode;
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }
}