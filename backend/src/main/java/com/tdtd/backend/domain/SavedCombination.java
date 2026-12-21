package com.tdtd.backend.domain;

import java.time.LocalDateTime;

public class SavedCombination {

    private Long id;
    private Long memberId;
    private String name;
    private LocalDateTime savedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getMemberId() { return memberId; }
    public void setMemberId(Long memberId) { this.memberId = memberId; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public LocalDateTime getSavedAt() { return savedAt; }
    public void setSavedAt(LocalDateTime savedAt) {
        this.savedAt = savedAt;
    }
}