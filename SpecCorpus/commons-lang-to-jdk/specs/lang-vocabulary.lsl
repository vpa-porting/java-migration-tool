libsl "1.0.0";
library `LangVocabulary` version "1";

// Reuse LENGTH, BYTE_ARRAY_LENGTH, COPY_BYTES_RANGE and terminal exception actions.
import ../../hexutils-to-java-hexformat/specs/hex-vocabulary;

// UTF-16 substring [from, to), with java.lang.String's bounds checks.
define action SUBSTRING_RANGE(s: string, from: int32, to: int32): string;
