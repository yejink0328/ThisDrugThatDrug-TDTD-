package com.tdtd.backend.drug;

import com.tdtd.backend.common.BadRequestException;
import com.tdtd.backend.domain.Drug;
import com.tdtd.backend.domain.DrugIngredient;
import com.tdtd.backend.mapper.DrugIngredientMapper;
import com.tdtd.backend.mapper.DrugMapper;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** DB에 적재된 약의 검색과 조회. 외부 API는 부르지 않는다. */
@Service
@Transactional(readOnly = true)
public class DrugCatalogService {

    public record DrugView(String id, String name, List<String> ingredients) {}

    private static final int MAX_KEYWORD = 50;

    private final DrugMapper drugs;
    private final DrugIngredientMapper drugIngredients;

    public DrugCatalogService(DrugMapper drugs, DrugIngredientMapper drugIngredients) {
        this.drugs = drugs;
        this.drugIngredients = drugIngredients;
    }

    public List<DrugView> search(String keyword, int limit) {
        String k = keyword == null ? "" : keyword.trim();
        if (k.isEmpty()) {
            return List.of();
        }
        if (k.length() > MAX_KEYWORD) {
            throw new BadRequestException("검색어가 너무 길어요.");
        }
        return view(drugs.search(k, limit));
    }

    public List<DrugView> findByIds(List<String> ids) {
        if (ids.isEmpty()) {
            return List.of();
        }
        Map<String, Drug> byId = drugs.findByItemSeqs(ids).stream()
            .collect(Collectors.toMap(Drug::itemSeq, Function.identity()));
        return view(ids.stream().map(byId::get).filter(Objects::nonNull).toList());
    }

    private List<DrugView> view(List<Drug> list) {
        if (list.isEmpty()) {
            return List.of();
        }
        Map<String, List<String>> ingredients = drugIngredients
            .findByItemSeqs(list.stream().map(Drug::itemSeq).toList()).stream()
            .collect(Collectors.groupingBy(DrugIngredient::itemSeq, LinkedHashMap::new,
                     Collectors.mapping(DrugIngredient::ingredientName, Collectors.toList())));
        return list.stream()
            .map(d -> new DrugView(d.itemSeq(), d.itemName(), ingredients.getOrDefault(d.itemSeq(), List.of())))
            .toList();
    }
}