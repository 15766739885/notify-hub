package com.junzhen.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.junzhen.entity.NotifyAttempt;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
* @author admin
* @description 针对表【notify_attempt(投递尝试记录)】的数据库操作Mapper
* @createDate 2026-12-15 21:35:54
* @Entity com.junzhen.entity.NotifyAttempt
*/
public interface NotifyAttemptMapper extends BaseMapper<NotifyAttempt> {


    @Select("""
                SELECT COALESCE(MAX(attempt_no), 0)
                FROM notify_attempt
                WHERE message_pk = #{messagePk}
            """)
    int selectMaxAttemptNo(@Param("messagePk") Long messagePk);
}




