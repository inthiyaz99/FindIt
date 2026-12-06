package com.findit.findit.repository;

import com.findit.findit.entity.Item;
import com.findit.findit.entity.ItemCategory;
import com.findit.findit.entity.ItemStatus;
import com.findit.findit.entity.ItemType;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;

public final class ItemSpecifications {

    private ItemSpecifications() {}

    public static Specification<Item> filterItems(
            String query,
            ItemType type,
            ItemCategory category,
            String location,
            List<ItemStatus> allowedStatuses) {

        return (root, criteriaQuery, cb) -> {
            if (Long.class != criteriaQuery.getResultType() && long.class != criteriaQuery.getResultType()) {
                root.fetch("reporter", JoinType.INNER);
            }

            List<Predicate> predicates = new ArrayList<>();

            if (allowedStatuses != null && !allowedStatuses.isEmpty()) {
                predicates.add(root.get("status").in(allowedStatuses));
            }
            if (type != null) {
                predicates.add(cb.equal(root.get("type"), type));
            }
            if (category != null) {
                predicates.add(cb.equal(root.get("category"), category));
            }
            if (StringUtils.hasText(location)) {
                String pattern = "%" + location.trim().toLowerCase() + "%";
                predicates.add(cb.like(cb.lower(root.get("location")), pattern));
            }
            if (StringUtils.hasText(query)) {
                String pattern = "%" + query.trim().toLowerCase() + "%";
                Predicate titleMatch = cb.like(cb.lower(root.get("title")), pattern);
                Predicate descMatch = cb.like(cb.lower(root.get("description")), pattern);
                Predicate codeMatch = cb.like(cb.lower(root.get("publicCode")), pattern);
                predicates.add(cb.or(titleMatch, descMatch, codeMatch));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
