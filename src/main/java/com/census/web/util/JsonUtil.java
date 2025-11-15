package com.census.web.util;

import com.census.model.DictItem;
import com.census.model.Population;

import java.lang.reflect.Array;
import java.util.Collection;
import java.util.Map;
import java.util.Objects;

public final class JsonUtil {
    private JsonUtil() {}

    public static String toJson(Object value) {
        StringBuilder sb = new StringBuilder();
        append(sb, value);
        return sb.toString();
    }

    @SuppressWarnings("unchecked")
    private static void append(StringBuilder sb, Object value) {
        if (value == null) {
            sb.append("null");
        } else if (value instanceof String) {
            appendString(sb, (String) value);
        } else if (value instanceof Number || value instanceof Boolean) {
            sb.append(value.toString());
        } else if (value instanceof Map) {
            appendMap(sb, (Map<String, Object>) value);
        } else if (value instanceof Collection) {
            appendCollection(sb, (Collection<?>) value);
        } else if (value.getClass().isArray()) {
            appendArray(sb, value);
        } else if (value instanceof Population) {
            appendPopulation(sb, (Population) value);
        } else if (value instanceof DictItem) {
            appendDictItem(sb, (DictItem) value);
        } else {
            appendString(sb, Objects.toString(value));
        }
    }

    private static void appendMap(StringBuilder sb, Map<String, Object> map) {
        sb.append('{');
        boolean first = true;
        for (Map.Entry<String, Object> entry : map.entrySet()) {
            if (!first) {
                sb.append(',');
            }
            appendString(sb, entry.getKey());
            sb.append(':');
            append(sb, entry.getValue());
            first = false;
        }
        sb.append('}');
    }

    private static void appendCollection(StringBuilder sb, Collection<?> values) {
        sb.append('[');
        boolean first = true;
        for (Object value : values) {
            if (!first) {
                sb.append(',');
            }
            append(sb, value);
            first = false;
        }
        sb.append(']');
    }

    private static void appendArray(StringBuilder sb, Object array) {
        sb.append('[');
        int length = Array.getLength(array);
        for (int i = 0; i < length; i++) {
            if (i > 0) {
                sb.append(',');
            }
            append(sb, Array.get(array, i));
        }
        sb.append(']');
    }

    private static void appendPopulation(StringBuilder sb, Population p) {
        sb.append('{');
        boolean first = true;
        first = appendField(sb, "id", p.getId(), first);
        first = appendField(sb, "idCard", p.getIdCard(), first);
        first = appendField(sb, "name", p.getName(), first);
        first = appendField(sb, "gender", p.getGender(), first);
        first = appendField(sb, "age", p.getAge(), first);
        first = appendField(sb, "ethnicityName", p.getEthnicityName(), first);
        first = appendField(sb, "educationLevel", p.getEducationLevel(), first);
        first = appendField(sb, "householdProvinceName", p.getHouseholdProvinceName(), first);
        first = appendField(sb, "collectorId", p.getCollectorId(), first);
        first = appendField(sb, "dataSource", p.getDataSource(), first);
        sb.append('}');
    }

    private static void appendDictItem(StringBuilder sb, DictItem item) {
        sb.append('{');
        boolean first = true;
        first = appendField(sb, "id", item.getId(), first);
        first = appendField(sb, "name", item.getName(), first);
        sb.append('}');
    }

    private static boolean appendField(StringBuilder sb, String key, Object value, boolean first) {
        if (!first) {
            sb.append(',');
        }
        appendString(sb, key);
        sb.append(':');
        append(sb, value);
        return false;
    }

    private static void appendString(StringBuilder sb, String value) {
        if (value == null) {
            sb.append("null");
            return;
        }
        sb.append('"');
        for (int i = 0; i < value.length(); i++) {
            char ch = value.charAt(i);
            switch (ch) {
                case '"':
                case '\\':
                    sb.append('\\').append(ch);
                    break;
                case '\n':
                    sb.append("\\n");
                    break;
                case '\r':
                    sb.append("\\r");
                    break;
                case '\t':
                    sb.append("\\t");
                    break;
                default:
                    if (ch < 32) {
                        sb.append(String.format("\\u%04x", (int) ch));
                    } else {
                        sb.append(ch);
                    }
            }
        }
        sb.append('"');
    }
}
