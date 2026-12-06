package com.epam.homework.sports.sport;

import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;

@Table("sport")
public record Sport(@Id Integer id, String name) {

    public static Sport ofName(String name) {
        return new Sport(null, name);
    }
}
