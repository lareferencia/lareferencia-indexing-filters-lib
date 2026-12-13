package org.lareferencia.core.entity.indexing.filters;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.lareferencia.core.entity.domain.EntityRelationException;
import org.lareferencia.core.entity.domain.FieldOccurrence;
import org.lareferencia.core.entity.domain.SimpleFieldOccurrence;
import org.lareferencia.core.util.date.DateHelper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.*;


@Component
public class OldestDateFieldOccurrenceFilter implements IFieldOccurrenceFilter {

    public static final String OLDEST_DATE = "oldest-date";
    
    @Autowired
    private DateHelper dateHelper;

    private static Logger logger = LogManager.getLogger(OldestDateFieldOccurrenceFilter.class);

    public String getName() { return OLDEST_DATE; }

    public Collection<FieldOccurrence> filter(Collection<FieldOccurrence> occurrences, Map<String,String> params) {

        int limit = Integer.parseInt(params.getOrDefault("filter-limit", "0"));
        String format = params.getOrDefault("filter-date-format", "yyyy-MM-dd");
        boolean preferredOnly = Boolean.parseBoolean(params.get("preferred"))
                && occurrences.stream().anyMatch(occ -> Boolean.TRUE.equals(occ.getPreferred()));
        List<FieldOccurrence> oldest = new ArrayList<>();
        LocalDateTime minimum = null;
        for (FieldOccurrence occurrence : occurrences) {
            if (preferredOnly && !Boolean.TRUE.equals(occurrence.getPreferred())) continue;
            LocalDateTime date = getLocalDateTime(occurrence);
            if (date == null) continue;
            if (minimum == null || date.isBefore(minimum)) {
                minimum = date;
                oldest.clear();
            }
            // Keep ties in input order and apply the limit only among the earliest dates.
            if (date.equals(minimum) && (limit <= 0 || oldest.size() < limit)) oldest.add(occurrence);
        }

        List<FieldOccurrence> result = new ArrayList<>();
        for (FieldOccurrence occurrence : oldest) {
            try {
                result.add(new SimpleFieldOccurrence(occurrence.getFieldType())
                        .addValue(DateHelper.getDateTimeFormattedString(minimum, format)));
            } catch (EntityRelationException e) {
                logger.error("Could not format oldest date", e);
            }
        }
        return result;
    }

    private LocalDateTime getLocalDateTime(FieldOccurrence a) {

        String value = "NULL";

        try {
            value = a.getValue();
            return dateHelper.parseDate(value);
        } catch (Exception e) {
            logger.debug("Error parsing date " + value + " in filtering occurrences  " + this.getName(), e);
            return null;
        }

    }
}
