package com.tdtd.backend.mapper;

import com.tdtd.backend.domain.EfficacyGroup;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface EfficacyGroupMapper {
    int deleteAll();

    int upsert(@Param("code") String code,
               @Param("groupName") String groupName,
               @Param("seriesName") String seriesName);

    List<EfficacyGroup> findByIngredient(@Param("code") String code);

    int count();
}