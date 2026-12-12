//! Pure chapter-number calculations shared by chapter services.
pub fn missing_chapters_count(numbers: &[f64]) -> i32 {
    let mut items: Vec<i32> = numbers
        .iter()
        .copied()
        .filter(|number| *number != -1.0)
        .map(|number| number as i32)
        .collect();
    items.sort_unstable();
    items.dedup();

    let mut missing = 0_i32;
    let mut previous = 0_i32;
    for current in items {
        if current > previous.saturating_add(1) {
            missing = missing.saturating_add(current - previous - 1);
        }
        previous = current;
    }
    missing
}

pub fn calculate_chapter_gap(higher: f64, lower: f64) -> i32 {
    if higher < 0.0 || lower < 0.0 {
        return 0;
    }
    (higher.floor() as i32)
        .saturating_sub(lower.floor() as i32)
        .saturating_sub(1)
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn missing_count_matches_domain_semantics() {
        assert_eq!(missing_chapters_count(&[]), 0);
        assert_eq!(missing_chapters_count(&[-1.0, -1.0]), 0);
        assert_eq!(missing_chapters_count(&[1.0, 1.0, 1.1, 1.5, 1.6, 1.99]), 0);
        assert_eq!(missing_chapters_count(&[-1.0, 1.0, 2.0, 2.2, 4.0, 6.0, 10.0, 10.0]), 5);
    }

    #[test]
    fn chapter_gap_matches_floor_based_domain_semantics() {
        assert_eq!(calculate_chapter_gap(10.0, 9.0), 0);
        assert_eq!(calculate_chapter_gap(10.0, 8.0), 1);
        assert_eq!(calculate_chapter_gap(10.0, 8.5), 1);
        assert_eq!(calculate_chapter_gap(10.0, 1.1), 8);
        assert_eq!(calculate_chapter_gap(-1.0, 10.0), 0);
    }
}
