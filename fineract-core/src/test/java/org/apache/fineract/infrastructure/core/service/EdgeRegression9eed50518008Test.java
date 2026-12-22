package org.apache.fineract.infrastructure.core.service;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class EdgeRegression9eed50518008Test {

    @Test
    void negativeOffsetShouldNotBeTreatedAsPresentForPagination() {
        SearchParameters searchParameters = SearchParameters.builder().offset(-5).limit(5).build();

        assertFalse(searchParameters.hasOffset(), "Negative offset should be rejected instead of treated as a valid offset");
        assertTrue(searchParameters.hasLimit(), "Positive limit should still be treated as present");
        assertTrue(searchParameters.getLimit() == 5, "Positive limit should behave as before");
    }

    @Test
    void zeroPositiveAndMissingOffsetsShouldBehaveAsBefore() {
        SearchParameters zeroOffset = SearchParameters.builder().offset(0).limit(5).build();
        SearchParameters positiveOffset = SearchParameters.builder().offset(5).limit(5).build();
        SearchParameters missingOffset = SearchParameters.builder().limit(5).build();

        assertTrue(zeroOffset.hasOffset(), "Zero offset should continue to be accepted");
        assertTrue(positiveOffset.hasOffset(), "Positive offset should continue to be accepted");
        assertFalse(missingOffset.hasOffset(), "Missing offset should continue to behave as before");
        assertNull(missingOffset.getOffset(), "Missing offset should remain unset");
    }
}
