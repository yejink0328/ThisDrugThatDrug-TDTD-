package com.tdtd.backend.rules;

import static org.assertj.core.api.Assertions.assertThat;

import com.tdtd.backend.mapper.ContraindicationMapper;
import com.tdtd.backend.mapper.IngredientAliasMapper;
import com.tdtd.backend.mapper.IngredientMapper;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional   // 끝나면 롤백: 실제 데이터가 지워지거나 남지 않는다
class RuleLoadServiceTest {

    @Autowired RuleLoadService service;
    @Autowired IngredientMapper ingredients;
    @Autowired IngredientAliasMapper aliases;
    @Autowired ContraindicationMapper contras;

    private static Map<String, String> contra(String c1, String n1, String c2, String n2,
                                              String reason, String date) {
        Map<String, String> m = new HashMap<>();
        m.put("DEL_YN", "정상");
        m.put("MIX_TYPE", "단일");
        m.put("MIXTURE_MIX_TYPE", "단일");
        m.put("INGR_CODE", c1);
        m.put("INGR_KOR_NAME", n1);
        m.put("MIXTURE_INGR_CODE", c2);
        m.put("MIXTURE_INGR_KOR_NAME", n2);
        m.put("PROHBT_CONTENT", reason);
        m.put("NOTIFICATION_DATE", date);
        return m;
    }

    @Test
    void 규칙을_통째로_교체하고_같은_쌍은_합친다() {
        var r1 = contra("TEST_B", "가상B", "TEST_A", "가상A", "사유1", "20240101");
        r1.put("MIXTURE_ORI", "[M1]가상A표기");
        var r2 = contra("TEST_A", "가상A", "TEST_B", "가상B", "사유2", "");   // 반대 방향, 다른 사유
        Map<String, String> eff = new HashMap<>();
        eff.put("DEL_YN", "정상");
        eff.put("MIX_TYPE", "단일");
        eff.put("INGR_CODE", "TEST_A");
        eff.put("INGR_NAME", "가상A");
        eff.put("EFFECT_CODE", "가상효능군");
        eff.put("SERS_NAME", "가상계열");

        var report = service.apply(RuleTransformer.transform(List.of(r1, r2), List.of(eff)));

        assertThat(report.contraPairCount()).isEqualTo(1);                       // 두 줄 -> 한 쌍 (통째 교체)
        assertThat(contras.findByPair("TEST_A", "TEST_B").reason()).isEqualTo("사유1 / 사유2");
        assertThat(aliases.findCodeByName("가상A표기")).isEqualTo("TEST_A");
        assertThat(report.efficacyCount()).isEqualTo(1);
        assertThat(report.conflictNames()).isEmpty();
    }

    @Test
    void 다른_코드로_이미_있는_표기는_덮어쓰지_않고_보고한다() {
        ingredients.upsert("TEST_X", "가상X");
        aliases.upsert("충돌표기", "TEST_X", null);

        var r = contra("TEST_Y", "가상Y", "TEST_Z", "가상Z", "사유", "20240101");
        r.put("ORI", "[M5]충돌표기");                                              // 이번엔 TEST_Y 로 풀린다

        var report = service.apply(RuleTransformer.transform(List.of(r), List.of()));

        assertThat(report.conflictNames()).containsExactly("충돌표기");
        assertThat(aliases.findCodeByName("충돌표기")).isEqualTo("TEST_X");        // 원래 값 유지
    }
}