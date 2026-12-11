package com.tdtd.backend.drug;

import com.tdtd.backend.client.DurProductClient;
import com.tdtd.backend.mapper.DrugIngredientMapper;
import com.tdtd.backend.mapper.DrugMapper;
import com.tdtd.backend.mapper.IngredientAliasMapper;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/** 품목코드 하나로 약과 성분을 DB에 추가한다. 규칙(병용금기 등)은 건드리지 않는다. */
@Service
public class DrugLoadService {

    private static final Logger log = LoggerFactory.getLogger(DrugLoadService.class);

    public enum Status { ADDED, REFRESHED, NOT_FOUND, INACTIVE }

    /** code 가 null 이면 표기 사전에서 못 찾은 성분(UNMAPPED). */
    public record IngredientResult(String name, String code) {
        public boolean mapped() {
            return code != null;
        }
    }

    public record AddResult(Status status, String itemSeq, String itemName, List<IngredientResult> ingredients) {}

    private final DurProductClient client;
    private final DrugMapper drugs;
    private final DrugIngredientMapper drugIngredients;
    private final IngredientAliasMapper aliases;
    private final TransactionTemplate tx;

    public DrugLoadService(DurProductClient client,
                           DrugMapper drugs,
                           DrugIngredientMapper drugIngredients,
                           IngredientAliasMapper aliases,
                           PlatformTransactionManager txManager) {
        this.client = client;
        this.drugs = drugs;
        this.drugIngredients = drugIngredients;
        this.aliases = aliases;
        this.tx = new TransactionTemplate(txManager);
    }

    /** 품목코드로 API에서 제품을 받아 DB에 추가한다. (네트워크 구간에서는 DB 트랜잭션을 열지 않는다.) */
    public AddResult add(String itemSeq) {
        String seq = itemSeq == null ? "" : itemSeq.trim();
        if (!seq.matches("\\d{1,20}")) {
            throw new IllegalArgumentException("품목코드는 숫자여야 합니다.");
        }
        var rows = client.findBySeq(seq);
        if (rows.isEmpty()) {
            return new AddResult(Status.NOT_FOUND, seq, null, List.of());
        }
        var info = ProductParser.parse(rows.get(0));
        if (!info.active()) {
            return new AddResult(Status.INACTIVE, seq, info.itemName(), List.of());
        }
        return apply(info);
    }

    /** 해석된 제품을 한 트랜잭션으로 저장한다. 중간에 실패하면 전부 되돌린다. */
    public AddResult apply(ProductParser.ProductInfo info) {
        return tx.execute(status -> doApply(info));
    }

    private AddResult doApply(ProductParser.ProductInfo info) {
        boolean existed = drugs.findByItemSeq(info.itemSeq()) != null;

        drugs.upsert(info.itemSeq(), info.itemName());              // 약이 먼저 (성분이 약을 참조한다)
        drugIngredients.deleteByItemSeq(info.itemSeq());            // 다시 추가하면 성분을 교체한다

        List<IngredientResult> results = new ArrayList<>();
        for (String name : info.ingredientNames()) {
            String code = aliases.findCodeByName(name);             // 없으면 null -> UNMAPPED
            drugIngredients.insert(info.itemSeq(), name, code);
            results.add(new IngredientResult(name, code));
        }
        if (results.isEmpty()) {
            log.warn("성분 정보가 없는 약입니다: {} {}", info.itemSeq(), info.itemName());
        }
        return new AddResult(existed ? Status.REFRESHED : Status.ADDED,
                             info.itemSeq(), info.itemName(), results);
    }
}