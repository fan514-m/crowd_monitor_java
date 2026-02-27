package com.crowd.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.crowd.entity.AiChatLog;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface AiChatMapper extends BaseMapper<AiChatLog> {}