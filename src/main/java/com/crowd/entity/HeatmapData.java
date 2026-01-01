package com.crowd.entity;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;

@TableName("tb_heatmap_data")
public class HeatmapData {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String coordinateJson; // 存 JSON 字符串
    private LocalDateTime logTime;

    // Getter & Setter (必须有!)
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getCoordinateJson() { return coordinateJson; }
    public void setCoordinateJson(String coordinateJson) { this.coordinateJson = coordinateJson; }
    public LocalDateTime getLogTime() { return logTime; }
    public void setLogTime(LocalDateTime logTime) { this.logTime = logTime; }
}