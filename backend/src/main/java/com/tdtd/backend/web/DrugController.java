package com.tdtd.backend.web;

import com.tdtd.backend.common.BadRequestException;
import com.tdtd.backend.drug.DrugCatalogService;
import com.tdtd.backend.drug.DrugCatalogService.DrugView;
import java.util.Arrays;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/drugs")
public class DrugController {

    private static final int SEARCH_LIMIT = 8;
    private static final int MAX_IDS = 30;

    private final DrugCatalogService catalog;

    public DrugController(DrugCatalogService catalog) {
        this.catalog = catalog;
    }

    /** 약 이름 검색. 이름이 검색어로 시작하는 약이 먼저 나온다. */
    @GetMapping("/search")
    public List<DrugView> search(@RequestParam(defaultValue = "") String keyword) {
        return catalog.search(keyword, SEARCH_LIMIT);
    }

    /** 품목코드 목록으로 조회. 요청한 순서를 지키고, DB에 없는 코드는 빠진다. */
    @GetMapping
    public List<DrugView> byIds(@RequestParam String ids) {
        List<String> list = Arrays.stream(ids.split(",")).map(String::trim)
            .filter(s -> !s.isEmpty()).distinct().toList();
        if (list.size() > MAX_IDS || list.stream().anyMatch(id -> !id.matches("\\d{1,20}"))) {
            throw new BadRequestException("품목코드 형식이 올바르지 않아요.");
        }
        return catalog.findByIds(list);
    }
}