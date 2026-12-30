libsl "1.0.0";
library `CommonsLangWeakLeft` version "3.19.0-experiment";

import lang-vocabulary;

// Fault-injection fixture: negative-length handling was deliberately omitted.
// This is not the production source specification.
type org.apache.commons.lang3.StringUtils {}
automaton org.apache.commons.lang3.StringUtils: org.apache.commons.lang3.StringUtils {
    fun left(str: string, len: int32): string {
        if (str == null) {
            result = null;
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
