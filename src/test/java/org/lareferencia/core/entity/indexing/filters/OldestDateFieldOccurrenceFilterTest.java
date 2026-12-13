package org.lareferencia.core.entity.indexing.filters;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.lareferencia.core.entity.domain.SimpleFieldOccurrence;
import org.lareferencia.core.util.date.DateHelper;
import org.springframework.test.util.ReflectionTestUtils;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class OldestDateFieldOccurrenceFilterTest {
    @Test
    void ignoresUnparseableDatesAndKeepsTheEarliestValidTies() throws Exception {
        var filter = new OldestDateFieldOccurrenceFilter();
        var dates = mock(DateHelper.class);
        ReflectionTestUtils.setField(filter, "dateHelper", dates);
        when(dates.parseDate("bad")).thenThrow(new IllegalArgumentException("Invalid date"));
        when(dates.parseDate("old")).thenReturn(LocalDateTime.of(1999, 1, 1, 0, 0));
        when(dates.parseDate("new")).thenReturn(LocalDateTime.of(2020, 1, 1, 0, 0));
        var type = mock(org.lareferencia.core.entity.domain.FieldType.class);
        var invalid = new SimpleFieldOccurrence(type).addValue("bad");
        var old = new SimpleFieldOccurrence(type).addValue("old");
        var recent = new SimpleFieldOccurrence(type).addValue("new");
        assertTrue(filter.filter(List.of(invalid, invalid), Map.of()).isEmpty());
        var result = filter.filter(List.of(recent, old, invalid, old), Map.of());
        assertEquals(2, result.size());
        for (var occurrence : result) assertEquals("1999-01-01", occurrence.getValue());
        verify(dates, times(2)).parseDate("old");
    }
}
