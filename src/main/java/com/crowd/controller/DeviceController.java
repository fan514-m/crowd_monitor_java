package com.crowd.controller;

import com.crowd.entity.Device;
import com.crowd.mapper.DeviceMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.List;

@RestController
@RequestMapping("/api/v1")
@CrossOrigin(origins = "*")
public class DeviceController {

    @Autowired
    private DeviceMapper deviceMapper;

    @GetMapping("/devices")
    public List<Device> getDeviceList() {
        // 直接返回所有设备
        return deviceMapper.selectList(null);
    }
}