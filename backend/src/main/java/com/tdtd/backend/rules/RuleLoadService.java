package com.tdtd.backend.rules;

import com.tdtd.backend.client.DurIngredientClient;
import com.tdtd.backend.mapper.ContraindicationMapper;
import com.tdtd.backend.mapper.EfficacyGroupMapper;
import com.tdtd.backend.mapper.IngredientAliasMapper;
import com.tdtd.backend.mapper.IngredientMapper;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/** 성분정보 API의 규칙(병용금기, 효능군중복)을 DB에 통째로 새로 채운다. */
@Service
public class RuleLoadService {

    private static final Logger log = LoggerFactory.getLogger(RuleLoadService.class);

    // 정상 데이터는 병용금기 약 1,000행대, 효능군 300행대다. 이보다 훨씬 적으면 응답 이상으로 보고 중단한다.
    static final int MIN_CONTRA_ROWS = 500;
    static final int MIN_EFFICACY_ROWS = 100;

    /** 적재 후 DB의 실제 개수와 점검할 목록. */
    public record LoadReport(int ingredientCount,
                             int aliasCount,
                             int contraPairCount,
                             int efficacyCount,
                             List<String> ambiguousNames,    // 여러 코드로 풀려 사전에서 뺀 이름
                             List<String> conflictNames) {}  // DB에 이미 다른 코드로 있어 건너뛴 이름

    private final DurIngredientClient client;
    private final IngredientMapper ingredients;
    private final IngredientAliasMapper aliases;
    private final ContraindicationMapper contras;
    private final EfficacyGroupMapper efficacies;
    private final TransactionTemplate tx;

    public RuleLoadService(DurIngredientClient client,
                           IngredientMapper ingredients,
                           IngredientAliasMapper aliases,
                           ContraindicationMapper contras,
                           EfficacyGroupMapper efficacies,
                           PlatformTransactionManager txManager) {
        this.client = client;
        this.ingredients = ingredients;
        this.aliases = aliases;
        this.contras = contras;
        this.efficacies = efficacies;
        this.tx = new TransactionTemplate(txManager);
    }

    /** API에서 전체를 받아 DB를 새로 채운다. (네트워크 구간에서는 DB 트랜잭션을 열지 않는다.) */
    public LoadReport refresh() throws InterruptedException {
        var contraRows = client.fetchAll(DurIngredientClient.CONTRA_OP);
        var efficacyRows = client.fetchAll(DurIngredientClient.EFFICACY_OP);
        log.info("규칙 응답 수신: 병용금기 {}행, 효능군중복 {}행", contraRows.size(), efficacyRows.size());

        var result = RuleTransformer.transform(contraRows, efficacyRows);
        if (result.contras().size() < MIN_CONTRA_ROWS || result.efficacies().size() < MIN_EFFICACY_ROWS) {
            throw new IllegalStateException("변환 결과가 너무 적어 적재를 중단합니다. 병용금기 "
                + result.contras().size() + "행, 효능군 " + result.efficacies().size() + "행");
        }
        return apply(result);
    }

    /** 변환된 규칙을 한 트랜잭션으로 적재한다. 중간에 실패하면 전부 되돌린다. */
    public LoadReport apply(RuleTransformer.Result r) {
        return tx.execute(status -> doApply(r));
    }

    private LoadReport doApply(RuleTransformer.Result r) {
        // 1) 규칙은 통째로 교체: 참조하는 쪽(자식)부터 지운다
        contras.deleteAll();
        efficacies.deleteAll();

        // 2) 성분은 지우지 않고 추가만 (약이 참조하고 있을 수 있다)
        r.ingredients().forEach(ingredients::upsert);

        // 3) 표기 사전: 다른 코드로 이미 있는 이름은 건너뛴다
        List<String> conflicts = new ArrayList<>();
        for (var a : r.aliases()) {
            if (!aliases.findConflictCodes(a.aliasName(), a.code()).isEmpty()) {
                conflicts.add(a.aliasName());
                continue;
            }
            aliases.upsert(a.aliasName(), a.code(), a.materialCode());
        }

        // 4) 규칙 넣기 (방향 정렬과 사유 합치기는 SQL이 한다)
        for (var c : r.contras()) {
            contras.upsert(c.a(), c.b(), c.reason(), c.noticeDate());
        }
        for (var e : r.efficacies()) {
            efficacies.upsert(e.code(), e.groupName(), e.seriesName());
        }

        var report = new LoadReport(ingredients.count(), aliases.count(), contras.count(),
                                    efficacies.count(), r.ambiguousNames(), conflicts);
        log.info("규칙 적재 완료: 성분 {}, 표기 {}, 병용금기 쌍 {}, 효능군 {}, 모호한 이름 {}, 충돌 {}",
                 report.ingredientCount(), report.aliasCount(), report.contraPairCount(),
                 report.efficacyCount(), report.ambiguousNames().size(), conflicts.size());
        return report;
    }
}