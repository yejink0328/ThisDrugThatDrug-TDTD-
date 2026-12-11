package com.tdtd.backend.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface SchemaCheckMapper {

    // 현재 DB(dur_service)에 있는 테이블 수. v3 스키마면 6개.
    @Select("SELECT COUNT(*) FROM information_schema.tables WHERE table_schema = DATABASE()")
    int countTables();
}