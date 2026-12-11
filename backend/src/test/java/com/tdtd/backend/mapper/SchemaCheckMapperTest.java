package com.tdtd.backend.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class SchemaCheckMapperTest {

    @Autowired
    SchemaCheckMapper mapper;

    @Test
    void v3_스키마의_테이블_6개가_보인다() {
        assertThat(mapper.countTables()).isEqualTo(6);
    }
}