libsl "1.0.0";
library `CommonsLang` version "3.19.0";

import lang-vocabulary;

type org.apache.commons.lang3.StringUtils {}
automaton org.apache.commons.lang3.StringUtils: org.apache.commons.lang3.StringUtils {
    fun left(str: string, len: int32): string {
        if (str == null) {
            result = null;
        } else {
            if (len < 0) {
                result = "";
            } else {
                var length: int32 = action LENGTH(str);
                if (length <= len) {
                    result = str;
                } else {
                    result = action SUBSTRING_RANGE(str, 0, len);
                }
            }
        }
    }

    fun mid(str: string, pos: int32, len: int32): string {
        if (str == null) {
            result = null;
        } else {
            if (len < 0) {
                result = "";
            } else {
                var length: int32 = action LENGTH(str);
                if (pos > length) {
                    result = "";
                } else {
                    var start: int32 = pos;
                    if (pos < 0) { start = 0; }
                    // Keep Java int overflow; replacing this with a saturating sum changes mid.
                    var end: int32 = start + len;
                    if (length <= end) {
                        result = action SUBSTRING_FROM(str, start);
                    } else {
                        if (end < 0) {
                            action THROW_STRING_INDEX_OUT_OF_BOUNDS();
                        } else {
                            result = action SUBSTRING_RANGE(str, start, end);
                        }
                    }
                }
            }
        }
    }
}

type org.apache.commons.lang3.ArrayUtils {}
automaton org.apache.commons.lang3.ArrayUtils: org.apache.commons.lang3.ArrayUtils {
    fun clone(array: array<int8>): array<int8> {
        if (array == null) {
            result = null;
        } else {
            var length: int32 = action BYTE_ARRAY_LENGTH(array);
            result = action COPY_BYTES_RANGE(array, 0, length);
        }
    }

    // Value-level model: empty results have equal contents. The source's shared
    // EMPTY_BYTE_ARRAY identity is outside this action vocabulary.
    fun subarray(array: array<int8>, startIndexInclusive: int32, endIndexExclusive: int32): array<int8> {
        if (array == null) {
            result = null;
        } else {
            var length: int32 = action BYTE_ARRAY_LENGTH(array);
            var start: int32 = startIndexInclusive;
            if (start < 0) { start = 0; }
            var end: int32 = endIndexExclusive;
            if (end > length) { end = length; }
            var size: int32 = end - start;
            if (size <= 0) {
                result = action COPY_BYTES_RANGE(array, 0, 0);
            } else {
                // A positive wrapped size with reversed bounds reaches arraycopy in Commons
                // Lang, whereas Arrays.copyOfRange rejects from > to with another exception.
                if (end < start) {
                    action THROW_ARRAY_INDEX_OUT_OF_BOUNDS();
                } else {
                    result = action COPY_BYTES_RANGE(array, start, end);
                }
            }
        }
    }
}
