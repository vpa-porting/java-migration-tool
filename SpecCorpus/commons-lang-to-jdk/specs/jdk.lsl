libsl "1.0.0";
library `JdkLangOperations` version "21";

import lang-vocabulary;
annotation Throws(exception: string);

type java.lang.String {}
automaton java.lang.String: java.lang.String {
    fun length(receiver: string): int32 {
        result = action LENGTH(receiver);
    }
    fun substring(receiver: string, from: int32): string {
        result = action SUBSTRING_FROM(receiver, from);
    }
    fun substring(receiver: string, from: int32, to: int32): string {
        result = action SUBSTRING_RANGE(receiver, from, to);
    }
}

type java.lang.reflect.Array {}
automaton java.lang.reflect.Array: java.lang.reflect.Array {
    fun getLength(array: array<int8>): int32 {
        result = action BYTE_ARRAY_LENGTH(array);
    }
}

type java.util.Arrays {}
automaton java.util.Arrays: java.util.Arrays {
    fun copyOfRange(array: array<int8>, from: int32, to: int32): array<int8> {
        result = action COPY_BYTES_RANGE(array, from, to);
    }
}

type java.lang.StringIndexOutOfBoundsException {}
@Throws(exception = "java.lang.StringIndexOutOfBoundsException")
automaton java.lang.StringIndexOutOfBoundsException: java.lang.StringIndexOutOfBoundsException {
    fun raise() { action THROW_STRING_INDEX_OUT_OF_BOUNDS(); }
}

type java.lang.ArrayIndexOutOfBoundsException {}
@Throws(exception = "java.lang.ArrayIndexOutOfBoundsException")
automaton java.lang.ArrayIndexOutOfBoundsException: java.lang.ArrayIndexOutOfBoundsException {
    fun raise() { action THROW_ARRAY_INDEX_OUT_OF_BOUNDS(); }
}
