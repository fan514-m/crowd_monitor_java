package com.crowd.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.crowd.entity.TrafficLog;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface TrafficMapper extends BaseMapper<TrafficLog> {}