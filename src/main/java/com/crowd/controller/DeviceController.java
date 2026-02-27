package com.crowd.controller;

import com.crowd.entity.Device;
import com.crowd.mapper.DeviceMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/v1")
@CrossOrigin // 允许跨域
public class DeviceController {

    @Autowired
    private DeviceMapper deviceMapper;

    // 查：获取列表并计算实时状态
    @GetMapping("/devices")
    public List<Device> getDeviceList() {
        List<Device> devices = deviceMapper.selectList(null);
        LocalDateTime now = LocalDateTime.now();
        for (Device d : devices) {
            // 优先判断：如果被“强制下线”，则一律视为离线
            if (d.getStatus() != null && d.getStatus() == 0) {
                d.setLiveStatus(0);
                continue;
            }

            // 否则按心跳时间判断：如果 lastActive 距离现在 < 60秒，视为在线
            if (d.getLastActive() != null && Duration.between(d.getLastActive(), now).getSeconds() < 60) {
                d.setLiveStatus(1);
            } else {
                d.setLiveStatus(0);
            }
        }
        return devices;
    }

    // 增：添加设备
    @PostMapping("/device/add")
    public String addDevice(@RequestBody Device device) {
        // 新增设备默认给一个过期时间，确认为离线状态
        device.setLastActive(LocalDateTime.now().minusDays(1));
        device.setStatus(0);
        deviceMapper.insert(device);
        return "SUCCESS";
    }

    // 改：更新设备信息
    @PostMapping("/device/update")
    public String updateDevice(@RequestBody Device device) {
        deviceMapper.updateById(device);
        return "SUCCESS";
    }

    // 删：删除设备
    @DeleteMapping("/device/{id}")
    public String deleteDevice(@PathVariable Integer id) {
        deviceMapper.deleteById(id);
        return "SUCCESS";
    }

    // 🟢 新增：强制下线接口
    // 对应前端 API: /v1/device/{id}/offline
    @PostMapping("/device/{id}/offline")
    public String setDeviceOffline(@PathVariable Integer id) {
        Device device = deviceMapper.selectById(id);
        if (device != null) {
            // 1. 数据库状态设为 0 (离线)
            device.setStatus(0);

            // 2. 关键：将最后活跃时间设为 2 分钟前
            // 这样 getDeviceList 计算 (now - lastActive) 就会大于 60秒
            // 从而在前端列表里立即显示为“灰色/离线”
            device.setLastActive(LocalDateTime.now().minusMinutes(2));

            deviceMapper.updateById(device);
            return "SUCCESS";
        }
        return "DEVICE_NOT_FOUND";
    }
}