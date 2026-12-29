public class Api {
    public static String left(String str, int len) throws Exception {
        return org.apache.commons.lang3.StringUtils.left(str, len);
    }

    public static String mid(String str, int pos, int len) throws Exception {
        return org.apache.commons.lang3.StringUtils.mid(str, pos, len);
    }

    public static byte[] cloneBytes(byte[] array) throws Exception {
        return org.apache.commons.lang3.ArrayUtils.clone(array);
    }

    public static byte[] subarray(byte[] array, int start, int end) throws Exception {
        return org.apache.commons.lang3.ArrayUtils.subarray(array, start, end);
    }
}
